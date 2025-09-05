package com.unimelb.swen90007.reactexampleapi.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import com.unimelb.swen90007.reactexampleapi.dao.*;
import com.unimelb.swen90007.reactexampleapi.service.ScheduleService;
import com.unimelb.swen90007.reactexampleapi.service.UserService;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import static com.unimelb.swen90007.reactexampleapi.api.ScheduleContextListener.MAPPER;
import static com.unimelb.swen90007.reactexampleapi.api.ScheduleContextListener.SCHEDULE_SERVICE;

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


}
