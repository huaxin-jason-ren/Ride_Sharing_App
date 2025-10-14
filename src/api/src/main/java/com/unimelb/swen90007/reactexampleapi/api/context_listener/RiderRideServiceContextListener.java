package com.unimelb.swen90007.reactexampleapi.api.context_listener;

import com.unimelb.swen90007.reactexampleapi.service.rider.RiderRideService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class RiderRideServiceContextListener implements ServletContextListener {
    public static final String RIDER_RIDE_SERVICE = "riderRideService";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        sce.getServletContext().setAttribute(RIDER_RIDE_SERVICE, new RiderRideService());
    }
}