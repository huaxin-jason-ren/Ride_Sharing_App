package com.unimelb.swen90007.reactexampleapi.api.auth;


import com.fasterxml.jackson.annotation.JsonInclude;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import com.unimelb.swen90007.reactexampleapi.dao.*;

import com.unimelb.swen90007.reactexampleapi.service.TokenService;


import com.unimelb.swen90007.reactexampleapi.service.UserService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;




@WebListener
public class AuthContextListener implements ServletContextListener {


    // Keys for ServletContext attributes
    public static final String TOKEN_SERVICE = "tokenService";
    public static final String USER_SERVICE = "userService";
    public static final String MAPPER = "mapper";
    public static final String CONNECTION_PROVIDER = "connectionProvider";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        var ctx = sce.getServletContext();


        ConnectionProvider cp = (ConnectionProvider) ctx.getAttribute(CONNECTION_PROVIDER);
        if (cp == null) {
            String url  = System.getProperty("jdbc.uri",      System.getenv().getOrDefault("JDBC_URI", ""));
            String user = System.getProperty("jdbc.username", System.getenv().getOrDefault("JDBC_USERNAME", ""));
            String pass = System.getProperty("jdbc.password", System.getenv().getOrDefault("JDBC_PASSWORD", ""));
            cp = new ConnectionProvider(url, user, pass);
            cp.init();
            ctx.setAttribute(CONNECTION_PROVIDER, cp);
        }

        RefreshTokenDao dao = new PostgresRefreshTokenDao(cp);
        String issuer = System.getProperty("jwt.issuer", "react-example");
        long ttl = Long.parseLong(System.getProperty("jwt.timeToLive.seconds", "60"));
        String secret = System.getProperty("jwt.secret", "very-secret-key...");

        TokenService tokenService = new TokenService(dao, issuer, ttl, secret);
        ctx.setAttribute(TOKEN_SERVICE, tokenService);

        if (ctx.getAttribute(MAPPER) == null) {
            ObjectMapper mapper = new ObjectMapper()
                    .registerModule(new JavaTimeModule())
                    .configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false)
                    .setSerializationInclusion(JsonInclude.Include.NON_EMPTY);
            ctx.setAttribute(MAPPER, mapper);
        }
        if (ctx.getAttribute(USER_SERVICE) == null) {
            String schema = System.getProperty("db.schema", "app");
            UserDao userDao = new PostgresUserDao(cp, schema);
            UserService userService = new UserService(userDao);
            ctx.setAttribute(USER_SERVICE, userService);
        }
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

