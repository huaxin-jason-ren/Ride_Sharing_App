package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.model.*;
import com.unimelb.swen90007.reactexampleapi.model.User.Role;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserException;
import com.unimelb.swen90007.reactexampleapi.util.EmailUtil;

import java.util.Set;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * JDBC-backed implementation of UserDao using PostgreSQL.
 *
 * Expected schema:
 CREATE TABLE IF NOT EXISTS app.users(
 user_id     SERIAL PRIMARY KEY,   -- auto increment identity
 user_name        VARCHAR(100) NOT NULL,
 user_email       VARCHAR(255) UNIQUE NOT NULL,
 user_password    VARCHAR(255) NOT NULL,
 user_role        VARCHAR(10) NOT NULL,
 version          INTEGER NOT NULL DEFAULT 1,
 CHECK (user_role IN ('RIDER','DRIVER'))
 );
 */

public class PostgresUserDao extends Dao implements UserDao {
    final String fieldsWithoutUserId = "user_name, user_email, user_password, user_role, version";
    final String fields = "user_id, " + fieldsWithoutUserId;
    
    // Field constants for eager loading
    private static final String BASE_USER_FIELDS = "u.user_id, u.user_name, u.user_email, u.user_password, u.user_role, u.version";
    private static final String WALLET_FIELDS = "w.user_id as wallet_user_id, w.balance_cents, w.version as wallet_version";
    private static final String SCHEDULE_FIELDS = "s.driver_id, s.timeslots_json, s.version as schedule_version";
    private static final String CURRENT_RIDE_FIELDS = "cr.ride_id as current_ride_id, cr.rider_user_id, cr.driver_user_id, cr.pickup_postcode, cr.drop_postcode, cr.scheduled_at, cr.price_cents, cr.status, cr.version as ride_version";

    private static final PostgresUserDao instance = new PostgresUserDao();

    public static PostgresUserDao getInstance() {
        return instance;
    }

    @Override
    public Optional<User> findByEmail(Connection conn, String email) throws DaoException {
        // Default behavior: load wallet and schedule for drivers
        EagerLoadOption[] options = {EagerLoadOption.WALLET, EagerLoadOption.SCHEDULE};
        return findByEmail(conn, email, options);
    }

