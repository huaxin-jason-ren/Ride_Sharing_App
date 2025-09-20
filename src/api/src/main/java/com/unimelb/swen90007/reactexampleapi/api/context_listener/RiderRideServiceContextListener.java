package com.unimelb.swen90007.reactexampleapi.api.context_listener;

import com.unimelb.swen90007.reactexampleapi.dao.ConnectionProvider;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresRideDao;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresUserDao;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresWalletDao;
import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.dao.UserDao;
import com.unimelb.swen90007.reactexampleapi.dao.WalletDao;
import com.unimelb.swen90007.reactexampleapi.service.UserService;
import com.unimelb.swen90007.reactexampleapi.service.WalletService;
import com.unimelb.swen90007.reactexampleapi.service.rider.RiderRideService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class RiderRideServiceContextListener implements ServletContextListener {
    public static final String RIDER_RIDE_SERVICE = "riderRideService";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ConnectionProvider cp = DatabaseConnectionProviderContextListener.initConnectionProvider(sce);
        
        RideDao rideDao = new PostgresRideDao(cp);
        WalletDao walletDao = new PostgresWalletDao(cp);
        WalletService walletService = new WalletService(walletDao);
        UserDao userDao = new PostgresUserDao(cp);
        UserService userService = new UserService(userDao);

        sce.getServletContext().setAttribute(RIDER_RIDE_SERVICE, new RiderRideService(rideDao, userService, walletService));
    }
}