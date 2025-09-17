package com.unimelb.swen90007.reactexampleapi.api.driver;

import com.unimelb.swen90007.reactexampleapi.api.BaseResource;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.service.ConflictException;
import com.unimelb.swen90007.reactexampleapi.service.driver.DriverRideService;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Driver-side ride operations.
 *
 * Base path: /driver/rides/*
 *
 * Auth/Test header (required for every endpoint here):
 *   - X-Debug-DriverId: <int>  // temporary test header to identify the driver
 *
 * Status codes used:
 *   - 200 OK           : request succeeded
 *   - 401 Unauthorized : missing/invalid X-Debug-DriverId
 *   - 404 Not Found    : no current ride / ride not found for driver context
 *   - 405 Method Not Allowed : wrong HTTP method or path
 *   - 409 Conflict     : invalid state transition (e.g., accept on non-REQUESTED ride)
 *   - 500 Server Error : unexpected error
 */

@WebServlet(name = "driverRides", urlPatterns = {"/driver/rides/*"})
public class DriverRideResource extends BaseResource {
    private DriverRideService driver;

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config); // ensures BaseResource.mapper is ready
        this.driver = (DriverRideService) getServletContext().getAttribute("driverRideService");
        if (driver == null) throw new IllegalStateException("DriverRideService not initialized");
    }

    /**
     * GET /driver/rides/available
     *
     * Description:
     *   Returns the list of REQUESTED (unassigned) rides visible to the driver,
     *   subject to driver availability rules (enforced by the service).
     *
     * Headers:
     *   - X-Debug-DriverId: <int> (required)
     *
     * Request: no query/body
     *
     * 200 Response JSON:
     *   {
     *     "items": [ Ride, ... ]
     *   }
     *   where Ride is your domain JSON (e.g., { "id": 1, "pickupPostcode": "3000", ... })
     *
     * 401: { "error": "Unauthorized", "detail": "X-Debug-DriverId required" }
     * 500: { "error": "List available failed" }
     *
     * GET /driver/rides/current
     *
     * Description:
     *   Returns the driver's current in-progress ride (e.g., ACCEPTED/ENROUTE),
     *   if any.
     *
     * Headers:
     *   - X-Debug-DriverId: <int> (required)
     *
     * 200 Response JSON:
     *   Ride
     *
     * 401: { "error": "Unauthorized", "detail": "X-Debug-DriverId required" }
     * 404: { "error": "Not found" }  // no current ride
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String p = path(req);
        if ("/available".equals(p)) {
            handleListAvailable(req, resp);
            return;
        }
        if ("/current".equals(p)) {
            handleCurrent(req, resp);
            return;
        }
        methodNotAllowed(resp);
    }

    /**
     * POST /driver/rides/{id}/accept
     *
     * Description:
     *   Driver attempts to accept a REQUESTED ride.
     *   On success, assigns the driver and returns the updated Ride.
     *
     * Headers:
     *   - X-Debug-DriverId: <int> (required)
     *
     * Path Params:
     *   - {id}: integer ride id
     *
     * Body: none
     *
     * 200 Response JSON:
     *   Ride  // updated ride now in ACCEPTED with driverUserId set
     *
     * 401: { "error": "Unauthorized", "detail": "X-Debug-DriverId required" }
     * 409: { "error": "Ride not in REQUESTED or already assigned" }
     * 500: { "error": "Accept ride failed: <message>" }
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String p = path(req);
        if (p.matches("^/\\d+/accept$")) {
            handleAccept(req, resp);
            return;
        }
        if (p.matches("^/\\d+/enroute$")) {
            handleEnroute(req, resp);
            return;
        }
        if (p.matches("^/\\d+/complete$")) {
            handleComplete(req, resp);
            return;
        }
        methodNotAllowed(resp);
    }

    private void handleListAvailable(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var driverId = debugId(req, "X-Debug-DriverId");
        if (driverId == null) {
            unauthorized(resp, "X-Debug-DriverId required");
            return;
        }
        List<Ride> items = driver.listAvailable(driverId);
        writeJson(resp, 200, Map.of("items", items));
    }

    private void handleCurrent(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var driverId = debugId(req, "X-Debug-DriverId");
        if (driverId == null) {
            unauthorized(resp, "X-Debug-DriverId required");
            return;
        }

        var cur = driver.getCurrent(driverId);
        if (cur.isPresent()) {
            writeJson(resp, 200, cur.get());
        } else {
            notFound(resp);
        }
    }

    private void handleAccept(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var driverId = debugId(req, "X-Debug-DriverId");
        if (driverId == null) {
            unauthorized(resp, "X-Debug-DriverId required");
            return;
        }
        Integer rideId = pathId(req, resp);
        if (rideId == null) return;
        try {
            var updated = driver.accept(rideId, driverId);
            writeJson(resp, 200, updated);
        } catch (ConflictException e) {
            conflict(resp, "Ride not in REQUESTED or already assigned");
        } catch (Exception e) {
            e.printStackTrace();
            serverError(resp, "Accept ride failed: " + e.getMessage());
        }
    }

    private void handleEnroute(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var driverId = debugId(req, "X-Debug-DriverId");
        if (driverId == null) { 
            unauthorized(resp, "X-Debug-DriverId required"); 
            return; 
        }
        Integer rideId = pathId(req, resp);
        if (rideId == null) return;
        try { 
            var updated = driver.enroute(rideId, driverId); 
            writeJson(resp, 200, updated); 
        }
        catch (Exception e) { 
            serverError(resp, "Enroute failed: " + e.getMessage()); }
    }

    private void handleComplete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var driverId = debugId(req, "X-Debug-DriverId");
        if (driverId == null) { 
            unauthorized(resp, "X-Debug-DriverId required"); 
            return; 
        }
        Integer rideId = pathId(req, resp);
        if (rideId == null) return;
        try { 
            var updated = driver.complete(rideId, driverId); 
            writeJson(resp, 200, updated); 
        }
        catch (Exception e) { 
            serverError(resp, "Complete failed: " + e.getMessage()); 
        }
    }

    private Integer pathId(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pi = req.getPathInfo();
        if (pi == null) { badRequest(resp, "Ride id required in path"); return null; }
        String[] parts = pi.split("/");
        if (parts.length < 2 || parts[1] == null || parts[1].isBlank()) {
            badRequest(resp, "Ride id required in path");
            return null;
        }
        try {
            return Integer.parseInt(parts[1]);
        } catch (NumberFormatException nfe) {
            badRequest(resp, "Ride id must be an integer");
            return null;
        }
    }
}