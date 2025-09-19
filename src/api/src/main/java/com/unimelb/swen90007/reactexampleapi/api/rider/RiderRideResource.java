package com.unimelb.swen90007.reactexampleapi.api.rider;

import com.unimelb.swen90007.reactexampleapi.api.BaseResource;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.api.auth.AuthContextListener;
import com.unimelb.swen90007.reactexampleapi.model.User;
import com.unimelb.swen90007.reactexampleapi.service.UserService;
import com.unimelb.swen90007.reactexampleapi.service.ConflictException;
import com.unimelb.swen90007.reactexampleapi.service.rider.RiderRideService;

import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;
/**
 * Rider-side ride operations.
 *
 * Base path: /rider/rides/*
 *
 * Description:
 *   Creates a ride request for the rider. The service validates funds,
 *   rechecks fare, and may 409 if the client’s expected price is stale.
 *
 * Authentication:
 *   Requires a valid JWT access token in the Authorization header.
 *   The authenticated user must have role = RIDER.
 *
 * Status codes used:
 *   - 200 OK
 *   - 201 Created
 *   - 401 Unauthorized        // missing/invalid token
 *   - 404 Not Found           // no current ride or id not found
 *   - 405 Method Not Allowed  // wrong HTTP method or path
 *   - 409 Conflict            // fare confirmation mismatch / business conflict
 *   - 500 Server Error
 */
@WebServlet(name = "riderRides", urlPatterns = {"/rider/rides/*"})
public class RiderRideResource extends BaseResource {
    private RiderRideService rider;
    private UserService userService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config);
        this.rider = (RiderRideService) getServletContext().getAttribute("riderRideService");
        this.userService = (UserService) getServletContext().getAttribute(AuthContextListener.USER_SERVICE);
        if (rider == null) throw new IllegalStateException("RiderRideService not initialized");

    }

    /**
     * POST /rider/rides/quote
     *
     * Description:
     *   Returns a fare quote based on pickup/destination postcodes and the scheduled time.
     *   No rider identity is required for quoting.
     *
     * Headers:
     *   - none (X-Debug-RiderId not required)
     *
     * Form params (all required):
     *   - pickupPostcode : string (4-digit AU postcode, e.g., "3000")
     *   - dropPostcode   : string (4-digit AU postcode)
     *
     * 200 Response JSON:
     *   {
     *     "pickupPostcode": "3000",
     *     "dropPostcode": "3045",
     *     "fareCents": 6000,
     *   }
     *
     * 400: { "error": "<validation message>" }
     * 500: { "error": "Quote failed" }
     *
     * POST /rider/rides
     *
     * Description:
     *   Creates a ride request for the rider. The service validates funds,
     *   rechecks fare, and may 409 if the client’s expected price is stale.
     *

     *
     * Form params (all required):
     *   - pickupPostcode       : string (4-digit AU postcode)
     *   - dropPostcode         : string (4-digit AU postcode)
     *   - expectedPriceCents   : integer — last quoted fare used for client-side confirmation;
     *                             if mismatched, returns 409 with an error message.
     *
     * 201 Response headers:
     *   - Location: /rider/rides/{id}
     *
     * 201 Response JSON:
     *   Ride // your domain object JSON (id, pickupPostcode, dropPostcode, scheduledAt, status, etc.)
     *
     * 400: { "error": "<validation message>" }
     * 401: { "error": "Unauthorized", "detail": "missing/invalid token" }
     * 409: { "error": "<quote mismatch or other conflict>" }
     * 500: { "error": "Create ride failed" }
     */
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        switch (path(req)) {
            case "/quote" -> handleQuote(req, resp);
            case "" , "/" -> handleCreate(req, resp);
            default -> methodNotAllowed(resp);
        }
    }

    /**
     * GET /rider/rides/current
     *
     * Description:
     *   Fetches the rider’s “current” ride if any (e.g., last created that is not COMPLETED/CANCELLED),
     *   as defined by RiderRideService#getCurrent.
     *

     *
     * 200 Response JSON:
     *   Ride
     *
     * 401: { "error": "Unauthorized", "detail": "missing/invalid token" }
     * 404: { "error": "Not found" } // no current ride
     */

    /**
     * GET /rider/rides/{id}
     *
     * Description:
     *   Returns a ride by id (no rider header required here by current implementation).
     *   If you later need access control, add checks in service or here.
     *
     * Path params:
     *   - {id}: integer ride id
     *
     * 200 Response JSON:
     *   Ride
     *
     * 404: { "error": "Not found" }
     */
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String p = path(req);
        if ("/current".equals(p)) { handleCurrent(req, resp); return; }
        if (p.matches("^/\\d+$")) { handleGetOne(req, resp); return; }
        methodNotAllowed(resp);
    }

    private void handleQuote(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pickup = trimOrNull(req.getParameter("pickupPostcode"));
        String drop   = trimOrNull(req.getParameter("dropPostcode"));
        try {
            if (pickup == null || drop == null) {
                badRequest(resp, "pickupPostcode, dropPostcode are required");
                return;
            }
            var q = rider.quoteImmediate(pickup, drop);
            writeJson(resp, 200, q);
            } catch (IllegalArgumentException e) { badRequest(resp, e.getMessage()); }
        catch (Exception e) { serverError(resp, "Quote failed"); }
        }

    private void handleCreate(HttpServletRequest req, HttpServletResponse resp) throws IOException {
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
        Integer riderId = user.getId();

        String pickup = trimOrNull(req.getParameter("pickupPostcode"));
        String drop   = trimOrNull(req.getParameter("dropPostcode"));
        String epcStr = trimOrNull(req.getParameter("expectedPriceCents")); // required
        if (epcStr == null || epcStr.isBlank()) { badRequest(resp, "expectedPriceCents is required"); return; }
        Integer expectedPriceCents;
        try { expectedPriceCents = Integer.valueOf(epcStr); }
        catch (NumberFormatException nfe) { badRequest(resp, "expectedPriceCents must be an integer"); return; }

        try {
            Ride r = rider.requestRideNow(riderId, pickup, drop, expectedPriceCents);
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

    private String trimOrNull(String s) {
        return (s == null) ? null : s.trim();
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
        Integer riderId = user.getId();
        if (riderId == null) return;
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