    /**
     * Find user by email with flexible eager loading options.
     */
    public Optional<User> findByEmail(Connection conn, String email, EagerLoadOption... options) throws DaoException {
        Set<EagerLoadOption> loadOptions = Set.of(options);
        String sql = buildUserQuery(loadOptions).replace("WHERE u.user_id = ?", "WHERE u.user_email = ?");

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            String canonicalEmail = EmailUtil.canonicalize(email);
            ps.setString(1, canonicalEmail);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapUserWithOptions(rs, loadOptions));
                }
                return Optional.empty();
            } 
        } catch (SQLException e) {
            throw new DaoException("UserDao.findByEmail failed", e);
        } catch (InvalidUserException e) {
            throw new DaoException("UserDao.findByEmail create user object failed", e);
        }
    }

    @Override
    public Optional<User> findById(Connection conn, int id) throws DaoException {
        // Default behavior: load wallet and schedule for drivers
        EagerLoadOption[] options = {EagerLoadOption.WALLET, EagerLoadOption.SCHEDULE};
        return findById(conn, id, options);
    }

    /**
     * Find user by ID with flexible eager loading options.
     * 
     * @param conn Database connection
     * @param id User ID
     * @param options Eager loading options (WALLET, SCHEDULE, CURRENT_RIDE)
     * @return Optional User with specified related objects loaded
     */
    public Optional<User> findById(Connection conn, int id, EagerLoadOption... options) throws DaoException {
        Set<EagerLoadOption> loadOptions = Set.of(options);
        String sql = buildUserQuery(loadOptions);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapUserWithOptions(rs, loadOptions));
                }
                return Optional.empty();
            } 
        } catch (InvalidUserException e) {
            throw new DaoException("UserDao.findById failed: " + e.getMessage(), e);
        } catch (SQLException e) {
            throw new DaoException("UserDao.findById failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void insert(Connection conn, User user) throws DaoException, DuplicateException {
        final String sql = """
            INSERT INTO %s.users (%s)
            VALUES (?, ?, ?, ?, ?)
            RETURNING user_id
            """.formatted(schema, fieldsWithoutUserId);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getRole().name());
            ps.setInt(5, user.getVersion());

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Insert returned no id");

                int newId = rs.getInt(1);
                user.setId(newId);
            }
        } catch (SQLException e) {
            //if email not unique
            if ("23505".equals(e.getSQLState())) {
                throw new DuplicateException("Email already exists", e);
            }
            throw new DaoException("UserDao.create failed", e);
        }
    }

    @Override
    public void update(Connection conn, User user) throws DaoException {
        throw new DaoException("UserDao.update not implemented");
    }

    private User mapRow(ResultSet rs) throws SQLException, InvalidUserException {
        int id = rs.getInt("user_id");
        String name = rs.getString("user_name");
        String email = rs.getString("user_email");
        String passwordHash = rs.getString("user_password");
        Role role = Role.valueOf(rs.getString("user_role"));
        int version = rs.getInt("version");

        return User.of(id, name, email, passwordHash, role, version);
    }


    /**
     * Build SQL query based on eager loading options.
     */
    private String buildUserQuery(Set<EagerLoadOption> loadOptions) {
        StringBuilder sql = new StringBuilder("SELECT ");
        sql.append(BASE_USER_FIELDS);
        
        if (loadOptions.contains(EagerLoadOption.WALLET)) {
            sql.append(", ").append(WALLET_FIELDS);
        }
        if (loadOptions.contains(EagerLoadOption.SCHEDULE)) {
            sql.append(", ").append(SCHEDULE_FIELDS);
        }
        if (loadOptions.contains(EagerLoadOption.CURRENT_RIDE)) {
            sql.append(", ").append(CURRENT_RIDE_FIELDS);
        }
        
        sql.append(" FROM ").append(schema).append(".users u");
        
        if (loadOptions.contains(EagerLoadOption.WALLET)) {
            sql.append(" LEFT JOIN ").append(schema).append(".wallets w ON u.user_id = w.user_id");
        }
        if (loadOptions.contains(EagerLoadOption.SCHEDULE)) {
            sql.append(" LEFT JOIN ").append(schema).append(".schedules s ON u.user_id = s.driver_id");
        }
        if (loadOptions.contains(EagerLoadOption.CURRENT_RIDE)) {
            sql.append(" LEFT JOIN ").append(schema).append(".rides cr ON u.user_id = cr.rider_user_id AND cr.status NOT IN ('COMPLETED', 'CANCELLED')");
        }
        
        sql.append(" WHERE u.user_id = ?");
        
        return sql.toString();
    }

    /**
     * Map ResultSet to User with related objects based on loading options.
     */
    private User mapUserWithOptions(ResultSet rs, Set<EagerLoadOption> loadOptions) throws SQLException, InvalidUserException, DaoException {
        // Create base user
        User user = mapRow(rs);
        
        // Load wallet if requested
        if (loadOptions.contains(EagerLoadOption.WALLET)) {
            Wallet wallet = mapWallet(rs);
            user.setWallet(wallet);
        }
        
        // Load schedule if requested and user is a driver
        if (loadOptions.contains(EagerLoadOption.SCHEDULE) && user.isDriver()) {
            Schedule schedule = mapSchedule(rs);
            ((Driver) user).setSchedule(schedule);
        }
        
        // Load current ride if requested and user is a rider
        if (loadOptions.contains(EagerLoadOption.CURRENT_RIDE) && user.isRider()) {
            Ride currentRide = mapCurrentRide(rs);
            ((Rider) user).setCurrentRide(currentRide);
        }
        
        return user;
    }

    /**
     * Map wallet from ResultSet.
     */
    private Wallet mapWallet(ResultSet rs) throws SQLException {
        Integer walletUserId = rs.getObject("wallet_user_id", Integer.class);
        if (walletUserId != null) {
            return new Wallet(
                rs.getInt("wallet_user_id"),
                rs.getInt("balance_cents"),
                rs.getInt("wallet_version")
            );
        }
        return null;
    }

    /**
     * Map schedule from ResultSet.
     */
    private Schedule mapSchedule(ResultSet rs) throws SQLException, DaoException {
        Integer driverId = rs.getObject("driver_id", Integer.class);
        if (driverId != null) {
            try {
                return new Schedule(
                    rs.getInt("driver_id"),
                    rs.getString("timeslots_json"),
                    rs.getInt("schedule_version")
                );
            } catch (Exception e) {
                throw new DaoException("Failed to create schedule from database", e);
            }
        }
        return null;
    }

    /**
     * Map current ride from ResultSet.
     */
    private Ride mapCurrentRide(ResultSet rs) throws SQLException, DaoException {
        Integer rideId = rs.getObject("current_ride_id", Integer.class);
        if (rideId != null) {
            try {
                // Create rider object
                User riderUser = User.of(
                    rs.getInt("rider_user_id"),
                    rs.getString("user_name"),
                    rs.getString("user_email"),
                    rs.getString("user_password"),
                    User.Role.valueOf(rs.getString("user_role")),
                    rs.getInt("version")
                );
                Rider rider = (Rider) riderUser;
                
                // Create driver object (may be null)
                Driver driver = null;
                Integer driverUserId = rs.getObject("driver_user_id", Integer.class);
                if (driverUserId != null) {
                    // Note: This is a simplified driver creation - in practice you might want to load full driver details
                    // For now, we'll create a minimal driver object
                    try {
                        User driverUser = User.of(driverUserId, "Unknown", "unknown@email.com", "", User.Role.DRIVER, 1);
                        driver = (Driver) driverUser;
                    } catch (InvalidUserException e) {
                        // Skip driver if we can't create it
                        driver = null;
                    }
                }
                
                return new Ride(
                    rs.getInt("current_ride_id"),
                    rider,
                    driver,
                    rs.getString("pickup_postcode"),
                    rs.getString("drop_postcode"),
                    rs.getTimestamp("scheduled_at").toInstant(),
                    rs.getInt("price_cents"),
                    Ride.Status.valueOf(rs.getString("status")),
                    rs.getInt("ride_version")
                );
            } catch (Exception e) {
                throw new DaoException("Failed to create ride from database", e);
            }
        }
        return null;
    }
}
