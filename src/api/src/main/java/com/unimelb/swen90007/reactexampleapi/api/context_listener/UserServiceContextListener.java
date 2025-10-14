package com.unimelb.swen90007.reactexampleapi.api.context_listener;

import com.unimelb.swen90007.reactexampleapi.service.UserService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * Application bootstrap for User module.
 * Initializes ConnectionProvider -> PostgresUserDao -> UserService
 * and exposes them via ServletContext attributes.
 */
@WebListener
public class UserServiceContextListener implements ServletContextListener {
    // Keys for ServletContext attributes
    public static final String USER_SERVICE = "userService";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        sce.getServletContext().setAttribute(USER_SERVICE, new UserService());
    }
}
