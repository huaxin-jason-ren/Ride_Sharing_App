package com.unimelb.swen90007.reactexampleapi.api.context_listener;

import com.unimelb.swen90007.reactexampleapi.service.driver.DriverRideService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class DriverRideServiceContextListener implements ServletContextListener {
    public static final String DRIVER_RIDE_SERVICE = "driverRideService";
    
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        sce.getServletContext().setAttribute(DRIVER_RIDE_SERVICE, new DriverRideService());
    }
}
