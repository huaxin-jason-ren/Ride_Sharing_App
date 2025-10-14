package com.unimelb.swen90007.reactexampleapi.api.driver;

import com.unimelb.swen90007.reactexampleapi.api.BaseResource;
import com.unimelb.swen90007.reactexampleapi.api.context_listener.DriverRideServiceContextListener;
import com.unimelb.swen90007.reactexampleapi.api.context_listener.UserServiceContextListener;
import com.unimelb.swen90007.reactexampleapi.api.exception.ForbiddenException;
import com.unimelb.swen90007.reactexampleapi.api.exception.UnauthorizedException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ActiveRideException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;
import com.unimelb.swen90007.reactexampleapi.model.Driver;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideStateException;
import com.unimelb.swen90007.reactexampleapi.service.exception.DriverNotAvailableException;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;
import com.unimelb.swen90007.reactexampleapi.service.exception.RideNotFoundException;
import com.unimelb.swen90007.reactexampleapi.service.exception.UserNotFoundException;
import com.unimelb.swen90007.reactexampleapi.service.UserService;
import com.unimelb.swen90007.reactexampleapi.service.driver.DriverRideService;
import com.unimelb.swen90007.reactexampleapi.util.StringUtil;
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
 */

@WebServlet(name = "driverRides", urlPatterns = {"/driver/rides/*"})
public class DriverRideResource extends BaseResource {
    private DriverRideService driverService;
    private UserService userService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config); // ensures BaseResource.mapper is ready
        this.driverService = (DriverRideService) getServletContext().getAttribute(DriverRideServiceContextListener.DRIVER_RIDE_SERVICE);
        this.userService = (UserService) getServletContext().getAttribute(UserServiceContextListener.USER_SERVICE);
        if (driverService == null) throw new ServletException("DriverRideService not initialized");
        if (userService == null) throw new ServletException("UserService not initialized");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        switch (path(req)) {
            case "/available" -> handleListAvailable(req, resp);
            case "/current" -> handleCurrent(req, resp);
            case "/history" -> handleHistory(req, resp);
            default -> notFound(resp);
        }
    }



    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String p = path(req);
        if (p.matches("^/\\d+/accept$")) {
            handleAccept(req, resp);
            return;
        }
        if (p.matches("^/\\d+/complete$")) {
            handleComplete(req, resp);
            return;
        }
        if (p.matches("^/\\d+/begin$")) {
            handleBegin(req, resp);
            return;
        }
        notFound(resp);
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
     */
    private void handleListAvailable(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Driver driver = getCurrentDriverOrFail(resp);

            List<Ride> items = driverService.listAvailable(driver.getId());
            writeJson(resp, 200, Map.of("items", items));
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (ForbiddenException | UserNotFoundException e) {
            forbidden(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "List available failed");
        }
    }

       /* 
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
    private void handleCurrent(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Driver driver = getCurrentDriverOrFail(resp);

            var cur = driverService.getCurrent(driver.getId());
            if (cur.isPresent()) {
                writeJson(resp, 200, cur.get());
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

    /**
     * GET /driver/rides/history
     *
     * Description:
     *   Retrieves the ride history for the authenticated driver.
     *   Each ride record includes pickup and drop-off locations, scheduled time,
     *   price, current status, and optional fields (rider name, fare received, payment timestamp)
     *   depending on ride completion status.
     *
     * Authentication:
     *   Requires a valid JWT access token in the Authorization header.
     *   The authenticated user must have role = DRIVER.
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
     *       "riderUserId": 12,
     *       "riderName": "Alice Rider",
     *       "fareReceivedCents": 1500,
     *       "paymentTimestamp": "2025-10-13T09:00:00Z"
     *     },
     *     {
     *       "id": 124,
     *       "status": "ENROUTE",
     *       "scheduledAt": "2025-10-14T10:00:00Z",
     *       "priceCents": 1200,
     *       "pickupPostcode": "3010",
     *       "dropPostcode": "3052",
     *       "riderUserId": 14,
     *       "riderName": "Bob Rider"
     *
     *     }
     *   ]
     * }
     *
     * 401: { "error": "Unauthorized", "detail": "Missing/invalid access token" }
     * 403: { "error": "Forbidden", "detail": "Requires DRIVER role" }
     * 500: { "error": "Get ride history failed" }
     */
    private void handleHistory(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Driver driver = getCurrentDriverOrFail(resp);
            List<Map<String, Object>> history = driverService.getRideHistory(driver.getId());
            writeJson(resp, 200, Map.of("items", history));
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (UserNotFoundException | ForbiddenException e) {
            forbidden(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Get ride history failed");
        }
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
     * 409: { "error": "Ride not in REQUESTED or already assigned, Ride not within driver's availability, Active ride already exists for driver" }
     * 500: { "error": "Accept ride failed: <message>" }
     */
    private void handleAccept(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Driver driver = getCurrentDriverOrFail(resp);
            int rideId = Integer.parseInt(req.getPathInfo().split("/")[1]);

            var updated = driverService.accept(rideId, driver.getId());
            writeJson(resp, 200, updated);
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (ForbiddenException | UserNotFoundException e) {
            forbidden(resp, e.getMessage());
        } catch (RideNotFoundException e) {
            badRequest(resp, e.getMessage());
        } catch (InvalidRideStateException | DriverNotAvailableException | ActiveRideException e) {
            conflict(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Accept ride failed");
        }
    }

    /**
     * POST /driver/rides/{id}/begin
     *
     * Description:
     *   Driver begins a ride that has been ACCEPTED but not yet started.
     *   On success, transitions the ride to ENROUTE status.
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
     *   Ride  // updated ride now in ENROUTE status
     *
     * 401: { "error": "Unauthorized", "detail": "Missing/invalid access token" }
     * 403: { "error": "Forbidden", "detail": "Ride does not belong to this driver" }
     * 400: { "error": "Bad Request", "detail": "Ride not found" }
     * 409: { "error": "Conflict", "detail": "Invalid ride state or version mismatch" }
     * 500: { "error": "Internal Server Error", "detail": "Begin ride failed" }
     */


    private void handleBegin(HttpServletRequest req, HttpServletResponse resp) throws IOException{
        try {
            Driver driver = getCurrentDriverOrFail(resp);
            int rideId = Integer.parseInt(req.getPathInfo().split("/")[1]);

            Ride updated = driverService.beginRide(driver.getId(), rideId);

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
            serverError(resp, "Begin ride failed");
        }
    }

    /**
     * POST /driver/rides/{id}/complete
     *
     * Description:
     *   Driver completes a ride that is currently ENROUTE.
     *   On success, transitions the ride to COMPLETED status and processes payment
     *   (deducts from rider's wallet, credits driver's wallet, creates payment record).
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
     *   Ride  // updated ride now in COMPLETED status
     *
     * 401: { "error": "Unauthorized", "detail": "Missing/invalid access token" }
     * 403: { "error": "Forbidden", "detail": "Requires DRIVER role" }
     * 400: { "error": "Bad Request", "detail": "Ride not found" }
     * 409: { "error": "Conflict", "detail": "Invalid ride state or driver mismatch" }
     * 500: { "error": "Complete ride failed" }
     */
    private void handleComplete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Driver driver = getCurrentDriverOrFail(resp);
            int rideId = Integer.parseInt(req.getPathInfo().split("/")[1]);

            var completed = driverService.completeRide(rideId, driver.getId());
            writeJson(resp, 200, completed);
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (ForbiddenException | UserNotFoundException e) {
            forbidden(resp, e.getMessage());
        } catch (RideNotFoundException e) {
            badRequest(resp, e.getMessage());
        } catch (InvalidRideStateException e) {
            conflict(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Complete ride failed");
        }
    }

    private Driver getCurrentDriverOrFail(HttpServletResponse resp) throws ForbiddenException, UnauthorizedException, InternalServiceException, UserNotFoundException {
        String email = currentEmail();
        if (StringUtil.isBlank(email)) {
            throw new UnauthorizedException("Missing or invalid access token");
        }

        return userService.findDriverByEmail(email);
    }


}