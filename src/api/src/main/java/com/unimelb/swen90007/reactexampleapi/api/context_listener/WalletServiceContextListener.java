package com.unimelb.swen90007.reactexampleapi.api.context_listener;

import com.unimelb.swen90007.reactexampleapi.service.WalletService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * Context listener to initialize WalletService.
 * Makes WalletService available to servlets via ServletContext.
 */
@WebListener
public class WalletServiceContextListener implements ServletContextListener {
    public static final String WALLET_SERVICE = "walletService";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        WalletService walletService = new WalletService();
        sce.getServletContext().setAttribute(WALLET_SERVICE, walletService);
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        // Cleanup if needed
    }
}
