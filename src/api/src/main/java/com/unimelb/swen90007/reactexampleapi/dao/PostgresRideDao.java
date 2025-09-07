package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ConflictDaoException;
import com.unimelb.swen90007.reactexampleapi.model.*;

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
             price_cents, currency, distance_km, status)
            VALUES (?,?,?,?,?,?,?,?::numeric,?::app.ride_status)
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
            ps.setString(7, ride.getCurrency());
            ps.setBigDecimal(8, new java.math.BigDecimal(String.format(java.util.Locale.ROOT, "%.2f", ride.getDistanceKm())));
            ps.setString(9, ride.getStatus().name());

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Insert returned no id");
                int id = rs.getInt(1);
                return new Ride(id, ride.getRiderUserId(), ride.getDriverUserId(),
                        ride.getPickupPostcode(), ride.getDropPostcode(),
                        ride.getScheduledAt(), ride.getPriceCents(), ride.getCurrency(),
                        ride.getDistanceKm(), ride.getStatus());
            }
        } catch (SQLException e) {
            // Surface SQLSTATE + message so we can see the real cause
            throw new DaoException(
                    "RideDao.insert failed (SQLSTATE=" + e.getSQLState() + "): " + e.getMessage(), e
            );
        } finally {
            cp.releaseConnection(c);
        }
    }

    @Override
    public Optional<Ride> findById(int id) throws DaoException {
        final String sql = """
            SELECT ride_id, rider_user_id, driver_user_id, pickup_postcode, drop_postcode, scheduled_at,
                   price_cents, currency, distance_km, status
            FROM %s.rides WHERE ride_id = ?
        """.formatted(schema);

        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("RideDao.findById failed", e);
        } finally { cp.releaseConnection(c); }
    }

    @Override
    public List<Ride> findAvailable() throws DaoException {
        final String sql = """
            SELECT ride_id, rider_user_id, driver_user_id, pickup_postcode, drop_postcode, scheduled_at,
                   price_cents, currency, distance_km, status
            FROM %s.rides
            WHERE status = 'REQUESTED' AND driver_user_id IS NULL
            ORDER BY created_at DESC
        """.formatted(schema);

        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Ride> out = new ArrayList<>();
            while (rs.next()) out.add(map(rs));
            return out;
        } catch (SQLException e) {
            throw new DaoException("RideDao.findAvailable failed", e);
        } finally { cp.releaseConnection(c); }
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

    private Ride map(ResultSet rs) throws SQLException {
        Integer driverId = (Integer) rs.getObject("driver_user_id"); // null-safe
        return new Ride(
                rs.getInt("ride_id"),
                rs.getInt("rider_user_id"),
                driverId,
                rs.getString("pickup_postcode"),
                rs.getString("drop_postcode"),
                rs.getTimestamp("scheduled_at").toInstant(),
                rs.getInt("price_cents"),
                rs.getString("currency"),
                rs.getBigDecimal("distance_km").doubleValue(),
                RideStatus.valueOf(rs.getString("status"))
        );
    }
}
