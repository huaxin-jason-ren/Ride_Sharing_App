package com.unimelb.swen90007.reactexampleapi.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.unimelb.swen90007.reactexampleapi.dao.ConnectionProvider;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresRideDao;
import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.service.RideService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

@WebListener
public class RideContextListener implements ServletContextListener {
    public static final String RIDE_SERVICE = "rideService";
    // Reuse the same "mapper" context key as other modules to avoid multiple mappers
    public static final String MAPPER = "mapper";
    public static final String CONNECTION_PROVIDER = "connectionProvider";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        String url  = System.getProperty("jdbc.uri",  System.getenv().getOrDefault("JDBC_URI", ""));
        String user = System.getProperty("jdbc.username", System.getenv().getOrDefault("JDBC_USERNAME", ""));
        String pass = System.getProperty("jdbc.password", System.getenv().getOrDefault("JDBC_PASSWORD", ""));

        ConnectionProvider cp = new ConnectionProvider(url, user, pass);
        cp.init();
        sce.getServletContext().setAttribute(CONNECTION_PROVIDER, cp);

        RideDao rideDao = new PostgresRideDao(cp);
        RideService rideService = new RideService(rideDao);
        sce.getServletContext().setAttribute(RIDE_SERVICE, rideService);

        // If another listener already provided a mapper, reuse it
        Object existing = sce.getServletContext().getAttribute(MAPPER);
        if (existing == null) {
            ObjectMapper mapper = Jackson2ObjectMapperBuilder.json()
                    .modules(new JavaTimeModule())
                    .failOnUnknownProperties(false)
                    .serializationInclusion(JsonInclude.Include.NON_EMPTY)
                    .build();
            sce.getServletContext().setAttribute(MAPPER, mapper);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        var cp = (ConnectionProvider) sce.getServletContext().getAttribute(CONNECTION_PROVIDER);
        if (cp != null) cp.shutdown();
    }
}
