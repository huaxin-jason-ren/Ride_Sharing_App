package com.unimelb.swen90007.reactexampleapi.api.rider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unimelb.swen90007.reactexampleapi.api.BaseResource;
import com.unimelb.swen90007.reactexampleapi.api.RideContextListener;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.service.ConflictException;
import com.unimelb.swen90007.reactexampleapi.service.rider.RiderRideService;

import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;

@WebServlet(name = "riderRides", urlPatterns = {"/rider/rides/*"})
public class RiderRideResource extends BaseResource {
    private RiderRideService rider;

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config);
        this.rider = (RiderRideService) getServletContext().getAttribute("riderRideService");
        if (rider == null) throw new IllegalStateException("RiderRideService not initialized");
    }

    // POST /rider/rides/quote
    // POST /rider/rides        (create)
    // GET  /rider/rides/current
    // GET  /rider/rides/{id}   (optional view by id)
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        switch (path(req)) {
            case "/quote" -> handleQuote(req, resp);
            case "" , "/" -> handleCreate(req, resp);
            default -> methodNotAllowed(resp);
        }
    }

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String p = path(req);
        if ("/current".equals(p)) { handleCurrent(req, resp); return; }
        if (p.matches("^/\\d+$")) { handleGetOne(req, resp); return; }
        methodNotAllowed(resp);
    }

    private void handleQuote(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pickup = req.getParameter("pickupPostcode");
        String drop   = req.getParameter("dropPostcode");
        String when   = req.getParameter("scheduledAt");
        try {
            if (pickup == null || drop == null || when == null) {
                badRequest(resp, "pickupPostcode, dropPostcode, scheduledAt are required");
                return;
            }
            var q = rider.quote(pickup, drop, Instant.parse(when));
            writeJson(resp, 200, q);
            } catch (IllegalArgumentException e) { badRequest(resp, e.getMessage()); }
        catch (Exception e) { serverError(resp, "Quote failed"); }
        }

    private void handleCreate(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer riderId = debugId(req, "X-Debug-RiderId");
        if (riderId == null) { unauthorized(resp, "X-Debug-RiderId required"); return; }

        String pickup = req.getParameter("pickupPostcode");
        String drop   = req.getParameter("dropPostcode");
        String when   = req.getParameter("scheduledAt");
        String epcStr = req.getParameter("expectedPriceCents"); // optional

        Integer expectedPriceCents = null;
        if (epcStr != null && !epcStr.isBlank()) {
            try { expectedPriceCents = Integer.valueOf(epcStr); }
            catch (NumberFormatException nfe) { badRequest(resp, "expectedPriceCents must be an integer"); return; }
        }

        try {
            Ride r = rider.requestRide(riderId, pickup, drop, Instant.parse(when), expectedPriceCents);
            resp.setStatus(201);
            resp.setHeader("Location", req.getContextPath() + "/rider/rides/" + r.getId());
            writeJson(resp, 201, r);
        } catch (IllegalArgumentException e) {
            badRequest(resp, e.getMessage());
        } catch (ConflictException e) { // quote mismatch -> 409
            resp.setStatus(409);
            resp.setContentType("application/json");
            mapper.writeValue(resp.getOutputStream(), Map.of("error", e.getMessage()));
        } catch (Exception e) {
            serverError(resp, "Create ride failed");
        }
    }

    private void handleCurrent(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var riderId = debugId(req, "X-Debug-RiderId");
        if (riderId == null) { unauthorized(resp, "X-Debug-RiderId required"); return; }
        rider.getCurrent(riderId).ifPresentOrElse(
                r -> {
                    try {
                        writeJson(resp, 200, r);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                },
                () -> {
                    try {
                        notFound(resp);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                }
        );
    }

    private void handleGetOne(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int id = Integer.parseInt(req.getPathInfo().substring(1));
        try {
            Ride r = rider.getById(id); // throws if not found
            writeJson(resp, 200, r);
        } catch (IllegalArgumentException e) {
            notFound(resp);
        }
    }
}
