package com.unimelb.swen90007.reactexampleapi.api.driver;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unimelb.swen90007.reactexampleapi.api.BaseResource;
import com.unimelb.swen90007.reactexampleapi.api.RideContextListener;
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

@WebServlet(name = "driverRides", urlPatterns = {"/driver/rides/*"})
public class DriverRideResource extends BaseResource {
    private DriverRideService driver;
    private ObjectMapper mapper;

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config); // ensures BaseResource.mapper is ready
        this.driver = (DriverRideService) getServletContext().getAttribute("driverRideService");
        if (driver == null) throw new IllegalStateException("DriverRideService not initialized");
    }

    // GET  /driver/rides/available
    // GET  /driver/rides/current
    // POST /driver/rides/{id}/accept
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
        var driverId = debugId(req, "X-Debug-DriverId");
        if (driverId == null) {
            unauthorized(resp, "X-Debug-DriverId required");
            return;
        }
        List<Ride> items = driver.listAvailable();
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