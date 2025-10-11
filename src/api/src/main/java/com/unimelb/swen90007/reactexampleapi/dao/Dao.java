package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.model.PaymentRecord;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.model.Schedule;
import com.unimelb.swen90007.reactexampleapi.model.User;
import com.unimelb.swen90007.reactexampleapi.model.Wallet;

public abstract class Dao {
    protected final String schema = "app";

    public static DaoInterface<?> getDao(Object object) {
        if (object instanceof User) {
            return PostgresUserDao.getInstance();
        } else if (object instanceof Ride) {
            return PostgresRideDao.getInstance();
        } else if (object instanceof Wallet) {
            return PostgresWalletDao.getInstance();
        } else if (object instanceof Schedule) {
            return PostgresScheduleDao.getInstance();
        } else if (object instanceof PaymentRecord) {
            return PostgresPaymentRecordDao.getInstance();
        }
        throw new IllegalArgumentException("No DAO found for object type: " + object.getClass().getSimpleName());
    }
}
