package com.unimelb.swen90007.reactexampleapi.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import com.unimelb.swen90007.reactexampleapi.dao.ConnectionProvider;
import com.unimelb.swen90007.reactexampleapi.dao.InMemoryScheduleDao;
import com.unimelb.swen90007.reactexampleapi.dao.PostgresScheduleDao;
import com.unimelb.swen90007.reactexampleapi.dao.ScheduleDao;
import com.unimelb.swen90007.reactexampleapi.service.ScheduleService;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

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
public class ScheduleContextListener implements ServletContextListener {

    // Keys under which objects are stored in the ServletContext.
    public static final String SCHEDULE_SERVICE = "scheduleService";
    public static final String MAPPER = "mapper";

    /**
     * Called once when the application starts.
     * Sets up and registers the ScheduleService and ObjectMapper in the ServletContext.
     */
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

        ScheduleDao dao = new PostgresScheduleDao(cp);
        //ScheduleDao dao = new PostgresScheduleDao();
        var service = new ScheduleService(dao);
        sce.getServletContext().setAttribute(SCHEDULE_SERVICE, service);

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
