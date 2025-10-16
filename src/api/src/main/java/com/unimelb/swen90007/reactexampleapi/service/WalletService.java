package com.unimelb.swen90007.reactexampleapi.service;

import java.sql.Connection;

import com.unimelb.swen90007.reactexampleapi.dao.UnitOfWork;
import com.unimelb.swen90007.reactexampleapi.dao.UserDao;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;
import com.unimelb.swen90007.reactexampleapi.model.User;
import com.unimelb.swen90007.reactexampleapi.model.Wallet;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;
import com.unimelb.swen90007.reactexampleapi.dao.WalletDao;
import com.unimelb.swen90007.reactexampleapi.service.exception.UserNotFoundException;
import com.unimelb.swen90007.reactexampleapi.dao.EagerLoadOption;

/**
 * Service for wallet operations.
 * Handles viewing and updating wallet balances for riders and drivers.
 * 
 * Business Rules:
 * - Riders can view and credit their wallet
 * - Drivers can only view their wallet (cannot update)
 * - All wallet operations are atomic transactions
 */
public class WalletService {

    /**
     * Get wallet balance for a user.
     * Works for both riders and drivers.
     */
    public Wallet getWallet(int userId) throws InternalServiceException, UserNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();
            
            // Verify user exists
            var userOpt = UserDao.getInstance().findById(conn, userId, EagerLoadOption.WALLET);
            if (userOpt.isEmpty()) {
                throw new UserNotFoundException("User not found");
            }
            
            User user = userOpt.get();
            Wallet wallet = user.getWallet();
            
            UnitOfWork.commit();
            return wallet;
        } catch (DuplicateException | VersionMismatchedException | DaoException e) {
            throw new InternalServiceException("WalletService.getWallet failed", e);
        } finally {
            UnitOfWork.end();
        }
    }

    /**
     * Credit amount to a rider's wallet.
     * Only riders can credit their wallet - drivers cannot.
     */
    public Wallet creditWallet(int userId, int amountCents) throws InternalServiceException, UserNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();
            
            // Verify user exists and is a rider
            var userOpt = UserDao.getInstance().findById(conn, userId, EagerLoadOption.WALLET);
            if (userOpt.isEmpty()) {
                throw new UserNotFoundException("User not found");
            }

            User user = userOpt.get();
            if (!user.isRider()) {
                throw new InternalServiceException("Only riders can credit their wallet");
            }

            // Lock wallet row to avoid optimistic version conflicts under contention
            Wallet wallet = WalletDao.getInstance()
                    .findByUserIdForUpdate(conn, userId)
                    .orElseThrow(() -> new InternalServiceException("Wallet not found"));

            wallet.credit(amountCents);
            
            UnitOfWork.commit();
            return wallet;
        } catch (DuplicateException | VersionMismatchedException | DaoException e) {
            throw new InternalServiceException("WalletService.creditWallet failed", e);
        } finally {
            UnitOfWork.end();
        }
    }

}