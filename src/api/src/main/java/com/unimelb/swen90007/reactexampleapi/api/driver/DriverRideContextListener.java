package com.unimelb.swen90007.reactexampleapi.api.driver;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.unimelb.swen90007.reactexampleapi.dao.ConnectionProvider;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresRideDao;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresScheduleDao;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresWalletDao;
import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.dao.ScheduleDao;
import com.unimelb.swen90007.reactexampleapi.dao.WalletDao;
import com.unimelb.swen90007.reactexampleapi.service.ScheduleService;
import com.unimelb.swen90007.reactexampleapi.service.WalletService;
import com.unimelb.swen90007.reactexampleapi.service.driver.DriverRideService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class DriverRideContextListener implements ServletContextListener {
    public static final String DRIVER_RIDE_SERVICE = "driverRideService";
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        Object cpObj = sce.getServletContext().getAttribute("connectionProvider");
        ConnectionProvider cp;
        if (cpObj instanceof ConnectionProvider) {
            cp = (ConnectionProvider) cpObj;
        } else {
            String url  = System.getProperty("jdbc.uri",      System.getenv().getOrDefault("JDBC_URI", ""));
            String user = System.getProperty("jdbc.username", System.getenv().getOrDefault("JDBC_USERNAME", ""));
            String pass = System.getProperty("jdbc.password", System.getenv().getOrDefault("JDBC_PASSWORD", ""));
            cp = new ConnectionProvider(url, user, pass);
            cp.init();
            sce.getServletContext().setAttribute("connectionProvider", cp);
        }
        RideDao rideDao = new PostgresRideDao(cp);
        ScheduleDao scheduleDao = new PostgresScheduleDao(cp);
        WalletDao walletDao = new PostgresWalletDao(cp);
        ScheduleService scheduleService = new ScheduleService(scheduleDao);
        WalletService walletService = new WalletService(walletDao);
        sce.getServletContext().setAttribute(DRIVER_RIDE_SERVICE, new DriverRideService(rideDao, scheduleService, walletService));

        // Provide shared ObjectMapper if absent
        if (sce.getServletContext().getAttribute("mapper") == null) {
            ObjectMapper mapper = new ObjectMapper()
                    .registerModule(new JavaTimeModule())
                    .configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false)
                    .setSerializationInclusion(JsonInclude.Include.NON_EMPTY);
            sce.getServletContext().setAttribute("mapper", mapper);
        }
    }
}
