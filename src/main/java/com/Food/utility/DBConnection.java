
package com.Food.utility;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Central database access point.
 *
 * Uses a small connection pool to reuse database connections.
 * Compatible with existing DAOs.
 * Connected to TiDB Cloud.
 */
public class DBConnection {

    private static final Logger LOG =
            Logger.getLogger(DBConnection.class.getName());

    private static final String URL =
            System.getenv().getOrDefault(
                    "DB_URL",
                    "jdbc:mysql://gateway01.ap-southeast-1.prod.aws.tidbcloud.com:4000/food_delivery_application"
                    + "?sslMode=VERIFY_IDENTITY&serverTimezone=UTC"
                    + "&connectTimeout=10000&socketTimeout=30000"
            );

    private static final String USERNAME =
            System.getenv("DB_USERNAME");

    private static final String PASSWORD =
            System.getenv("DB_PASSWORD");

    private static final int POOL_SIZE = 8;

    private static final long BORROW_TIMEOUT_MS = 8000;

    private static final BlockingQueue<Connection> POOL =
            new ArrayBlockingQueue<>(POOL_SIZE);

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            LOG.severe("MYSQL JDBC DRIVER NOT FOUND: " + e.getMessage());
        }
    }

    private DBConnection() {
        // Static utility class
    }

    /**
     * Borrows a connection from the pool.
     */
    public static Connection getConnection() {

        try {

            Connection pooled = POOL.poll(
                    BORROW_TIMEOUT_MS,
                    TimeUnit.MILLISECONDS
            );

            if (pooled == null) {
                LOG.warning("DB pool empty - creating new connection");
                return wrap(createConnection());
            }

            if (isUsable(pooled)) {
                return wrap(pooled);
            }

            closeQuietly(pooled);
            LOG.warning("Stale pooled connection replaced");

            return wrap(createConnection());

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

        } catch (SQLException e) {

            LOG.severe("DB connection failed: " + e.getMessage());
            return null;
        }

        try {
            return wrap(createConnection());
        } catch (SQLException ex) {
            LOG.severe("DB connection failed: " + ex.getMessage());
            return null;
        }
    }

    /**
     * Creates a new TiDB Cloud connection.
     */
    private static Connection createConnection() throws SQLException {

        if (USERNAME == null || USERNAME.isEmpty()) {
            throw new SQLException(
                    "DB_USERNAME environment variable is missing"
            );
        }

        if (PASSWORD == null || PASSWORD.isEmpty()) {
            throw new SQLException(
                    "DB_PASSWORD environment variable is missing"
            );
        }

        return DriverManager.getConnection(
                URL,
                USERNAME,
                PASSWORD
        );
    }

    /**
     * Returns the connection to the pool when close() is called.
     */
    private static Connection wrap(final Connection real) {

        InvocationHandler handler = new InvocationHandler() {

            @Override
            public Object invoke(
                    Object proxy,
                    Method method,
                    Object[] args
            ) throws Throwable {

                String name = method.getName();

                if ("close".equals(name)) {
                    returnConnection(real);
                    return null;
                }

                if ("isClosed".equals(name)) {
                    return Boolean.FALSE;
                }

                try {

                    return method.invoke(real, args);

                } catch (InvocationTargetException e) {

                    Throwable cause = e.getCause();

                    if (cause != null) {
                        throw cause;
                    }

                    throw e;
                }
            }
        };

        return (Connection) Proxy.newProxyInstance(
                DBConnection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                handler
        );
    }

    /**
     * Returns a healthy connection to the pool.
     */
    private static void returnConnection(Connection real) {

        if (isUsable(real) && POOL.offer(real)) {
            return;
        }

        closeQuietly(real);
    }

    private static boolean isUsable(Connection con) {

        try {
            return con != null && con.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    private static void closeQuietly(Connection con) {

        try {

            if (con != null) {
                con.close();
            }

        } catch (SQLException ignored) {
            // Connection already broken
        }
    }
}
