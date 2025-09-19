package com.unimelb.swen90007.reactexampleapi.api.driver;

import com.unimelb.swen90007.reactexampleapi.api.BaseResource;
import com.unimelb.swen90007.reactexampleapi.api.auth.AuthContextListener;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.model.User;
import com.unimelb.swen90007.reactexampleapi.service.ConflictException;
import com.unimelb.swen90007.reactexampleapi.service.UserService;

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
 * Auth:
 * Uses JWT via TokenAuthenticationFilter. The current user is resolved from
 * Spring Security's SecurityContext; no X-Debug headers are used anymore.
 *
 * Status codes used:
 *   - 200 OK           : request succeeded
 *   - 401 Unauthorized : no/invalid token or user is not a DRIVER
 *   - 404 Not Found    : no current ride / ride not found for driver context
 *   - 405 Method Not Allowed : wrong HTTP method or path
 *   - 409 Conflict     : invalid state transition (e.g., accept on non-REQUESTED ride)
 *   - 500 Server Error : unexpected error
 */

@WebServlet(name = "driverRides", urlPatterns = {"/driver/rides/*"})
public class DriverRideResource extends BaseResource {
    private DriverRideService driver;
    private UserService userService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config); // ensures BaseResource.mapper is ready
        this.driver = (DriverRideService) getServletContext().getAttribute("driverRideService");
        this.userService = (UserService) getServletContext().getAttribute(AuthContextListener.USER_SERVICE);
        if (driver == null) throw new IllegalStateException("DriverRideService not initialized");
    }

    /**
     * GET /driver/rides/available
     *
     * Description:
     *   Returns the list of REQUESTED (unassigned) rides visible to the driver,
     *   subject to driver availability rules (enforced by the service).
     * Authentication:
     *   Requires a valid JWT access token in the Authorization header.
     *   The authenticated user must have role = DRIVER.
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
     * 401: { "error": "Unauthorized", "detail": "Missing/invalid access token" }
     * 403: { "error": "Forbidden", "detail": "Requires DRIVER role" }
     * 500: { "error": "List available failed" }
     *
     * GET /driver/rides/current
     *
     * Description:
     *   Returns the driver's current in-progress ride (e.g., ACCEPTED/ENROUTE),
     *   if any.
     * Authentication:
     *   Requires a valid JWT access token in the Authorization header.
     *   The authenticated user must have role = DRIVER.
     *
     * 200 Response JSON:
     *   Ride
     *
     * 401: { "error": "Unauthorized", "detail": "Missing/invalid access token" }
     * 403: { "error": "Forbidden", "detail": "Requires DRIVER role" }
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
     * Authentication:
     *   Requires a valid JWT access token in the Authorization header.
     *   The authenticated user must have role = DRIVER.
     *
     * Path Params:
     *   - {id}: integer ride id
     *
     * Body: none
     *
     * 200 Response JSON:
     *   Ride  // updated ride now in ACCEPTED with driverUserId set
     *
     * 401: { "error": "Unauthorized", "detail": "Missing/invalid access token" }
     * 403 :{ "error": "Forbidden", "detail": "Requires DRIVER role" }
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
        methodNotAllowed(resp);
    }

    private void handleListAvailable(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String email = currentEmail();
        if (email == null) { unauthorized(resp, "Missing or invalid access token"); return; }

        final User user;
        try {
            user = userService.findByEmail(email)
                    .orElseThrow(() -> new IllegalStateException("User not found"));
        } catch (DaoException e) {
            serverError(resp, "Failed to load current user");
            return;
        }
        Integer driverId = user.getId();

        var cur = driver.getCurrent(driverId);
        if (cur.isPresent()) {
            writeJson(resp, 200, cur.get());
        } else {
            notFound(resp);
        }

        List<Ride> items = driver.listAvailable(driverId);
        writeJson(resp, 200, Map.of("items", items));
    }

    private void handleCurrent(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String email = currentEmail();
        if (email == null) { unauthorized(resp, "Missing or invalid access token"); return; }

        final User user;
        try {
            user = userService.findByEmail(email)
                    .orElseThrow(() -> new IllegalStateException("User not found"));
        } catch (DaoException e) {
            serverError(resp, "Failed to load current user");
            return;
        }
        Integer driverId = user.getId();

        var cur = driver.getCurrent(driverId);
        if (cur.isPresent()) {
            writeJson(resp, 200, cur.get());
        } else {
            notFound(resp);
        }
    }

    private void handleAccept(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String email = currentEmail();
        if (email == null) { unauthorized(resp, "Missing or invalid access token"); return; }

        final User user;
        try {
            user = userService.findByEmail(email)
                    .orElseThrow(() -> new IllegalStateException("User not found"));
        } catch (DaoException e) {
            serverError(resp, "Failed to load current user");
            return;
        }

        Integer driverId = user.getId();
        int rideId = Integer.parseInt(req.getPathInfo().split("/")[1]);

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
}