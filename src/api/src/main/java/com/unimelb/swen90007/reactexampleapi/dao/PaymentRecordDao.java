package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.PaymentRecord;

import java.sql.Connection;
import java.util.List;

public interface PaymentRecordDao extends DaoInterface<PaymentRecord> {
    public static PaymentRecordDao getInstance() {
        return PostgresPaymentRecordDao.getInstance();
    }

    List<PaymentRecord> findByRideId(Connection conn, int rideId) throws DaoException;
    
    /**
     * Find payment records for a specific user (rider or driver).
     * For ride history functionality - retrieves all payments associated with user's rides.
     */
    List<PaymentRecord> findByUserId(Connection conn, int userId) throws DaoException;
}
