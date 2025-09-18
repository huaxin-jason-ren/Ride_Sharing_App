package com.unimelb.swen90007.reactexampleapi.service;

import com.unimelb.swen90007.reactexampleapi.dao.ScheduleDao;
import com.unimelb.swen90007.reactexampleapi.model.InvalidScheduleException;
import com.unimelb.swen90007.reactexampleapi.model.InvalidTimeRangeException;
import com.unimelb.swen90007.reactexampleapi.model.Schedule;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;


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

    public Schedule get(int driverId) throws InvalidScheduleException {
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

    public Schedule clear(int driverId) throws InvalidScheduleException {
        // createBlank() construct map → JSON → new Schedule(...)
        var blank = Schedule.createBlank(driverId);
        return dao.updateSchedule(blank);
    }

    /** Optional availability check. If no schedule exists, returns true (no restriction). */
    public boolean isWithinAvailabilityOrUnrestricted(int driverId, Instant when) {
        var opt = dao.findByDriverId(driverId);
        if (opt.isEmpty()) return true;
        Schedule s = opt.get();
        ZonedDateTime z = when.atZone(ZoneId.systemDefault());
        int day = z.getDayOfWeek().getValue();
        int hour = z.getHour();
        int minute = z.getMinute() < 30 ? 0 : 30;
        try { return s.isAvailable(day, hour, minute); }
        catch (Exception e) { return false; }
    }
}

