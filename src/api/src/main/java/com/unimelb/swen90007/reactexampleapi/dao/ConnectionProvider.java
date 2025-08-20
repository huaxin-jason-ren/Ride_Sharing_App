package com.unimelb.swen90007.reactexampleapi.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Duration;
import java.util.concurrent.BlockingDeque;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.TimeUnit;

/**
 * Simple Connection Provider with a basic connection pool implementation.
 *
 *
 * - This code was copied from the **setup guide/tutorial**
 *
 * - Pre-creates up to MAX_CONNECTIONS JDBC connections at startup.
 * - Provides a simple borrow/release mechanism using a BlockingDeque.
 */
public class ConnectionProvider {

    private static final int MAX_CONNECTIONS = 10;
    private static final Duration ACQUIRE_CONNECTION_TIMEOUT = Duration.ofMillis(100);
    private final String url;
    private final String username;
    private final String password;
    private final BlockingDeque<Connection> connectionPool;


    public ConnectionProvider(String url, String username, String password) {
        this.url = url;
        this.username = username;
        this.password = password;
        this.connectionPool = new LinkedBlockingDeque<>();
    }
    /** Initialize the pool with PostgreSQL connections. */
    public void init() {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
        while (connectionPool.size() < MAX_CONNECTIONS) {
            connectionPool.offer(connect());
        }
    }

    /** Borrow a connection from the pool (waits briefly if none are available). */
    Connection nextConnection() {
        try {
            return connectionPool.poll(ACQUIRE_CONNECTION_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    /** Return a connection to the pool. */
    void releaseConnection(Connection connection) {
        try {
            connectionPool.offer(connection, ACQUIRE_CONNECTION_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    /** Actually open a new JDBC connection. */
    private Connection connect() {
        try {
            return DriverManager.getConnection(url, username, password);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}