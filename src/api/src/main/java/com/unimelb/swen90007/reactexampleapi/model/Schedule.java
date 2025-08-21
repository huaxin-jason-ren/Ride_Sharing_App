package com.unimelb.swen90007.reactexampleapi.model;

import java.util.HashMap;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;

// Schedule class to represent the availability schedule of a driver
// The availability is represented as 30-minute timeslots for each day of the week.
public class Schedule {
    private int driverId;

    private static final int[] DAYS = {1, 2, 3, 4, 5, 6, 7}; // 1=Monday, 7=Sunday
    private static final int[] HOURS = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23};
    private static final int[] MINUTES = {0, 30};

    // Map of timeslots with the structure[day][hour][minute] = boolean
    // The boolean value indicates whether the timeslot is available (true) or not (false).
    private Map<Integer, Map<Integer, Map<Integer, Boolean>>> timeslots;
    
    public Schedule(int driverId, String timeslotsJsonString) throws InvalidScheduleException {
        this.driverId = driverId;
        this.timeslots = timeslotsFromJsonString(timeslotsJsonString);
        isValidTimeslots(this.timeslots);
    }

    public int getDriverId() {
        return driverId;
    }
    
    // Get the timeslots as a JSON string
    // This is used to send the schedule to the client and for saving to the database
    public String getTimeslotsAsString() {
        try {
            return timeslotsToJsonString(timeslots);
        } catch (JsonProcessingException e) {
            // This should never happen, but handle it just in case
            throw new RuntimeException("Failed to get timeslots as string", e);
        }
    }
    
    // Add a range of timeslots to the schedule
    public void addTimeslots(int day, int startHour, int startMin, int endHour, int endMin) throws InvalidTimeRangeException {
        setTimeslots(day, startHour, startMin, endHour, endMin, true);
    }
    
    // Remove a range of timeslots from the schedule
    public void removeTimeslots(int day, int startHour, int startMin, int endHour, int endMin) throws InvalidTimeRangeException {
        setTimeslots(day, startHour, startMin, endHour, endMin, false);
    }

    // Helper method to set a range of timeslots to a given value
    private void setTimeslots(int day, int startHour, int startMin, int endHour, int endMin, boolean value) throws InvalidTimeRangeException {
        isValidTimeRange(day, startHour, startMin, endHour, endMin);
        
        for (int hour = startHour; hour <= endHour; hour++) {
            for (int minute : MINUTES) {
                // Skip if this timeslot is before the start time
                if (hour == startHour && minute < startMin) {
                    continue;
                }
                // Skip if this timeslot is after the end time
                if (hour == endHour && minute > endMin) {
                    continue;
                }
                
                timeslots.get(day).get(hour).put(minute, value);
            }
        }
    }
    
    // Factory method to create a blank schedule for a driver
    public static Schedule createBlank(int driverId) {
        try {
            // Create empty timeslots with days 1-7, hours 0-23, minutes 0 and 30
            Map<Integer, Map<Integer, Map<Integer, Boolean>>> timeslots = new HashMap<>();

            for (int day : DAYS) {
                timeslots.put(day, new HashMap<>());
                for (int hour : HOURS) {
                    timeslots.get(day).put(hour, new HashMap<>());
                    for (int minute : MINUTES) {
                        timeslots.get(day).get(hour).put(minute, false);
                    }
                }
            }

            String jsonString = timeslotsToJsonString(timeslots);
            return new Schedule(driverId, jsonString);
        } catch (InvalidScheduleException | JsonProcessingException e) {
            // This should never happen, but handle it just in case
            throw new RuntimeException("Failed to create default schedule", e);
        }
    }

    // Helper method to convert the timeslots map to a JSON string
    private static String timeslotsToJsonString(Map<Integer, Map<Integer, Map<Integer, Boolean>>> timeslots) throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        return mapper.writeValueAsString(timeslots);
    }

    // Helper method to convert a JSON string to a timeslots map
    private static Map<Integer, Map<Integer, Map<Integer, Boolean>>> timeslotsFromJsonString(String jsonString) throws InvalidScheduleException {
        try {
            ObjectMapper mapper = new ObjectMapper();
            TypeReference<Map<Integer, Map<Integer, Map<Integer, Boolean>>>> typeRef = 
                new TypeReference<Map<Integer, Map<Integer, Map<Integer, Boolean>>>>() {};
            return mapper.readValue(jsonString, typeRef);
        } catch (Exception e) {
            throw new InvalidScheduleException("Failed to parse schedule JSON string: " + jsonString, e);
        }
    }
    
    // Helper method to validate the structure of the timeslots map
    // where the number of days, hours, and minutes are correct.
    private static void isValidTimeslots(Map<Integer, Map<Integer, Map<Integer, Boolean>>> timeslots) throws InvalidScheduleException {
        if (timeslots == null) {
            throw new InvalidScheduleException("Timeslots map cannot be null");
        }

        // Check number of day keys
        if (timeslots.size() != DAYS.length) {
            throw new InvalidScheduleException("Timeslots map must have 7 days, got: " + timeslots.size());
        }
        
        // Check if all days exist
        for (int day : DAYS) {
            if (!timeslots.containsKey(day)) {
                throw new InvalidScheduleException("Missing day " + day + " in timeslots map");
            }
            
            Map<Integer, Map<Integer, Boolean>> dayMap = timeslots.get(day);
            if (dayMap == null) {
                throw new InvalidScheduleException("Day " + day + " map cannot be null");
            }

            // Check number of hour keys
            if (dayMap.size() != HOURS.length) {
                throw new InvalidScheduleException("Day " + day + " map must have 24 hours, got: " + dayMap.size());
            }
            
            // Check if all hours exist for each day
            for (int hour : HOURS) {
                if (!dayMap.containsKey(hour)) {
                    throw new InvalidScheduleException("Missing hour " + hour + " for day " + day);
                }
                
                Map<Integer, Boolean> hourMap = dayMap.get(hour);
                if (hourMap == null) {
                    throw new InvalidScheduleException("Hour " + hour + " map cannot be null for day " + day);
                }
                
                // Check number of minute keys
                if (hourMap.size() != MINUTES.length) {
                    throw new InvalidScheduleException("Hour " + hour + " map must have 0 and 30 minute, got: " + hourMap.size());
                }

                // Check if all minutes exist for each hour
                for (int minute : MINUTES) {
                    if (!hourMap.containsKey(minute)) {
                        throw new InvalidScheduleException("Missing minute " + minute + " for hour " + hour + " on day " + day);
                    }
                }
            }
        }
    }
    
    // Helper method to check if a time range is valid
    // where day, hour, and minute are within the correct ranges.
    private static void isValidTimeRange(int day, int startHour, int startMin, int endHour, int endMin) throws InvalidTimeRangeException {
        // Check day range
        if (day < DAYS[0] || day > DAYS[DAYS.length - 1]) {
            throw new InvalidTimeRangeException("Days not within range, got: " + day);
        }

        // Check hour range
        if (startHour < HOURS[0] || startHour > HOURS[HOURS.length - 1]) {
            throw new InvalidTimeRangeException("Start hour not within range, got: " + startHour);
        }

        if (endHour < HOURS[0] || endHour > HOURS[HOURS.length - 1]) {
            throw new InvalidTimeRangeException("End hour not within range, got: " + endHour);
        }
        //check min range (0 or 30 min time slot )
        if (startMin != 0 && startMin != 30) {
            throw new InvalidTimeRangeException("Start minute must be 0 or 30, got: " + startMin);
        }

        if (endMin != 0 && endMin != 30) {
            throw new InvalidTimeRangeException("End minute must be 0 or 30, got: " + endMin);
        }
        
        // Check minute range
        boolean isMinuteValid = false;
        for (int minute : MINUTES) {
            if (startMin == minute) {
                isMinuteValid = true;
                break;
            }
        }
        if (!isMinuteValid) {
            throw new InvalidTimeRangeException("Start minute not within range, got: " + startMin);
        }

        isMinuteValid = false;
        for (int minute : MINUTES) {
            if (endMin == minute) {
                isMinuteValid = true;
                break;
            }
        }
        if (!isMinuteValid) {
            throw new InvalidTimeRangeException("End minute not within range, got: " + endMin);
        }
        
        // Check that start time is earlier than end time
        int startTimeInMinutes = startHour * 60 + startMin;
        int endTimeInMinutes = endHour * 60 + endMin;
        
        if (startTimeInMinutes >= endTimeInMinutes) {
            throw new InvalidTimeRangeException(
                String.format("Start time (%02d:%02d) must be earlier than end time (%02d:%02d)", 
                    startHour, startMin, endHour, endMin));
        }
    }
}