package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;
import com.unimelb.swen90007.reactexampleapi.model.PaymentRecord;

import java.sql.*;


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
            ps.setInt(1, record.getRide().getId());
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
        // Payment records are immutable - updates are not allowed
        throw new DaoException("Payment records cannot be updated - they are immutable for audit purposes");
    }



    @FunctionalInterface
    private interface Binder { void bind(PreparedStatement ps) throws SQLException; }

}