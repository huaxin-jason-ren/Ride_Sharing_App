package com.unimelb.swen90007.reactexampleapi.api.rider;

import com.unimelb.swen90007.reactexampleapi.api.BaseResource;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ActiveRideException;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.model.Rider;
import com.unimelb.swen90007.reactexampleapi.api.context_listener.RiderRideServiceContextListener;
import com.unimelb.swen90007.reactexampleapi.api.context_listener.UserServiceContextListener;
import com.unimelb.swen90007.reactexampleapi.api.exception.ForbiddenException;
import com.unimelb.swen90007.reactexampleapi.api.exception.InvalidParameterException;
import com.unimelb.swen90007.reactexampleapi.api.exception.UnauthorizedException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidPostcodeException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideStateException;
import com.unimelb.swen90007.reactexampleapi.service.UserService;
import com.unimelb.swen90007.reactexampleapi.service.exception.*;
import com.unimelb.swen90007.reactexampleapi.service.rider.RiderRideService;
import com.unimelb.swen90007.reactexampleapi.util.StringUtil;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Rider-side ride operations.
 *
 * Base path: /rider/rides/*
 */

@WebServlet(name = "riderRides", urlPatterns = {"/rider/rides/*"})
public class RiderRideResource extends BaseResource {
    private RiderRideService rideService;
    private UserService userService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config);
        this.rideService = (RiderRideService) getServletContext().getAttribute(RiderRideServiceContextListener.RIDER_RIDE_SERVICE);
        this.userService = (UserService) getServletContext().getAttribute(UserServiceContextListener.USER_SERVICE);
        if (rideService == null) throw new ServletException("RiderRideService not initialized");
        if (userService == null) throw new ServletException("UserService not initialized");
    }

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String p = path(req);

        if (p.matches("^/\\d+/cancel$")) {
            handleCancel(req, resp);
            return;
        }

        switch (path(req)) {
            case "/quote" -> handleQuote(req, resp);

            case "" , "/" -> handleCreate(req, resp);
            default -> notFound(resp);
        }
    }

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        switch (path(req)) {
            case "/current" -> handleCurrent(req, resp);
            case "/history" -> handleHistory(req, resp);
            default -> notFound(resp);
        }
    }

    /**
     * GET /rider/rides/history
     *
     * Description:
     *   Retrieves the ride history for the authenticated rider.
     *   Each ride record includes pickup and drop-off locations, scheduled time,
     *   price, current status, and optional fields (driver name, fare paid, payment timestamp)
     *   depending on ride completion status.
     *
     * Authentication:
     *   Requires a valid JWT access token in the Authorization header.
     *   The authenticated user must have role = RIDER.
     *
     * Query Params: none
     * Path Params: none
     * Body: none
     *
     * 200 Response JSON:
     * {
     *   "items": [
     *     {
     *       "id": 123,
     *       "status": "COMPLETED",
     *       "scheduledAt": "2025-10-13T08:30:00Z",
     *       "priceCents": 1500,
     *       "pickupPostcode": "3000",
     *       "dropPostcode": "3053",
     *       "driverUserId": 45,
     *       "driverName": "John Driver",
     *       "farePaidCents": 1500,
     *       "paymentTimestamp": "2025-10-13T09:00:00Z"
     *     },
     *     {
     *       "id": 124,
     *       "status": "REQUESTED",
     *       "scheduledAt": "2025-10-14T10:00:00Z",
     *       "priceCents": 1200,
     *       "pickupPostcode": "3010",
     *       "dropPostcode": "3052"
     *
     *     }
     *   ]
     * }
     *
     * 401: { "error": "Unauthorized", "detail": "Missing/invalid access token" }
     * 403: { "error": "Forbidden", "detail": "Requires RIDER role" }
     * 500: { "error": "Failed to get rider ride history" }
     */

    private void handleHistory(HttpServletRequest req, HttpServletResponse resp) throws IOException{
        try {
            Rider rider = getCurrentRiderOrFail(resp);
            List<Ride> history = rideService.getRideHistory(rider.getId());
            writeJson(resp, 200, Map.of("items", history));
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (UserNotFoundException | ForbiddenException e) {
            forbidden(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Failed to get rider ride history");
        }
    }

    /**
     * POST /rider/rides/quote
     *
     * Description:
     *   Returns a fare quote based on pickup/destination postcodes and the scheduled time.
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
     * 401: { "error": "Unauthorized" }
     * 403: { "error": "Forbidden", "detail": "Requires RIDER role" }
     * 500: { "error": "Quote failed" }
     */

    private void handleQuote(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            getCurrentRiderOrFail(resp);
            
            String pickup = StringUtil.safeTrim(req.getParameter("pickupPostcode"));
            String drop   = StringUtil.safeTrim(req.getParameter("dropPostcode"));

            if (StringUtil.isBlank(pickup)) {
                throw new InvalidParameterException("pickupPostcode is required");
            }
            if (StringUtil.isBlank(drop)) {
                throw new InvalidParameterException("dropPostcode is required");
            }
        
            var quote = rideService.quote(pickup, drop);
            writeJson(resp, 200, quote);
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (ForbiddenException | UserNotFoundException e) {
            forbidden(resp, e.getMessage());
        } catch (InvalidParameterException | InvalidPostcodeException e) { 
            badRequest(resp, e.getMessage()); 
        } catch (InternalServiceException e) {
            serverError(resp, "Quote failed: " + e.getMessage());
        }
    }

    /* POST /rider/rides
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
     * 403: { "error": "Forbidden", "detail": "Requires RIDER role" }
     * 500: { "error": "Create ride failed" }
     */

    private void handleCreate(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Rider rider = getCurrentRiderOrFail(resp);

            String pickup = StringUtil.safeTrim(req.getParameter("pickupPostcode"));
            String drop   = StringUtil.safeTrim(req.getParameter("dropPostcode"));
            String epcStr = StringUtil.safeTrim(req.getParameter("expectedPriceCents"));

            if (StringUtil.isBlank(pickup)) {
                throw new InvalidParameterException("pickupPostcode is required");
            }
            if (StringUtil.isBlank(drop)) {
                throw new InvalidParameterException("dropPostcode is required");
            }
            if (StringUtil.isBlank(epcStr)) {
                throw new InvalidParameterException("expectedPriceCents is required");
            }

            int expectedPriceCents;
            try { expectedPriceCents = Integer.valueOf(epcStr); }
            catch (NumberFormatException nfe) { 
                throw new InvalidParameterException("expectedPriceCents must be an integer"); 
            }
        
            Ride r = rideService.requestRideNow(rider.getId(), pickup, drop, expectedPriceCents);
            writeJson(resp, 201, r);
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (ForbiddenException | UserNotFoundException e) {
            forbidden(resp, e.getMessage());
        } catch (InvalidParameterException |InvalidRideException | InvalidPostcodeException | QuoteMismatchException | ActiveRideException | InsufficientFundsException e) {
            badRequest(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Create ride failed: " + e.getMessage());
        }
    }
    /**
     * POST /rider/rides/{id}/cancel
     *
     * Description:
     *   Rider cancels a ride request that is still in REQUESTED state.
     *   On success, transitions the ride to CANCELLED.
     *
     * Authentication:
     *   Requires a valid JWT access token in the Authorization header.
     *   The authenticated user must have role = RIDER.
     *
     * Path Params:
     *   - {id}: integer ride id
     *
     * Body: none
     *
     * 200 Response JSON:
     *   Ride  // updated ride now in CANCELLED status
     *
     * 401: { "error": "Unauthorized", "detail": "Missing/invalid access token" }
     * 403: { "error": "Forbidden", "detail": "Ride does not belong to this rider" }
     * 400: { "error": "Bad Request", "detail": "Ride not found" }
     * 409: { "error": "Conflict", "detail": "Invalid ride state or version mismatch" }
     * 500: { "error": "Internal Server Error", "detail": "Cancel ride failed" }
     */
    private void handleCancel(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Rider rider = getCurrentRiderOrFail(resp);
            int rideId = Integer.parseInt(req.getPathInfo().split("/")[1]);

            Ride updated = rideService.cancelRide(rider.getId(), rideId);

            writeJson(resp, 200, updated);
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (ForbiddenException | UserNotFoundException e) {
            forbidden(resp, e.getMessage());
        } catch (RideNotFoundException e) {
            badRequest(resp, e.getMessage());
        } catch (InvalidRideStateException e) {
            conflict(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Cancel ride failed");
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
     * 403: { "error": "Forbidden", "detail": "Requires RIDER role" }
     * 404: { "error": "Not found" } // no current ride
     */

    private void handleCurrent(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Rider rider = getCurrentRiderOrFail(resp);

            var ride = rideService.getCurrent(rider.getId());
            if (ride.isPresent()) {
                writeJson(resp, 200, ride.get());
            } else {
                notFound(resp);
            }
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (ForbiddenException | UserNotFoundException e) {
            forbidden(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Get current ride failed");
        }
    }

    private Rider getCurrentRiderOrFail(HttpServletResponse resp) throws ForbiddenException, UnauthorizedException, InternalServiceException, UserNotFoundException {
        String email = currentEmail();
        if (StringUtil.isBlank(email)) {
            throw new UnauthorizedException("Missing or invalid access token");
        }

        return userService.findRiderByEmail(email);
    }
}
