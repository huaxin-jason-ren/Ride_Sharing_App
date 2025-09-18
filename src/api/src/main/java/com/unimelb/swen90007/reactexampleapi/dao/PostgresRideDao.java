package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.ConflictDaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.Ride;

import java.sql.*;
import java.util.*;

public class PostgresRideDao implements RideDao {
    private final ConnectionProvider cp;
    private final String schema;

    public PostgresRideDao(ConnectionProvider cp) { this(cp, "app"); }
    public PostgresRideDao(ConnectionProvider cp, String schema) { this.cp = cp; this.schema = schema; }

    @Override
    public Ride insert(Ride ride) throws DaoException {
        final String sql = """
            INSERT INTO %s.rides
            (rider_user_id, driver_user_id, pickup_postcode, drop_postcode, scheduled_at,
             price_cents, status)
            VALUES (?,?,?,?,?,?,?::app.ride_status)
            RETURNING ride_id
        """.formatted(schema);

        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, ride.getRiderUserId());
            if (ride.getDriverUserId() == null) ps.setNull(2, Types.INTEGER); else ps.setInt(2, ride.getDriverUserId());
            ps.setString(3, ride.getPickupPostcode());
            ps.setString(4, ride.getDropPostcode());
            ps.setTimestamp(5, Timestamp.from(ride.getScheduledAt()));
            ps.setInt(6, ride.getPriceCents());
            // Option A: cast parameter with enum type (index 7)
            ps.setString(7, ride.getStatus().name());
            // Option B (alternative): ps.setObject(8, ride.getStatus().name(), Types.OTHER);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Insert returned no id");
                int id = rs.getInt(1);
                return new Ride(
                        id,
                        ride.getRiderUserId(),
                        ride.getDriverUserId(),
                        ride.getPickupPostcode(),
                        ride.getDropPostcode(),
                        ride.getScheduledAt(),
                        ride.getPriceCents(),
                        ride.getStatus()
                );
            }
        } catch (SQLException e) {
            // Map unique violation from partial index one_active_ride_per_rider to a conflict
            if ("23505".equals(e.getSQLState())) {
                throw new ConflictDaoException("Active ride already exists for rider", e);
            }
            throw new DaoException("RideDao.insert failed (SQLSTATE=" + e.getSQLState() + "): " + e.getMessage(), e);
        } finally {
            cp.releaseConnection(c);
        }
    }

    @Override
    public Optional<Ride> findById(int id) throws DaoException {
        final String sql = """
        SELECT ride_id, rider_user_id, driver_user_id, pickup_postcode, drop_postcode, scheduled_at,
               price_cents, status
          FROM %s.rides
         WHERE ride_id = ?
    """.formatted(schema);
        return queryOne(sql, ps -> ps.setInt(1, id));
    }

    @FunctionalInterface
    private interface Binder { void bind(PreparedStatement ps) throws SQLException; }

    private Optional<Ride> queryOne(String sql, Binder binder) throws DaoException {
        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("queryOne failed: " + sql, e); // include SQL
        } finally {
            cp.releaseConnection(c);
        }
    }

    private List<Ride> queryMany(String sql, Binder binder) throws DaoException {
        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<Ride> out = new ArrayList<>();
                while (rs.next()) out.add(map(rs));
                return out;
            }
        } catch (SQLException e) {
            throw new DaoException("queryMany failed: " + e.getMessage(), e);
        } finally {
            cp.releaseConnection(c);
        }
    }

    @Override
    public Optional<Ride> findCurrentForRider(int riderId) throws DaoException {
        final String sql = """
            SELECT *
              FROM %s.rides
             WHERE rider_user_id = ?
               AND status NOT IN ('COMPLETED'::app.ride_status, 'CANCELLED'::app.ride_status)
             ORDER BY created_at DESC
             LIMIT 1
        """.formatted(schema);
        return queryOne(sql, ps -> ps.setInt(1, riderId));
    }

    @Override
    public Optional<Ride> findCurrentForDriver(int driverId) throws DaoException {
        final String sql = """
            SELECT *
              FROM %s.rides
             WHERE driver_user_id = ?
               AND status IN ('ACCEPTED'::app.ride_status, 'ENROUTE'::app.ride_status)
             ORDER BY created_at DESC
             LIMIT 1
        """.formatted(schema);
        return queryOne(sql, ps -> ps.setInt(1, driverId));
    }

    @Override
    public List<Ride> findAvailable() throws DaoException {
        final String sql = """
        SELECT ride_id, rider_user_id, driver_user_id, pickup_postcode, drop_postcode, scheduled_at,
               price_cents, status
          FROM %s.rides
         WHERE status = 'REQUESTED'::app.ride_status
           AND driver_user_id IS NULL
         ORDER BY created_at DESC
    """.formatted(schema);
        return queryMany(sql, ps -> {}); // no params
    }

    @Override
    public void assignDriver(int rideId, int driverUserId) throws DaoException {
        final String sql = """
            UPDATE %s.rides
               SET driver_user_id = ?,
                   status = 'ACCEPTED'::app.ride_status
             WHERE ride_id = ?
               AND driver_user_id IS NULL
               AND status = 'REQUESTED'::app.ride_status
        """.formatted(schema);

        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, driverUserId);
            ps.setInt(2, rideId);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new ConflictDaoException("Assign failed: ride not in REQUESTED or already assigned");
            }
        } catch (SQLException e) {
            throw new DaoException("RideDao.assignDriver failed (SQLSTATE=" + e.getSQLState() + "): " + e.getMessage(), e);
        } finally {
            cp.releaseConnection(c);
        }
    }

    @Override
    public void markEnroute(int rideId, int driverUserId) throws DaoException {
        final String sql = """
            UPDATE %s.rides
               SET status = 'ENROUTE'::app.ride_status
             WHERE ride_id = ?
               AND driver_user_id = ?
               AND status = 'ACCEPTED'::app.ride_status
        """.formatted(schema);
        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, rideId);
            ps.setInt(2, driverUserId);
            int updated = ps.executeUpdate();
            if (updated == 0) throw new DaoException("markEnroute failed: invalid state");
        } catch (SQLException e) {
            throw new DaoException("RideDao.markEnroute failed", e);
        } finally { cp.releaseConnection(c); }
    }

    @Override
    public void markCompleted(int rideId, int driverUserId) throws DaoException {
        final String sql = """
            UPDATE %s.rides
               SET status = 'COMPLETED'::app.ride_status
             WHERE ride_id = ?
               AND driver_user_id = ?
               AND status = 'ENROUTE'::app.ride_status
        """.formatted(schema);
        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, rideId);
            ps.setInt(2, driverUserId);
            int updated = ps.executeUpdate();
            if (updated == 0) throw new DaoException("markCompleted failed: invalid state");
        } catch (SQLException e) {
            throw new DaoException("RideDao.markCompleted failed", e);
        } finally { cp.releaseConnection(c); }
    }

    @Override
    public void save(Ride ride) throws DaoException {
        final String sql = """
            UPDATE %s.rides
               SET driver_user_id = ?,
                   status = ?::app.ride_status
             WHERE ride_id = ?
        """.formatted(schema);
        
        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (ride.getDriverUserId() == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, ride.getDriverUserId());
            }
            ps.setString(2, ride.getStatus().name());
            ps.setInt(3, ride.getId());
            
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new DaoException("save failed: ride not found with id " + ride.getId());
            }
        } catch (SQLException e) {
            throw new DaoException("RideDao.save failed (SQLSTATE=" + e.getSQLState() + "): " + e.getMessage(), e);
        } finally {
            cp.releaseConnection(c);
        }
    }

    private Ride map(ResultSet rs) throws SQLException {
        Integer driverId = (Integer) rs.getObject("driver_user_id"); // null-safe get
        return new Ride(
                rs.getInt("ride_id"),
                rs.getInt("rider_user_id"),
                driverId,
                rs.getString("pickup_postcode"),
                rs.getString("drop_postcode"),
                rs.getTimestamp("scheduled_at").toInstant(),
                rs.getInt("price_cents"),
                Ride.Status.valueOf(rs.getString("status"))
        );
    }
}
