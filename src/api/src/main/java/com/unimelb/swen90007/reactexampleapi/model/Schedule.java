package com.unimelb.swen90007.reactexampleapi.model;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unimelb.swen90007.reactexampleapi.dao.UnitOfWork;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidScheduleException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidTimeRangeException;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.Map;
// Schedule class to represent the availability schedule of a driver
public class Schedule {
    private final int driverId;

    // 1=Mon ... 7=Sun
    private static final int[] DAYS    = {1,2,3,4,5,6,7};
    private static final int[] HOURS   = {0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23};
    private static final int[] MINUTES = {0,30};

    // [day][hour][minute] -> available?
    private final Map<Integer, Map<Integer, Map<Integer, Boolean>>> timeslots;

    private int version;

    // Reuse these to avoid reallocations
    private static final ObjectMapper MAPPER = new ObjectMapper();
    public Schedule(int driverId, String timeslotsJsonString, int version) throws InvalidScheduleException {
        this.driverId = driverId;
        this.timeslots = timeslotsFromJsonString(timeslotsJsonString);
        isValidTimeslots(this.timeslots);
        this.version = version;
    }

    public int getDriverId() { return driverId; }
    public int getVersion() { return version; }

    /** Serialize the whole grid for DB/transport. */
    public String getTimeslotsAsString() {
        try {
            return timeslotsToJsonString(timeslots);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to get timeslots as string", e);
        }
    }

    /** Read a single slot. */
    public boolean isAvailable(Instant when) {
        if (isEmpty()) { // not efficient, but it's okay for now
            return true;
        }

        ZonedDateTime z = when.atZone(ZoneId.of("Australia/Melbourne"));
        int day = z.getDayOfWeek().getValue();
        int hour = z.getHour();
        int minute = z.getMinute() < 30 ? 0 : 30;
        
        return timeslots.get(day).get(hour).get(minute);
    }

