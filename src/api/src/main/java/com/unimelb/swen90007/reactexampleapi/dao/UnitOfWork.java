package com.unimelb.swen90007.reactexampleapi.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;

public class UnitOfWork {
    private static final ThreadLocal<UnitOfWork> current = new ThreadLocal<UnitOfWork>();

    private Connection conn;
    private List<Object> newObjects;
    private List<Object> updatedObjects;
    boolean committed = false;

    public UnitOfWork() {
        this.newObjects = new ArrayList<>();
        this.updatedObjects = new ArrayList<>();
    }

    public static UnitOfWork get() {
        UnitOfWork uow = current.get();
        if (uow == null) {
            uow = new UnitOfWork();
            current.set(uow);
        }
        return uow;
    }

    public static void start() throws DaoException {
        UnitOfWork uow = get();

        uow.conn = ConnectionProvider.getInstance().nextConnection();
        try {
            uow.conn.setAutoCommit(false);
            uow.committed = false;
        } catch (SQLException e) {
           throw new DaoException("UnitOfWork.start failed", e);
        }
    }

    public static void end() {
        UnitOfWork uow = get();
        if (uow != null && uow.conn != null) {
            if (!uow.committed) {
                try {
                    uow.conn.rollback();
                } catch (SQLException e) {
                    e.printStackTrace();
                    System.out.println("Rollback failed");
                }
            }
            ConnectionProvider.getInstance().releaseConnection(uow.conn);
        }

        current.remove();
    }

    public static Connection getConnection() {
        UnitOfWork uow = get();
        return uow.conn;
    }

    public static void registerNew(Object object) {
        get().newObjects.add(object);
    }

    public static void registerDirty(Object object) {
        if (!get().updatedObjects.contains(object) && !get().newObjects.contains(object)) {
            get().updatedObjects.add(object);
        }
    }

    public static void commit() throws DaoException, DuplicateException, VersionMismatchedException {
        UnitOfWork uow = get();
        Connection conn = uow.conn;
        
        try {
            for (Object object : uow.newObjects) {
                DaoInterface<Object> dao = (DaoInterface<Object>) Dao.getDao(object);
                dao.insert(conn, object);
            }

            for (Object object : uow.updatedObjects) {
                DaoInterface<Object> dao = (DaoInterface<Object>) Dao.getDao(object);
                dao.update(conn, object);
            }

            conn.commit();
            uow.committed = true;

            uow.newObjects.clear();
            uow.updatedObjects.clear();
        } catch (SQLException e) {
            // Only for catching SQLExceptions thrown by setAutoCommit(false) and commit()
            // Other exceptions should be thrown to the caller for granular handling
            try {
                conn.rollback();
            } catch (SQLException e1) {
                // ignore
            }
            throw new DaoException("UnitOfWork.commit failed", e);
        }
    }
}
