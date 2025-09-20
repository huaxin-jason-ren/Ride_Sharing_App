package com.unimelb.swen90007.reactexampleapi.api.context_listener;

import com.unimelb.swen90007.reactexampleapi.dao.ConnectionProvider;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresRideDao;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresScheduleDao;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresUserDao;
import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.dao.ScheduleDao;
import com.unimelb.swen90007.reactexampleapi.dao.UserDao;
import com.unimelb.swen90007.reactexampleapi.service.UserService;
import com.unimelb.swen90007.reactexampleapi.service.ScheduleService;
import com.unimelb.swen90007.reactexampleapi.service.driver.DriverRideService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class DriverRideServiceContextListener implements ServletContextListener {
    public static final String DRIVER_RIDE_SERVICE = "driverRideService";
    
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ConnectionProvider cp = DatabaseConnectionProviderContextListener.initConnectionProvider(sce);

        RideDao rideDao = new PostgresRideDao(cp);
        ScheduleDao scheduleDao = new PostgresScheduleDao(cp);
        UserDao userDao = new PostgresUserDao(cp);
        ScheduleService scheduleService = new ScheduleService(scheduleDao);
        UserService userService = new UserService(userDao);
        
        sce.getServletContext().setAttribute(DRIVER_RIDE_SERVICE, new DriverRideService(rideDao, scheduleService, userService));
    }
}