    public boolean isEmpty() {
        for (Map<Integer, Map<Integer, Boolean>> dayMap : timeslots.values()) {
            for (Map<Integer, Boolean> hourMap : dayMap.values()) {
                for (Boolean available : hourMap.values()) {
                    if (available) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** Add a contiguous range within one day (inclusive). */
    public void addTimeslots(int day, int startHour, int startMin, int endHour, int endMin)
            throws InvalidTimeRangeException {
        setTimeslots(day, startHour, startMin, endHour, endMin, true);

        UnitOfWork.registerDirty(this);
    }

    public void clear() {
        for (Map<Integer, Map<Integer, Boolean>> dayMap : timeslots.values()) {
            for (Map<Integer, Boolean> hourMap : dayMap.values()) {
                for (Integer minute : hourMap.keySet()) {
                    hourMap.put(minute, false);
                }
            }
        }

        UnitOfWork.registerDirty(this);
    }

    private void setTimeslots(int day, int startHour, int startMin, int endHour, int endMin, boolean value)
            throws InvalidTimeRangeException {
        isValidTimeRange(day, startHour, startMin, endHour, endMin);

        for (int hour = startHour; hour <= endHour; hour++) {
            for (int minute : MINUTES) {
                if (hour == startHour && minute < startMin) continue;
                if (hour == endHour   && minute > endMin)   continue;
                timeslots.get(day).get(hour).put(minute, value);
            }
        }
    }

    /** Factory for a blank schedule (all false). */
    public static Schedule createBlank(int driverId) {
        try {
            Map<Integer, Map<Integer, Map<Integer, Boolean>>> t = new HashMap<>();
            for (int day : DAYS) {
                Map<Integer, Map<Integer, Boolean>> dayMap = new HashMap<>();
                t.put(day, dayMap);
                for (int hour : HOURS) {
                    Map<Integer, Boolean> hourMap = new HashMap<>();
                    dayMap.put(hour, hourMap);
                    for (int minute : MINUTES) hourMap.put(minute, false);
                }
            }
            Schedule schedule = new Schedule(driverId, timeslotsToJsonString(t), 1);
            
            UnitOfWork.registerNew(schedule);
            return schedule;
        } catch (InvalidScheduleException | JsonProcessingException e) {
            throw new RuntimeException("Failed to create default schedule", e);
        }
    }

    /** Factory for a blank schedule in memory only (not persisted). */
    public static Schedule createBlankInMemory(int driverId) {
        try {
            Map<Integer, Map<Integer, Map<Integer, Boolean>>> t = new HashMap<>();
            for (int day : DAYS) {
                Map<Integer, Map<Integer, Boolean>> dayMap = new HashMap<>();
                t.put(day, dayMap);
                for (int hour : HOURS) {
                    Map<Integer, Boolean> hourMap = new HashMap<>();
                    dayMap.put(hour, hourMap);
                    for (int minute : MINUTES) hourMap.put(minute, false);
                }
            }
            return new Schedule(driverId, timeslotsToJsonString(t), 1);
        } catch (InvalidScheduleException | JsonProcessingException e) {
            throw new RuntimeException("Failed to create default schedule", e);
        }
    }

    // -------- JSON helpers --------

    private static String timeslotsToJsonString(Map<Integer, Map<Integer, Map<Integer, Boolean>>> t)
            throws JsonProcessingException {
        return MAPPER.writeValueAsString(t);
    }

    // Helper method to convert a JSON string to a timeslots map
    private static Map<Integer, Map<Integer, Map<Integer, Boolean>>> timeslotsFromJsonString(String jsonString)
            throws InvalidScheduleException {
        try {
            TypeReference<Map<Integer, Map<Integer, Map<Integer, Boolean>>>> typeRef =
                    new TypeReference<Map<Integer, Map<Integer, Map<Integer, Boolean>>>>() {};
            return MAPPER.readValue(jsonString, typeRef);
        } catch (Exception e) {
            throw new InvalidScheduleException("Failed to parse schedule JSON string: " + jsonString, e);
        }
    }

    // -------- Validation helpers --------

    private static void isValidTimeslots(Map<Integer, Map<Integer, Map<Integer, Boolean>>> t)
            throws InvalidScheduleException {
        if (t == null) throw new InvalidScheduleException("Timeslots map cannot be null");

        if (t.size() != DAYS.length) {
            throw new InvalidScheduleException("Timeslots must have 7 days, got: " + t.size());
        }

        for (int day : DAYS) {
            Map<Integer, Map<Integer, Boolean>> dayMap = t.get(day);
            if (dayMap == null) throw new InvalidScheduleException("Day " + day + " map cannot be null");
            if (dayMap.size() != HOURS.length) {
                throw new InvalidScheduleException("Day " + day + " must have 24 hours, got: " + dayMap.size());
            }

            for (int hour : HOURS) {
                Map<Integer, Boolean> hourMap = dayMap.get(hour);
                if (hourMap == null) {
                    throw new InvalidScheduleException("Hour " + hour + " map cannot be null for day " + day);
                }
                if (hourMap.size() != MINUTES.length) {
                    throw new InvalidScheduleException("Hour " + hour + " must have minutes 0 and 30, got: " + hourMap.size());
                }
                for (int minute : MINUTES) {
                    if (!hourMap.containsKey(minute)) {
                        throw new InvalidScheduleException("Missing minute " + minute + " at " + day + " " + hour);
                    }
                }
            }
        }
    }

    private static void isValidTimeRange(int day, int startHour, int startMin, int endHour, int endMin)
            throws InvalidTimeRangeException {

        if (day < DAYS[0] || day > DAYS[DAYS.length - 1]) {
            throw new InvalidTimeRangeException("Day not within range (1..7): " + day);
        }
        if (startHour < HOURS[0] || startHour > HOURS[HOURS.length - 1]) {
            throw new InvalidTimeRangeException("Start hour not within range (0..23): " + startHour);
        }
        if (endHour < HOURS[0] || endHour > HOURS[HOURS.length - 1]) {
            throw new InvalidTimeRangeException("End hour not within range (0..23): " + endHour);
        }
        if (!isAllowedMinute(startMin)) {
            throw new InvalidTimeRangeException("Start minute must be 0 or 30, got: " + startMin);
        }
        if (!isAllowedMinute(endMin)) {
            throw new InvalidTimeRangeException("End minute must be 0 or 30, got: " + endMin);
        }

        int start = startHour * 60 + startMin;
        int end   = endHour   * 60 + endMin;
        if (start > end) {
            throw new InvalidTimeRangeException(String.format(
                    "Start (%02d:%02d) must be <= end (%02d:%02d)", startHour, startMin, endHour, endMin));
        }
    }

    private static boolean isAllowedMinute(int m) { return m == 0 || m == 30; }
}
