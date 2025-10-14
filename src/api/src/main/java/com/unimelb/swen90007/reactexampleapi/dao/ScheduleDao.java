package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.model.Schedule;
import java.util.Optional;
import java.sql.Connection;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;

/**
 * Data Access Object (DAO) interface for managing  Schedule persistence.
 *
 * - This defines the contract only (what operations are expected).
 * - Currently  provided an in-memory implementation ( InMemoryScheduleDao).
 * - A database-backed implementation ( PostgresScheduleDao) is expected to be added
 */
public interface ScheduleDao extends DaoInterface<Schedule> {
    public static ScheduleDao getInstance() {
        return PostgresScheduleDao.getInstance();
    }

    Optional<Schedule> findByDriverId(Connection conn, int driverId) throws DaoException;
}