package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.model.Schedule;
import java.util.Optional;

/**
 * Data Access Object (DAO) interface for managing  Schedule persistence.
 *
 * - This defines the contract only (what operations are expected).
 * - Currently  provided an in-memory implementation ( InMemoryScheduleDao).
 * - A database-backed implementation ( PostgresScheduleDao) is expected to be added
 *
 *
 * Methods:
 * - {@code findByDriverId}: Retrieve the schedule for a given driver, or empty if none exists.
 * - {@code save}: Persist/replace the schedule for a given driverId.
 */
public interface ScheduleDao {
    Optional<Schedule> findScheduleByDriverId(int driverId);
    /**
     * Upsert semantics: create if absent, otherwise update.
     * Driver id is read from schedule.getDriverId().
     */
    Schedule updateSchedule(Schedule schedule);
}