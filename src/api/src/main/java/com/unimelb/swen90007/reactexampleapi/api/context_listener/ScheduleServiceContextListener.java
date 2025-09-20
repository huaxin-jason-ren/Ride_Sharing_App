package com.unimelb.swen90007.reactexampleapi.api.context_listener;

import com.unimelb.swen90007.reactexampleapi.dao.ConnectionProvider;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresScheduleDao;
import com.unimelb.swen90007.reactexampleapi.dao.ScheduleDao;
import com.unimelb.swen90007.reactexampleapi.service.ScheduleService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * Application-level bootstrap listener for setting up shared resources.
 *
 * This class is automatically picked up by the servlet container because
 * it is annotated with @WebListener. When the web application starts,
 * the container will call  contextInitialized(ServletContextEvent).
 *
 *
 * For simplicity we currently use InMemoryScheduleDao
 * In production this would typically be replaced with a database-backed DAO
 * (e.g. PostgresScheduleDao) with proper JDBC initialization.</p>
 */
@WebListener
public class ScheduleServiceContextListener implements ServletContextListener {
    // Keys under which objects are stored in the ServletContext.
    public static final String SCHEDULE_SERVICE = "scheduleService";

    /**
     * Called once when the application starts.
     * Sets up and registers the ScheduleService and ObjectMapper in the ServletContext.
     */
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ConnectionProvider cp = DatabaseConnectionProviderContextListener.initConnectionProvider(sce);

        ScheduleDao dao = new PostgresScheduleDao(cp);
        var service = new ScheduleService(dao);

        sce.getServletContext().setAttribute(SCHEDULE_SERVICE, service);
    }
}
