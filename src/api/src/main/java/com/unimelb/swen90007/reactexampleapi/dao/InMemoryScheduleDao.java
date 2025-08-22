package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.model.InvalidScheduleException;
import com.unimelb.swen90007.reactexampleapi.model.Schedule;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
        * Temporary in-memory implementation of  ScheduleDao.
        *
        *
        * - This DAO stores schedules in memory only (using a ConcurrentHashMap).
        * - It does NOT persist data to any database. Once the server restarts,
        *   all schedules will be lost.
        *
        * NEXT STEP:
        *   Replace this class with PostgresScheduleDao
        *   when database integration is complete.
 */
public class InMemoryScheduleDao implements ScheduleDao {


    private final ConcurrentMap<Integer, Schedule> store = new ConcurrentHashMap<>();

    @Override
    public Optional<Schedule> findByDriverId(int driverId) {
        return Optional.ofNullable(store.get(driverId));
    }

    @Override
    public Schedule update(Schedule schedule) {

        store.put(schedule.getDriverId(), schedule);
        return schedule;
    }


}
