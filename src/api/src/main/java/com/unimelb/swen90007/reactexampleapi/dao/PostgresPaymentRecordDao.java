package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;
import com.unimelb.swen90007.reactexampleapi.model.PaymentRecord;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PostgresPaymentRecordDao extends Dao implements PaymentRecordDao {
    final String fieldsWithoutId = "ride_id, payment_timestamp, amount_cents, version";
    final String fields = "payment_record_id, " + fieldsWithoutId;

    private static final PostgresPaymentRecordDao instance = new PostgresPaymentRecordDao();

    public static PostgresPaymentRecordDao getInstance() {
        return instance;
    }

    @Override
    public void insert(Connection conn, PaymentRecord record) throws DaoException, DuplicateException {
        final String sql = """
            INSERT INTO %s.payment_records
            (%s)
            VALUES (?,?,?,?)
            RETURNING payment_record_id
        """.formatted(schema, fieldsWithoutId);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, record.getRideId());
            ps.setTimestamp(2, Timestamp.from(record.getPaymentTimestamp()));
            ps.setInt(3, record.getAmountCents());
            ps.setInt(4, record.getVersion());

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Insert returned no id");
                int id = rs.getInt(1);
                record.setId(id);
            }
        } catch (SQLException e) {
            throw new DaoException("PaymentRecordDao.insert failed (SQLSTATE=" + e.getSQLState() + "): " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Connection conn, PaymentRecord record) throws DaoException, VersionMismatchedException {
        final String sql = """
            UPDATE %s.payment_records
               SET ride_id = ?, 
                   payment_timestamp = ?, 
                   amount_cents = ?, 
                   version = version + 1
             WHERE payment_record_id = ? AND version = ?
        """.formatted(schema);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, record.getRideId());
            ps.setTimestamp(2, Timestamp.from(record.getPaymentTimestamp()));
            ps.setInt(3, record.getAmountCents());
            ps.setInt(4, record.getId());
            ps.setInt(5, record.getVersion());

            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new VersionMismatchedException("Version mismatch for payment record: " + record.getId());
            }
        } catch (SQLException e) {
            throw new DaoException("PaymentRecordDao.update failed (SQLSTATE=" + e.getSQLState() + "): " + e.getMessage(), e);
        }
    }

    @Override
    public List<PaymentRecord> findByRideId(Connection conn, int rideId) throws DaoException {
        final String sql = """
        SELECT %s
          FROM %s.payment_records
         WHERE ride_id = ?
         ORDER BY payment_timestamp DESC
    """.formatted(fields, schema);
        return queryMany(conn, sql, ps -> ps.setInt(1, rideId));
    }

    @FunctionalInterface
    private interface Binder { void bind(PreparedStatement ps) throws SQLException; }

    private List<PaymentRecord> queryMany(Connection conn, String sql, Binder binder) throws DaoException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<PaymentRecord> out = new ArrayList<>();
                while (rs.next()) out.add(map(rs));
                return out;
            }
        } catch (SQLException e) {
            throw new DaoException("PaymentRecordDao.queryMany failed: " + e.getMessage(), e);
        }
    }

    private PaymentRecord map(ResultSet rs) throws SQLException {
        return new PaymentRecord(
                rs.getInt("payment_record_id"),
                rs.getInt("ride_id"),
                rs.getTimestamp("payment_timestamp").toInstant(),
                rs.getInt("amount_cents"),
                rs.getInt("version")
        );
    }
}
