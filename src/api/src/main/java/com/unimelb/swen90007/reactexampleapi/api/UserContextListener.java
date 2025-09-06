package com.unimelb.swen90007.reactexampleapi.api;

import com.fasterxml.jackson.annotation.JsonInclude;

import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import com.unimelb.swen90007.reactexampleapi.dao.*;

import com.unimelb.swen90007.reactexampleapi.dao.ConnectionProvider;
import com.unimelb.swen90007.reactexampleapi.service.UserService;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;


/**
 * Application bootstrap for User module.
 * Initializes ConnectionProvider -> PostgresUserDao -> UserService
 * and exposes them via ServletContext attributes.
 */
@WebListener
public class UserContextListener implements ServletContextListener {

    // Keys for ServletContext attributes
    public static final String USER_SERVICE = "userService";
    public static final String MAPPER = "mapper";
    public static final String CONNECTION_PROVIDER = "connectionProvider";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        // 1) Create the DAO and Service layer.

        String url  = System.getProperty("jdbc.uri",
                System.getenv().getOrDefault("JDBC_URI", ""));
        String user = System.getProperty("jdbc.username",
                System.getenv().getOrDefault("JDBC_USERNAME", ""));
        String pass = System.getProperty("jdbc.password",
                System.getenv().getOrDefault("JDBC_PASSWORD", ""));

        ConnectionProvider cp = new ConnectionProvider(url, user, pass);
        cp.init();
        sce.getServletContext().setAttribute(CONNECTION_PROVIDER, cp);

        UserDao dao = new PostgresUserDao(cp);

        var service = new UserService(dao);
        sce.getServletContext().setAttribute(USER_SERVICE, service);

        // 2) Configure the ObjectMapper for JSON (used by ScheduleResource).
        var mapper = Jackson2ObjectMapperBuilder.json()
                .modules(new JavaTimeModule())
                .failOnUnknownProperties(false)
                .serializationInclusion(JsonInclude.Include.NON_EMPTY)
                .build();
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        sce.getServletContext().setAttribute(MAPPER, mapper);
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        Object cpObj = sce.getServletContext().getAttribute(CONNECTION_PROVIDER);
        if (cpObj instanceof ConnectionProvider) {
            try {
                ((ConnectionProvider) cpObj).shutdown();
            } catch (Exception e) {
                System.err.println("Error closing ConnectionProvider: " + e.getMessage());


            }
        }
    }


}
