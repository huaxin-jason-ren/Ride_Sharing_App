package com.unimelb.swen90007.reactexampleapi.api.context_listener;

import com.unimelb.swen90007.reactexampleapi.dao.ConnectionProvider;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class DatabaseConnectionProviderContextListener implements ServletContextListener {
    public static final String CONNECTION_PROVIDER = "connectionProvider";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        initConnectionProvider(sce);
    }

    public static ConnectionProvider initConnectionProvider(ServletContextEvent sce) {
        if (sce.getServletContext().getAttribute(CONNECTION_PROVIDER) instanceof ConnectionProvider cp) {
            return cp;
        }
        
        ConnectionProvider cp = ConnectionProvider.loadFromEnv();
        sce.getServletContext().setAttribute(CONNECTION_PROVIDER, cp);
        return cp;
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        Object cpObj = sce.getServletContext().getAttribute(CONNECTION_PROVIDER);
        if (cpObj instanceof ConnectionProvider) {
            ((ConnectionProvider) cpObj).shutdown();
        }
    }
}
