package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;
import com.unimelb.swen90007.reactexampleapi.model.Schedule;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidScheduleException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * JDBC-backed implementation of ScheduleDao using PostgreSQL.
 *
 * Expected schema:
 *   CREATE TABLE IF NOT EXISTS app.schedules (
 *     driver_id INTEGER PRIMARY KEY,
 *     timeslots_json JSON
 *   );
 */
public class PostgresScheduleDao extends Dao implements ScheduleDao {
    final String fieldsWithoutDriverId = "timeslots_json, version";
    final String fields = "driver_id, " + fieldsWithoutDriverId;

    private static final PostgresScheduleDao instance = new PostgresScheduleDao();
    public static PostgresScheduleDao getInstance() { return instance; }

    @Override
    public Optional<Schedule> findByDriverId(Connection conn, int driverId) {
        String sql = "SELECT %s FROM %s.schedules WHERE driver_id = ?"
        .formatted(fields, schema);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, driverId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String json = rs.getString("timeslots_json");
                    try {
                        return Optional.of(new Schedule(driverId, json, rs.getInt("version")));
                    } catch (InvalidScheduleException e) {
                        throw new RuntimeException("Invalid schedule data stored for driver_id=" + driverId, e);
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Error querying schedule by driver_id", e);
        }
    }

    @Override
    public void insert(Connection conn, Schedule schedule) throws DaoException, DuplicateException{
        // When using ps.setString(2, json), PostgreSQL interprets the parameter as VARCHAR,
        // which causes an error: "column timeslots_json is of type jsonb but expression is of type character varying".
        // To fix this, we explicitly cast the parameter to JSONB in the SQL statement using ?::jsonb.
        String sql =
                "INSERT INTO %s.schedules(%s) VALUES(?, ?::jsonb, ?)".formatted(schema, fields);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, schedule.getDriverId());
            ps.setString(2, schedule.getTimeslotsAsString());
            ps.setInt(3, schedule.getVersion());

            int updated = ps.executeUpdate();
            if (updated == 0) throw new DuplicateException("Schedule already exists");
        } catch (SQLException e) {
            throw new RuntimeException("Error upserting schedule", e);
        }
    }

    @Override
    public void update(Connection conn, Schedule schedule) throws DaoException, VersionMismatchedException {
        String sql = "UPDATE %s.schedules SET timeslots_json = ?::jsonb, version = version + 1 WHERE driver_id = ? AND version = ?".formatted(schema);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, schedule.getTimeslotsAsString());
            ps.setInt(2, schedule.getDriverId());
            ps.setInt(3, schedule.getVersion());

            int updated = ps.executeUpdate();
            if (updated == 0) throw new VersionMismatchedException("Version mismatch");
        } catch (SQLException e) {
            throw new DaoException("ScheduleDao.update failed", e);
        }
    }
}


