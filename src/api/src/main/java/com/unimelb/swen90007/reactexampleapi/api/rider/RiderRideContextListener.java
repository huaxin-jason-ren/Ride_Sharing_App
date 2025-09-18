package com.unimelb.swen90007.reactexampleapi.api.rider;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.unimelb.swen90007.reactexampleapi.dao.ConnectionProvider;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresRideDao;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresWalletDao;
import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.dao.WalletDao;
import com.unimelb.swen90007.reactexampleapi.service.WalletService;
import com.unimelb.swen90007.reactexampleapi.service.rider.RiderRideService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class RiderRideContextListener implements ServletContextListener {
    public static final String RIDER_RIDE_SERVICE = "riderRideService";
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
        WalletDao walletDao = new PostgresWalletDao(cp);
        WalletService walletService = new WalletService(walletDao);
        sce.getServletContext().setAttribute(RIDER_RIDE_SERVICE, new RiderRideService(rideDao, walletService));

        // Provide shared ObjectMapper if absent
        if (sce.getServletContext().getAttribute("mapper") == null) {
            ObjectMapper mapper = new ObjectMapper()
                    .registerModule(new JavaTimeModule())
                    .configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false)
                    .setSerializationInclusion(JsonInclude.Include.NON_EMPTY);
            sce.getServletContext().setAttribute("mapper", mapper);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        Object cpObj = sce.getServletContext().getAttribute("connectionProvider");
        if (cpObj instanceof ConnectionProvider) {
            ((ConnectionProvider) cpObj).shutdown();
        }
    }
}