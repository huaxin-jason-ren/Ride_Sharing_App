package com.unimelb.swen90007.reactexampleapi.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.service.RideService;
import com.unimelb.swen90007.reactexampleapi.service.ConflictException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@WebServlet(name = "rides", urlPatterns = {"/rides", "/rides/*"})
public class RideResource extends HttpServlet {
    private RideService rideService;
    private ObjectMapper mapper;

    @Override
    public void init() {
        this.rideService = (RideService) getServletContext().getAttribute(RideContextListener.RIDE_SERVICE);
        this.mapper = (ObjectMapper) getServletContext().getAttribute(RideContextListener.MAPPER);
        if (rideService == null || mapper == null) throw new IllegalStateException("RideService/mapper not initialized");
    }

    // POST /rides (rider creates)
    // POST /rides/quote
    // POST /rides/{id}/accept (driver accepts)
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String p = path(req);
        if ("/quote".equals(p)) { handleQuote(req, resp); return; }
        if (p.matches("^/\\d+/accept$")) { handleAccept(req, resp); return; }
        if ("".equals(p) || "/".equals(p)) { handleCreate(req, resp); return; }
        methodNotAllowed(resp);
    }

    // GET /rides/{id}
    // GET /rides/available (driver)
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String p = path(req);
        if ("/available".equals(p)) { handleListAvailable(req, resp); return; }
        if (p.matches("^/\\d+$")) { handleGetOne(req, resp); return; }
        methodNotAllowed(resp);
    }

    // ---------- Handlers ----------
    private void handleQuote(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var body = mapper.readValue(req.getInputStream(), QuoteBody.class);
        try {
            var q = rideService.quote(body.pickupPostcode, body.dropPostcode, Instant.parse(body.scheduledAt));
            resp.setStatus(200); resp.setContentType("application/json");
            mapper.writeValue(resp.getOutputStream(), q);
        } catch (IllegalArgumentException e) { badRequest(resp, e.getMessage()); }
        catch (Exception e) { serverError(resp, "Quote failed"); }
    }

    private void handleCreate(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var riderId = debugId(req, "X-Debug-RiderId");
        if (riderId == null) { unauthorized(resp, "X-Debug-RiderId required"); return; }

        var body = mapper.readValue(req.getInputStream(), CreateBody.class);
        try {
            Ride ride = rideService.requestRide(
                    riderId, body.pickupPostcode, body.dropPostcode, Instant.parse(body.scheduledAt)
            );
            resp.setStatus(201);
            resp.setHeader("Location", req.getContextPath() + "/rides/" + ride.getId());
            resp.setContentType("application/json");
            mapper.writeValue(resp.getOutputStream(), ride);
        } catch (IllegalArgumentException e) { badRequest(resp, e.getMessage()); }
        catch (Exception e) { serverError(resp, "Create ride failed: " + e.getMessage()); }
    }

    private void handleListAvailable(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var driverId = debugId(req, "X-Debug-DriverId");
        if (driverId == null) { unauthorized(resp, "X-Debug-DriverId required"); return; }

        try {
            List<Ride> items = rideService.listAvailable();
            resp.setStatus(200); resp.setContentType("application/json");
            mapper.writeValue(resp.getOutputStream(), Map.of("items", items));
        } catch (Exception e) { serverError(resp, "List available failed"); }
    }


    private void handleAccept(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var driverId = debugId(req, "X-Debug-DriverId");
        if (driverId == null) { unauthorized(resp, "X-Debug-DriverId required"); return; }

        int rideId = Integer.parseInt(req.getPathInfo().split("/")[1]);
        try {
            rideService.acceptRide(rideId, driverId);

            // If you switched to returning JSON, fetch & return updated ride:
            var updated = rideService.getById(rideId);
            resp.setStatus(200);
            resp.setContentType("application/json");
            mapper.writeValue(resp.getOutputStream(), updated);

        } catch (IllegalArgumentException e) {
            badRequest(resp, e.getMessage());
        } catch (ConflictException e) {
            conflict(resp, e.getMessage()); // <-- 409
        } catch (Exception e) {
            e.printStackTrace();
            serverError(resp, "Accept ride failed: " + e.getMessage());
        }
    }

    private void handleGetOne(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int rideId = Integer.parseInt(req.getPathInfo().substring(1));
        try {
            Ride ride = rideService.getById(rideId);
            resp.setStatus(200); resp.setContentType("application/json");
            mapper.writeValue(resp.getOutputStream(), ride);
        } catch (IllegalArgumentException e) { notFound(resp); }
        catch (Exception e) { serverError(resp, "Get ride failed"); }
    }

    // ---------- DTOs ----------
    public static class QuoteBody { public String pickupPostcode; public String dropPostcode; public String scheduledAt; }
    public static class CreateBody {
        public String pickupPostcode; public String dropPostcode; public String scheduledAt;
    }

    // ---------- helpers ----------
    private String path(HttpServletRequest req) { var pi = req.getPathInfo(); return (pi == null) ? "" : pi; }
    private Integer debugId(HttpServletRequest req, String header) {
        String h = req.getHeader(header);
        try { return (h == null || h.isBlank()) ? null : Integer.parseInt(h); } catch (NumberFormatException e) { return null; }
    }
    private void conflict(HttpServletResponse r, String msg) throws IOException {
        r.setStatus(409);
        r.setContentType("application/json");
        mapper.writeValue(r.getOutputStream(), Map.of("error", msg));
    }
    private void badRequest(HttpServletResponse r, String msg) throws IOException { r.setStatus(400); r.setContentType("application/json"); mapper.writeValue(r.getOutputStream(), Map.of("error", msg)); }
    private void notFound(HttpServletResponse r) throws IOException { r.setStatus(404); r.setContentType("application/json"); mapper.writeValue(r.getOutputStream(), Map.of("error", "Not found")); }
    private void unauthorized(HttpServletResponse r, String why) throws IOException { r.setStatus(401); r.setContentType("application/json"); mapper.writeValue(r.getOutputStream(), Map.of("error", "Unauthorized", "detail", why)); }
    private void methodNotAllowed(HttpServletResponse r) throws IOException { r.setStatus(405); r.setHeader("Allow", "GET, POST"); r.setContentType("application/json"); mapper.writeValue(r.getOutputStream(), Map.of("error", "Method not allowed")); }
    private void serverError(HttpServletResponse r, String msg) throws IOException { r.setStatus(500); r.setContentType("application/json"); mapper.writeValue(r.getOutputStream(), Map.of("error", msg)); }
}
