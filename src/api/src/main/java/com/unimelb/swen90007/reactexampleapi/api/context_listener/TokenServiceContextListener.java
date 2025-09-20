package com.unimelb.swen90007.reactexampleapi.api.context_listener;

import com.unimelb.swen90007.reactexampleapi.dao.*;
import com.unimelb.swen90007.reactexampleapi.service.TokenService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class TokenServiceContextListener implements ServletContextListener {
    // Keys for ServletContext attributes
    public static final String TOKEN_SERVICE = "tokenService";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ConnectionProvider cp = DatabaseConnectionProviderContextListener.initConnectionProvider(sce);

        RefreshTokenDao dao = new PostgresRefreshTokenDao(cp);
        String issuer = System.getProperty("jwt.issuer", "react-example");
        long ttl = Long.parseLong(System.getProperty("jwt.timeToLive.seconds", "60"));
        String secret = System.getProperty("jwt.secret", "very-secret-key...");

        TokenService tokenService = new TokenService(dao, issuer, ttl, secret);
        sce.getServletContext().setAttribute(TOKEN_SERVICE, tokenService);
    }
}

