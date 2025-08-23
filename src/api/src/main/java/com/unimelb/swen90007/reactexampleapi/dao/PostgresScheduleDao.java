package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.model.InvalidScheduleException;
import com.unimelb.swen90007.reactexampleapi.model.Schedule;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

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
 *     timeslots_json TEXT NOT NULL
 *   );
 */
public class PostgresScheduleDao implements ScheduleDao {

    private final ConnectionProvider connectionProvider;

    public PostgresScheduleDao(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    @Override
    public Optional<Schedule> findScheduleByDriverId(int driverId) {
        String sql = "SELECT timeslots_json FROM app.schedules WHERE driver_id = ?";
        Connection c = connectionProvider.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, driverId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String json = rs.getString("timeslots_json");
                    try {
                        return Optional.of(new Schedule(driverId, json));
                    } catch (InvalidScheduleException e) {
                        throw new RuntimeException("Invalid schedule data stored for driver_id=" + driverId, e);
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Error querying schedule by driver_id", e);
        } finally {
            connectionProvider.releaseConnection(c);
        }
    }

    @Override
    public Schedule updateSchedule(Schedule schedule) {
        String upsert = "INSERT INTO app.schedules(driver_id, timeslots_json) VALUES(?, ?) " +
                "ON CONFLICT (driver_id) DO UPDATE SET timeslots_json = EXCLUDED.timeslots_json";

        // Serialize using schedule.getTimeslots() per requirement
        String json;
        try {
            json = new ObjectMapper().writeValueAsString(schedule.getTimeslots());
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize timeslots", e);
        }

        Connection c = connectionProvider.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(upsert)) {
            ps.setInt(1, schedule.getDriverId());
            ps.setString(2, json);
            ps.executeUpdate();
            return schedule;
        } catch (SQLException e) {
            throw new RuntimeException("Error upserting schedule", e);
        } finally {
            connectionProvider.releaseConnection(c);
        }
    }
}


