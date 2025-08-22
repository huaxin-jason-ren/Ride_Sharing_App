package com.unimelb.swen90007.reactexampleapi.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unimelb.swen90007.reactexampleapi.service.ScheduleService;
import com.unimelb.swen90007.reactexampleapi.model.InvalidTimeRangeException;
import com.unimelb.swen90007.reactexampleapi.model.InvalidScheduleException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.util.Map;

/**
 * API resource for driver schedules.
 *
 * Supports:
 *   GET    /schedule?driverId=1
 *   POST   /schedule/timeslots?driverId=1
 *   DELETE /schedule/timeslots?driverId=1
 *   DELETE /schedule/clear?driverId=1
 *
 * All responses are JSON.
 */
@WebServlet(name = "schedule", urlPatterns = {"/schedule", "/schedule/*"})
public class ScheduleResource extends HttpServlet {
    private ScheduleService service;
    private ObjectMapper mapper;

    @Override
    public void init() {
        this.service = (ScheduleService) getServletContext().getAttribute(ScheduleContextListener.SCHEDULE_SERVICE);
        this.mapper  = (ObjectMapper)      getServletContext().getAttribute(ScheduleContextListener.MAPPER);
    }

    // --- GET /schedule?driverId=1 ---
    // Params:
    //   query: driverId (int)
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String driverIdRaw = req.getParameter("driverId");
        int driverId;
        try {
            driverId = Integer.parseInt(driverIdRaw);
        } catch (Exception ex) {
            badRequest(resp, "driverId must be an integer");
            return;
        }

        try {
            var schedule = service.get(driverId);
            ok(resp, schedule.getTimeslotsAsString());
        } catch (InvalidScheduleException e) {
            serverError(resp, "invalid schedule data in storage");
        }
    }

    // --- POST /schedule/timeslots?driverId=1 ---
    // Params:
    //   query: driverId (int)
    //   body:  Timeslot { day, startHour, startMin, endHour, endMin }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!"/timeslots".equals(path(req))) { resp.sendError(404); return; }

        // 1)check  driverId
        final String driverIdRaw = req.getParameter("driverId");
        final int driverId;
        try {
            driverId = Integer.parseInt(driverIdRaw);
        } catch (NumberFormatException e) {
            badRequest(resp, "driverId must be an integer");
            return;
        }

        // 2) when wrong body params are given → 400
        final Timeslot body;
        try {
            body = mapper.readValue(req.getInputStream(), Timeslot.class);
        } catch (IOException e) {
            badRequest(resp, "Invalid JSON body for timeslot");
            return;
        }

        // 3) addTimeslots
        try {
            var saved = service.addTimeslots(
                    driverId, body.day, body.startHour, body.startMin, body.endHour, body.endMin);
            created(resp, saved.getTimeslotsAsString());
        } catch (InvalidTimeRangeException e) {
            badRequest(resp, e.getMessage()); // 400
        }
    }

    // --- DELETE /schedule/timeslots?driverId=1 ---
    // Params:
    //   query: driverId (int)
    //   body:  Timeslot { day, startHour, startMin, endHour, endMin }
    //
    // AND
    //
    // --- DELETE /schedule/clear?driverId=1 ---
    // Params:
    //   query: driverId (int)
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String p = path(req);

        // 1) check driverId -> 400
        String driverIdRaw = req.getParameter("driverId");
        int driverId;
        try {
            driverId = Integer.parseInt(driverIdRaw);
        } catch (Exception ex) {
            badRequest(resp, "driverId must be an integer");
            return;
        }

        try {
            if ("/clear".equals(p)) {
                var cleared = service.clear(driverId);
                ok(resp, cleared.getTimeslotsAsString());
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

            var saved = service.removeTimeslots(
                    driverId, body.day, body.startHour, body.startMin, body.endHour, body.endMin);
            ok(resp, saved.getTimeslotsAsString());

        } catch (InvalidTimeRangeException e) {          // InvalidTimeRangeException → 400
            badRequest(resp, e.getMessage());
        } catch (Exception e) {                          // other error → 500
            serverError(resp, "unexpected server error");
        }
    }

    // --- helpers & DTO ---
    // helper
    private void serverError(HttpServletResponse r, String msg) throws IOException {
        r.setStatus(500);
        r.setContentType("application/json");
        mapper.writeValue(r.getOutputStream(), Map.of("error", msg));
    }
    private String path(HttpServletRequest req){
        var pi = req.getPathInfo();
        return (pi==null)?"":pi;
    }

    private void ok(HttpServletResponse r, String json) throws IOException {
        r.setStatus(200);
        r.setContentType("application/json");
        r.getWriter().write(json);
    }

    private void created(HttpServletResponse r, String json) throws IOException {
        r.setStatus(201);
        r.setContentType("application/json");
        r.getWriter().write(json);
    }

    private void badRequest(HttpServletResponse r, String msg) throws IOException {
        r.setStatus(400);
        r.setContentType("application/json");
        mapper.writeValue(r.getOutputStream(), Map.of("error", msg));
    }

    // DTO for request bodies
    public static class Timeslot {
        public int day, startHour, startMin, endHour, endMin;
    }
}
