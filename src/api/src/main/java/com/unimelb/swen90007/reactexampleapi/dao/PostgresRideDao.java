package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidPostcodeException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideException;

import java.sql.*;
import java.util.*;

public class PostgresRideDao extends Dao implements RideDao {
    final String fieldsWithoutRideId = "rider_user_id, driver_user_id, pickup_postcode, drop_postcode, scheduled_at, price_cents, status, version";
    final String fields = "ride_id, " + fieldsWithoutRideId;

    private static final PostgresRideDao instance = new PostgresRideDao();
    public static PostgresRideDao getInstance() { return instance; }

    @Override
    public void insert(Connection conn, Ride ride) throws DaoException, DuplicateException {
        final String sql = """
            INSERT INTO %s.rides
            (%s)
            VALUES (?,?,?,?,?,?,?::app.ride_status,?)
            RETURNING ride_id
        """.formatted(schema, fieldsWithoutRideId);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ride.getRiderUserId());
            if (ride.getDriverUserId() == null) 
                ps.setNull(2, Types.INTEGER); 
            else 
                ps.setInt(2, ride.getDriverUserId());
            ps.setString(3, ride.getPickupPostcode());
            ps.setString(4, ride.getDropPostcode());
            ps.setTimestamp(5, Timestamp.from(ride.getScheduledAt()));
            ps.setInt(6, ride.getPriceCents());
            ps.setString(7, ride.getStatus().name());
            ps.setInt(8, ride.getVersion());

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Insert returned no id");
                int id = rs.getInt(1);
                ride.setId(id);
            }
        } catch (SQLException e) {
            // Map unique violation from partial index one_active_ride_per_rider to a conflict
            if ("23505".equals(e.getSQLState())) {
                throw new DuplicateException("Active ride already exists for rider", e);
            }
            throw new DaoException("RideDao.insert failed (SQLSTATE=" + e.getSQLState() + "): " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Ride> findById(Connection conn, int id) throws DaoException {
        final String sql = """
        SELECT %s
          FROM %s.rides
         WHERE ride_id = ?
    """.formatted(fields, schema);
        return queryOne(conn, sql, ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<Ride> findCurrentForRider(Connection conn, int riderId) throws DaoException {
        final String sql = """
            SELECT %s
              FROM %s.rides
             WHERE rider_user_id = ?
               AND status NOT IN ('COMPLETED'::app.ride_status, 'CANCELLED'::app.ride_status)
             ORDER BY created_at DESC
             LIMIT 1
        """.formatted(fields, schema);
        return queryOne(conn, sql, ps -> ps.setInt(1, riderId));
    }

    @Override
    public Optional<Ride> findCurrentForDriver(Connection conn, int driverId) throws DaoException {
        final String sql = """
            SELECT %s
              FROM %s.rides
             WHERE driver_user_id = ?
               AND status IN ('ACCEPTED'::app.ride_status, 'ENROUTE'::app.ride_status)
             ORDER BY created_at DESC
             LIMIT 1
        """.formatted(fields, schema);
        return queryOne(conn, sql, ps -> ps.setInt(1, driverId));
    }

    @Override
    public List<Ride> findAvailable(Connection conn) throws DaoException {
        final String sql = """
        SELECT %s
          FROM %s.rides
         WHERE status = 'REQUESTED'::app.ride_status
           AND driver_user_id IS NULL
         ORDER BY created_at DESC
    """.formatted(fields, schema);
        return queryMany(conn, sql, ps -> {}); // no params
    }

    @Override
    public List<Ride> findByRiderId(Connection conn, int riderId) throws DaoException {
        final String sql = """
        SELECT %s
          FROM %s.rides
         WHERE rider_user_id = ?
         ORDER BY created_at DESC
    """.formatted(fields, schema);
        return queryMany(conn, sql, ps -> ps.setInt(1, riderId));
    }

    @Override
    public List<Ride> findByDriverId(Connection conn, int driverId) throws DaoException {
        final String sql = """
        SELECT %s
          FROM %s.rides
         WHERE driver_user_id = ?
         ORDER BY created_at DESC
    """.formatted(fields, schema);
        return queryMany(conn, sql, ps -> ps.setInt(1, driverId));
    }

    @Override
    public void update(Connection conn, Ride ride) throws DaoException, VersionMismatchedException {
        final String sql = """
            UPDATE %s.rides
               SET rider_user_id = ?, 
               driver_user_id = ?, 
               pickup_postcode = ?, 
               drop_postcode = ?, 
               scheduled_at = ?, 
               price_cents = ?, 
               status = ?::app.ride_status,
               version = version + 1
             WHERE ride_id = ? AND version = ?
        """.formatted(schema);

        System.out.println("Updating ride");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ride.getRiderUserId());
            if (ride.getDriverUserId() == null) 
                ps.setNull(2, Types.INTEGER); 
            else 
                ps.setInt(2, ride.getDriverUserId());
            ps.setString(3, ride.getPickupPostcode());
            ps.setString(4, ride.getDropPostcode());
            ps.setTimestamp(5, Timestamp.from(ride.getScheduledAt()));
            ps.setInt(6, ride.getPriceCents());
            ps.setString(7, ride.getStatus().name());
            ps.setInt(8, ride.getId());
            ps.setInt(9, ride.getVersion());

            System.out.println("Executing update");
            int updated = ps.executeUpdate();
            System.out.println("Updated: " + updated);
            if (updated == 0) {
                throw new VersionMismatchedException("Version mismatch");
            }
        } catch (SQLException e) {
            throw new DaoException("RideDao.assignDriver failed (SQLSTATE=" + e.getSQLState() + "): " + e.getMessage(), e);
        }
    }

    @FunctionalInterface
    private interface Binder { void bind(PreparedStatement ps) throws SQLException; }

    private Optional<Ride> queryOne(Connection conn, String sql, Binder binder) throws DaoException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("queryOne failed: " + sql, e); // include SQL
        }
    }

    private List<Ride> queryMany(Connection conn, String sql, Binder binder) throws DaoException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<Ride> out = new ArrayList<>();
                while (rs.next()) out.add(map(rs));
                return out;
            }
        } catch (SQLException e) {
            throw new DaoException("queryMany failed: " + e.getMessage(), e);
        }
    }

    private Ride map(ResultSet rs) throws SQLException, DaoException {
        Integer driverId = (Integer) rs.getObject("driver_user_id"); // null-safe get

        try {
            return new Ride(
                    rs.getInt("ride_id"),
                    rs.getInt("rider_user_id"),
                    driverId,
                    rs.getString("pickup_postcode"),
                    rs.getString("drop_postcode"),
                    rs.getTimestamp("scheduled_at").toInstant(),
                    rs.getInt("price_cents"),
                    Ride.Status.valueOf(rs.getString("status")),
                    rs.getInt("version")
            );
        } catch (InvalidRideException | InvalidPostcodeException e) {
            // should not happen
            throw new DaoException("Create ride object failed: " + e.getMessage(), e);
        }
    }
}
