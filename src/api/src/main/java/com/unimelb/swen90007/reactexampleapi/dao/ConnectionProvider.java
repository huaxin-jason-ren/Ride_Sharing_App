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
    private static ConnectionProvider instance;

    private static final int MAX_CONNECTIONS = 10;
    private static final Duration ACQUIRE_CONNECTION_TIMEOUT = Duration.ofMillis(1000);
    private static final int VALIDATE_TIMEOUT_SECONDS = 2; // using in Connection#isValid()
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

    public static ConnectionProvider getInstance() {
        if (instance == null) {
            instance = loadFromEnv();
        }
        return instance;
    }

    public static ConnectionProvider loadFromEnv() {
        String url  = System.getProperty("jdbc.uri",      System.getenv().getOrDefault("JDBC_URI", ""));
        String user = System.getProperty("jdbc.username", System.getenv().getOrDefault("JDBC_USERNAME", ""));
        String pass = System.getProperty("jdbc.password", System.getenv().getOrDefault("JDBC_PASSWORD", ""));
        ConnectionProvider cp = new ConnectionProvider(url, user, pass);
        cp.init();
        return cp;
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
    public Connection nextConnection() {
        // TODO: REMOVE THIS
        // Debug printing to trace who is not returning the connection
        
        // Append previous stack frames (caller and caller of caller) for tracing
        StackTraceElement[] st = Thread.currentThread().getStackTrace();
        // Index 0: Thread.getStackTrace, 1: this method, 2: caller, 3: caller of caller
        StackTraceElement caller = st.length > 2 ? st[2] : st[st.length - 1];
        StackTraceElement callerOfCaller = st.length > 3 ? st[3] : null;
        
        StringBuilder sb = new StringBuilder("Borrowing connection <- ");
        sb.append(caller.getClassName()).append(".").append(caller.getMethodName())
          .append("(").append(caller.getFileName()).append(":").append(caller.getLineNumber()).append(")");
        
        if (callerOfCaller != null) {
            sb.append(" <- ").append(callerOfCaller.getClassName()).append(".").append(callerOfCaller.getMethodName())
              .append("(").append(callerOfCaller.getFileName()).append(":").append(callerOfCaller.getLineNumber()).append(")");
        }
        System.out.println(sb.toString());

        try {
            Connection c = connectionPool.poll(
                    ACQUIRE_CONNECTION_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);

            if (c == null) {
                throw new IllegalStateException(
                        "No DB connection available within " + ACQUIRE_CONNECTION_TIMEOUT.toMillis() + " ms");
            }

            if (c.isClosed() || !c.isValid(VALIDATE_TIMEOUT_SECONDS)) {
                safeClose(c);
                return connect(); //  using  new connection to replace  broken connection
            }
            return c;

        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while acquiring DB connection", ie);
        } catch (SQLException se) {
            throw new RuntimeException("Failed validating DB connection", se);
        }
    }

    /** Return a connection to the pool. */
    public void releaseConnection(Connection connection) {
        System.out.println("Releasing connection");

        if (connection == null) return;

        try {
            if (connection.isClosed() || !connection.isValid(VALIDATE_TIMEOUT_SECONDS)) {
                safeClose(connection);
                //  using new connections fill the pool capacity
                connectionPool.offer(connect(), ACQUIRE_CONNECTION_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
                return;
            }
            connectionPool.offer(connection, ACQUIRE_CONNECTION_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);

        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            safeClose(connection);
            throw new RuntimeException("Interrupted while returning DB connection", ie);
        } catch (SQLException se) {
            safeClose(connection);
            throw new RuntimeException("Failed validating DB connection on return", se);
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

    private void safeClose(Connection c) {
        if (c == null) return;
        try { c.close(); } catch (SQLException ignore) {}
    }

    public void shutdown() {
        Connection c;
        while ((c = connectionPool.poll()) != null) {
            safeClose(c);
        }
    }
}