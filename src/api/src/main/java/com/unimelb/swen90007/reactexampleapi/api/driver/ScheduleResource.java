package com.unimelb.swen90007.reactexampleapi.api.driver;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unimelb.swen90007.reactexampleapi.api.BaseResource;
import com.unimelb.swen90007.reactexampleapi.api.context_listener.ObjectMapperContextListener;
import com.unimelb.swen90007.reactexampleapi.api.context_listener.ScheduleServiceContextListener;
import com.unimelb.swen90007.reactexampleapi.api.context_listener.UserServiceContextListener;
import com.unimelb.swen90007.reactexampleapi.api.exception.ForbiddenException;
import com.unimelb.swen90007.reactexampleapi.api.exception.InvalidParameterException;
import com.unimelb.swen90007.reactexampleapi.api.exception.UnauthorizedException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;
import com.unimelb.swen90007.reactexampleapi.service.ScheduleService;
import com.unimelb.swen90007.reactexampleapi.model.Driver;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidTimeRangeException;
import com.unimelb.swen90007.reactexampleapi.service.UserService;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;
import com.unimelb.swen90007.reactexampleapi.service.exception.UserNotFoundException;
import com.unimelb.swen90007.reactexampleapi.util.StringUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

/**
 * API resource for driver schedules.
 *
 * Authentication:
 *   Requires a valid JWT access token in the Authorization header.
 *   The authenticated user must have role = DRIVER.
 */
@WebServlet(name = "schedule", urlPatterns = {"/driver/schedule", "/driver/schedule/*"})
public class ScheduleResource extends BaseResource  {
    private ScheduleService scheduleService;
    private ObjectMapper mapper;
    private UserService userService;

    @Override
    public void init() {
        this.scheduleService = (ScheduleService) getServletContext().getAttribute(ScheduleServiceContextListener.SCHEDULE_SERVICE);
        this.userService = (UserService) getServletContext().getAttribute(UserServiceContextListener.USER_SERVICE);
        this.mapper  = (ObjectMapper)      getServletContext().getAttribute(ObjectMapperContextListener.MAPPER);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleGetSchedule(resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        switch (path(req)) {
            case "/timeslots" -> handleAddTimeslot(req, resp);
            default -> badRequest(resp, "Invalid path");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        switch (path(req)) {
            case "/clear" -> handleClear(resp);
            default -> badRequest(resp, "Invalid path");
        }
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
    private void handleGetSchedule(HttpServletResponse resp) throws IOException {
        try {
            var driver = getCurrentDriverOrFail(resp);

            var schedule = scheduleService.findByDriverId(driver.getId());
            writeJson(resp, 200, mapper.readTree(schedule.getTimeslotsAsString()));
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (ForbiddenException | UserNotFoundException e) {
            forbidden(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Get schedule failed");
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
     * 409: { "error": "Version mismatch" }
     * 500: { "error": "Add timeslots failed" }
     */
    private void handleAddTimeslot(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            var driver = getCurrentDriverOrFail(resp);

            // when wrong body params are given → 400
            final Timeslot body;
            try {
                body = mapper.readValue(req.getInputStream(), Timeslot.class);
            } catch (IOException e) {
                throw new InvalidParameterException("Invalid JSON body for timeslot");
            }

            // addTimeslots
            var saved = scheduleService.addTimeslots(
                    driver.getId(), 
                    body.day, 
                    body.startHour, 
                    body.startMin, 
                    body.endHour, 
                    body.endMin);

            writeJson(resp, 201, mapper.readTree(saved.getTimeslotsAsString()));
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (ForbiddenException | UserNotFoundException e) {
            forbidden(resp, e.getMessage());
        } catch (InvalidParameterException | InvalidTimeRangeException e) {
            badRequest(resp, e.getMessage());
        } catch (VersionMismatchedException e) {
            conflict(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Add timeslots failed");
        }
    }
    /**
     * DELETE /schedule/clear
     *
     * Description:
     *   Clear all timeslots for the current driver.
     *
     * 200 Response JSON:
     *   { "timeslots": [] }
     *
     * 401: { "error": "Unauthorized", "detail": "Missing or invalid access token" }
     * 403: { "error": "Forbidden", "detail": "Requires DRIVER role" }
     * 409: { "error": "Version mismatch" }
     * 500: { "error": "Clear schedule failed" }
     */
    private void handleClear(HttpServletResponse resp) throws IOException {
        try {
            var driver = getCurrentDriverOrFail(resp);
            var cleared = scheduleService.clear(driver.getId());

            writeJson(resp, 200, mapper.readTree(cleared.getTimeslotsAsString()));
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (ForbiddenException | UserNotFoundException e) {
            forbidden(resp, e.getMessage());
        } catch (VersionMismatchedException e) {
            conflict(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Clear schedule failed");
        }
    }

    private Driver getCurrentDriverOrFail(HttpServletResponse resp) throws ForbiddenException, UnauthorizedException, InternalServiceException, UserNotFoundException {
        String email = currentEmail();
        if (StringUtil.isBlank(email)) {
            throw new UnauthorizedException("Missing or invalid access token");
        }

        return userService.findDriverByEmail(email);
    }

    // DTO for request bodies
    public static class Timeslot {
        public int day, startHour, startMin, endHour, endMin;
    }
}
