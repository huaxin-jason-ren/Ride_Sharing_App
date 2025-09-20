package com.unimelb.swen90007.reactexampleapi.service;

import com.unimelb.swen90007.reactexampleapi.dao.ScheduleDao;
import com.unimelb.swen90007.reactexampleapi.model.Schedule;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidTimeRangeException;


/**
 * Domain Service for managing Schedules.
 *
 * This class belongs in the "model" layer because it contains core business
 * logic related to the Schedule domain (e.g., adding, removing, and clearing
 * timeslots for a driver).
 *
 * - It is NOT part of the DAO layer: DAOs are only responsible for persisting
 *   and retrieving data, without any business rules.
 *
 * - It is NOT part of the API layer: API classes handle HTTP requests and
 *   responses, but should delegate business rules to services like this.
 *
 * Instead, this service sits in the domain/model layer and orchestrates
 * operations on Schedule entities, while delegating persistence concerns
 * to the DAO.
 */

public class ScheduleService {
    private final ScheduleDao dao;

    public ScheduleService(ScheduleDao dao) { this.dao = dao; }

    public Schedule findByDriverId(int driverId) {
        return dao.findByDriverId(driverId).orElseGet(() -> Schedule.createBlank(driverId));
    }

    public Schedule addTimeslots(int driverId, int day, int sh, int sm, int eh, int em)
            throws InvalidTimeRangeException {
        var s = dao.findByDriverId(driverId)
                .orElseGet(() -> Schedule.createBlank(driverId));
        s.addTimeslots(day, sh, sm, eh, em);
        return dao.updateSchedule(s);
    }

    public Schedule removeTimeslots(int driverId, int day, int sh, int sm, int eh, int em)
            throws InvalidTimeRangeException {
        var s = dao.findByDriverId(driverId)
                .orElseGet(() -> Schedule.createBlank(driverId));
        s.removeTimeslots(day, sh, sm, eh, em);
        return dao.updateSchedule(s);
    }

    public Schedule clear(int driverId) {
        var blank = Schedule.createBlank(driverId);
        return dao.updateSchedule(blank);
    }
}

