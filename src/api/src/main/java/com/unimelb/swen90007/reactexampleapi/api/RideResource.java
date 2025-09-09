package com.unimelb.swen90007.reactexampleapi.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.service.RideService;
import com.unimelb.swen90007.reactexampleapi.service.ConflictException;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@WebServlet(name = "rides", urlPatterns = {"/rides", "/rides/*"})
public class RideResource extends BaseResource {
    private RideService rideService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config); // <-- critical
        this.rideService = (RideService) getServletContext().getAttribute(RideContextListener.RIDE_SERVICE);
        if (rideService == null) throw new IllegalStateException("RideService not initialized");
    }

    // POST /rides (rider creates)
    // POST /rides/{id}/accept (driver accepts)
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String p = path(req);
        if (p.matches("^/\\d+/accept$")) { handleAccept(req, resp); return; }
        if ("".equals(p) || "/".equals(p)) { handleCreate(req, resp); return; }
        methodNotAllowed(resp);
    }

    // GET /rides/{id}
    // GET /rides/available (driver)
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String p = path(req);
        if ("/available".equals(p)) { handleListAvailable(req, resp); return; }
        if (p.matches("^/\\d+$")) { handleGetOne(req, resp); return; }
        methodNotAllowed(resp);
    }

    // ---------- Handlers ----------
    private void handleCreate(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer riderId = debugId(req, "X-Debug-RiderId");
        if (riderId == null) { unauthorized(resp, "X-Debug-RiderId required"); return; }

        String pickup = req.getParameter("pickupPostcode");
        String drop   = req.getParameter("dropPostcode");
        String when   = req.getParameter("scheduledAt");
        String epcStr = req.getParameter("expectedPriceCents"); // optional

        Integer expectedPriceCents = (epcStr == null || epcStr.isBlank()) ? null : Integer.valueOf(epcStr);

        try {
            Ride ride = rideService.requestRide(
                    riderId, pickup, drop, Instant.parse(when), expectedPriceCents
            );
            resp.setHeader("Location", req.getContextPath() + "/rides/" + ride.getId());
            writeJson(resp, 201, ride);
        } catch (IllegalArgumentException e) {
            badRequest(resp, e.getMessage());
        } catch (ConflictException e) {
            // quote mismatch -> 409 with fresh quote for UI to confirm again
            resp.setStatus(409);
            resp.setContentType("application/json");
            mapper.writeValue(resp.getOutputStream(), Map.of("error", e.getMessage()));
        } catch (Exception e) {
            serverError(resp, "Create ride failed: " + e.getMessage());
        }
    }

    private void handleListAvailable(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var driverId = debugId(req, "X-Debug-DriverId");
        if (driverId == null) { unauthorized(resp, "X-Debug-DriverId required"); return; }

        try {
            List<Ride> items = rideService.listAvailable();
            writeJson(resp, 200, Map.of("items", items));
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
            writeJson(resp, 200, updated);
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
            writeJson(resp, 200, ride);
            mapper.writeValue(resp.getOutputStream(), ride);
        } catch (IllegalArgumentException e) { notFound(resp); }
        catch (Exception e) { serverError(resp, "Get ride failed"); }
    }

}
