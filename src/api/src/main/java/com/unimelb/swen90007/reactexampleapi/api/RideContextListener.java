package com.unimelb.swen90007.reactexampleapi.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import com.unimelb.swen90007.reactexampleapi.dao.ConnectionProvider;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresRideDao;
import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.service.RideService;
// use your actual package names here:
import com.unimelb.swen90007.reactexampleapi.service.rider.RiderRideService;
import com.unimelb.swen90007.reactexampleapi.service.driver.DriverRideService;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class RideContextListener implements ServletContextListener {

    public static final String RIDE_SERVICE = "rideService";
    public static final String RIDER_RIDE_SERVICE = "riderRideService";
    public static final String DRIVER_RIDE_SERVICE = "driverRideService";

    // Reuse same key as other modules so we don't create multiple ObjectMappers
    public static final String MAPPER = "mapper";
    public static final String CONNECTION_PROVIDER = "connectionProvider";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        // 1) DB connection
        String url  = System.getProperty("jdbc.uri",      System.getenv().getOrDefault("JDBC_URI", ""));
        String user = System.getProperty("jdbc.username", System.getenv().getOrDefault("JDBC_USERNAME", ""));
        String pass = System.getProperty("jdbc.password", System.getenv().getOrDefault("JDBC_PASSWORD", ""));

        ConnectionProvider cp = new ConnectionProvider(url, user, pass);
        cp.init();
        sce.getServletContext().setAttribute(CONNECTION_PROVIDER, cp);

        // 2) DAO + shared domain service
        RideDao rideDao = new PostgresRideDao(cp);
        RideService rideService = new RideService(rideDao);
        sce.getServletContext().setAttribute(RIDE_SERVICE, rideService);

        // 3) Actor-specific facades
        sce.getServletContext().setAttribute(RIDER_RIDE_SERVICE,  new RiderRideService(rideService));
        sce.getServletContext().setAttribute(DRIVER_RIDE_SERVICE, new DriverRideService(rideService));

        // 4) JSON mapper (reuse if already provided by another listener)
        if (sce.getServletContext().getAttribute(MAPPER) == null) {
            ObjectMapper mapper = new ObjectMapper()
                    .registerModule(new JavaTimeModule())
                    .configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false)
                    .setSerializationInclusion(JsonInclude.Include.NON_EMPTY);
            sce.getServletContext().setAttribute(MAPPER, mapper);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        var cp = (ConnectionProvider) sce.getServletContext().getAttribute(CONNECTION_PROVIDER);
        if (cp != null) cp.shutdown();
    }
}
