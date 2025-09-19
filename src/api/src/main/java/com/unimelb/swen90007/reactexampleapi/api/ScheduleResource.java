package com.unimelb.swen90007.reactexampleapi.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unimelb.swen90007.reactexampleapi.api.auth.AuthContextListener;
import com.unimelb.swen90007.reactexampleapi.service.ScheduleService;
import com.unimelb.swen90007.reactexampleapi.model.InvalidTimeRangeException;
import com.unimelb.swen90007.reactexampleapi.model.InvalidScheduleException;
import com.unimelb.swen90007.reactexampleapi.model.User;
import com.unimelb.swen90007.reactexampleapi.service.UserService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.util.Map;

/**
 * API resource for driver schedules.
 *
 * Authentication:
 *   Requires a valid JWT access token in the Authorization header.
 *   The authenticated user must have role = DRIVER.
 *
 * Supports:
 *   GET    /schedule
 *   POST   /schedule/timeslots
 *   DELETE /schedule/timeslots
 *   DELETE /schedule/clear
 *
 * All responses are JSON.
 */
@WebServlet(name = "schedule", urlPatterns = {"/schedule", "/schedule/*"})
public class ScheduleResource extends BaseResource  {
    private ScheduleService scheduleService;
    private ObjectMapper mapper;
    private UserService userService;

    @Override
    public void init() {
        this.scheduleService = (ScheduleService) getServletContext().getAttribute(ScheduleContextListener.SCHEDULE_SERVICE);
        this.userService = (UserService) getServletContext().getAttribute(AuthContextListener.USER_SERVICE);
        this.mapper  = (ObjectMapper)      getServletContext().getAttribute(ScheduleContextListener.MAPPER);
    }

    /**
     * GET /schedule
     *
     * Description:
     *   Fetch the current driver’s schedule.
     *   Requires authentication and DRIVER role.
     *
     * Headers:
     *   - Authorization: Bearer <JWT access token>
     *
     * Query params:
     *   - none (driver is inferred from JWT token)
     *
     * 200 Response JSON:
     *   { "timeslots": [ "Mon 09:00–11:00", ... ] }
     *
     * 401: { "error": "Unauthorized", "detail": "Missing or invalid access token" }
     * 403: { "error": "Forbidden", "detail": "Requires DRIVER role" }
     * 500: { "error": "invalid schedule data in storage" }
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var driver = requireCurrentDriverOrFail(resp);
        if (driver == null) return;

        try {
            var schedule = scheduleService.get(driver.getId());
            writeJson(resp, 200, mapper.readTree(schedule.getTimeslotsAsString()));
        } catch (InvalidScheduleException e) {
            serverError(resp, "invalid schedule data in storage");
        }
    }

    /**
     * POST /schedule/timeslots
     *
     * Description:
     *   Add a new timeslot to the current driver’s schedule.
     *   Requires authentication and DRIVER role.
     *
     * Body params (JSON, required):
     *   - day       : integer (0=Sun, 1=Mon, …, 6=Sat)
     *   - startHour : integer (0–23)
     *   - startMin  : integer (0–59)
     *   - endHour   : integer (0–23)
     *   - endMin    : integer (0–59)
     *
     * 201 Response JSON:
     *   {
     *     "timeslots": [ "Mon 09:00–11:00", ... ]
     *   }
     *
     * 400: { "error": "Invalid JSON body for timeslot" }
     * 400: { "error": "<validation message>" }
     * 401: { "error": "Unauthorized", "detail": "Missing or invalid access token" }
     * 403: { "error": "Forbidden", "detail": "Requires DRIVER role" }
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!"/timeslots".equals(path(req))) { resp.sendError(404); return; }


        var driver = requireCurrentDriverOrFail(resp);
        if (driver == null) return;



        // when wrong body params are given → 400
        final Timeslot body;
        try {
            body = mapper.readValue(req.getInputStream(), Timeslot.class);
        } catch (IOException e) {
            badRequest(resp, "Invalid JSON body for timeslot");
            return;
        }

        // 3) addTimeslots
        try {
            var saved = scheduleService.addTimeslots(
                    driver.getId(), body.day, body.startHour, body.startMin, body.endHour, body.endMin);
            writeJson(resp, 201, mapper.readTree(saved.getTimeslotsAsString()));
        } catch (InvalidTimeRangeException e) {
            badRequest(resp, e.getMessage()); // 400
        }
    }

    /**
     * DELETE /schedule/timeslots
     *
     * Description:
     *   Remove a timeslot from the current driver’s schedule.
     *   Requires authentication and DRIVER role.
     *
     * Body params (JSON, required):
     *   - day, startHour, startMin, endHour, endMin (same as POST)
     *
     * 200 Response JSON:
     *   {
     *     "timeslots": [ "..." ] // updated timeslot list
     *   }
     *
     * 400: { "error": "invalid JSON body for timeslot" }
     * 401: { "error": "Unauthorized", "detail": "Missing or invalid access token" }
     * 403: { "error": "Forbidden", "detail": "Requires DRIVER role" }
     * 500: { "error": "unexpected server error" }
     *
     * ---
     *
     * DELETE /schedule/clear
     *
     * Description:
     *   Clear all timeslots for the current driver.
     *
     * 200 Response JSON:
     *   { "timeslots": [] }
     */
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String p = path(req);

        // 1) check driverId -> 400
        var driver = requireCurrentDriverOrFail(resp);
        if (driver == null) return;


        try {
            if ("/clear".equals(p)) {
                var cleared = scheduleService.clear(driver.getId());
                writeJson(resp, 200, mapper.readTree(cleared.getTimeslotsAsString()));
                return;
            }

            if (!"/timeslots".equals(p)) { resp.sendError(404); return; }

            // 2)  when wrong body params are given → 400
            Timeslot body;
            try {
                body = mapper.readValue(req.getInputStream(), Timeslot.class);
            } catch (IOException ex) {
                badRequest(resp, "invalid JSON body for timeslot");
                return;
            }
            // 3) removeTimeslot

            var saved = scheduleService.removeTimeslots(
                    driver.getId(), body.day, body.startHour, body.startMin, body.endHour, body.endMin);
            writeJson(resp, 200, mapper.readTree(saved.getTimeslotsAsString()));

        } catch (InvalidTimeRangeException e) {          // InvalidTimeRangeException → 400
            badRequest(resp, e.getMessage());
        } catch (Exception e) {                          // other error → 500
            serverError(resp, "unexpected server error");
        }
    }

    // --- helpers & DTO ---
    /**
     * Resolve current user from SecurityContext and ensure role=DRIVER.
     */
    private User requireCurrentDriverOrFail(HttpServletResponse resp) throws IOException {
        String email = currentEmail();
        if (email == null) {
            unauthorized(resp, "Missing or invalid access token");
            return null;
        }

        try {
            var uOpt = userService.findByEmail(email);
            if (uOpt.isEmpty()) {
                unauthorized(resp, "User not found");
                return null;
            }
            var user = uOpt.get();
            if (user.getRole() != User.Role.DRIVER) {
                forbidden(resp, "Requires DRIVER role");
                return null;
            }
            return user;
        } catch (Exception e) {
            serverError(resp, "failed to resolve current user");
            return null;
        }
    }



    // DTO for request bodies
    public static class Timeslot {
        public int day, startHour, startMin, endHour, endMin;
    }
}
