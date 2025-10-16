package com.unimelb.swen90007.reactexampleapi.service.rider;

import com.unimelb.swen90007.reactexampleapi.dao.*;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ActiveRideException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;
import com.unimelb.swen90007.reactexampleapi.api.exception.ForbiddenException;
import com.unimelb.swen90007.reactexampleapi.model.*;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidPostcodeException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideStateException;
import com.unimelb.swen90007.reactexampleapi.service.exception.*;

import java.sql.Connection;
import java.util.*;

public class RiderRideService {
    public Quote quote(String pickupPostcode, String dropPostcode) throws InvalidPostcodeException {
        return Quote.calculate(pickupPostcode, dropPostcode);
    }

    public Ride requestRideNow(int riderId, String pickupPostcode, String dropPostcode,
                               int expectedPriceCents) throws InvalidRideException, InvalidPostcodeException, InternalServiceException, QuoteMismatchException, ActiveRideException, InsufficientFundsException, UserNotFoundException {
        try {
            // Ensure the expected price is the same as the quote price
            var quote = Quote.calculate(pickupPostcode, dropPostcode);
            if (expectedPriceCents != quote.getPriceCents()) {
                throw new QuoteMismatchException("Quote mismatch");
            }

            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            // Load the rider
            Rider rider = findRiderById(conn, riderId, EagerLoadOption.WALLET);

            // Request the ride
            Ride ride = rider.requestRide(conn, quote);

            UnitOfWork.commit();
            return ride;
        } catch (DuplicateException e) {
            throw new ActiveRideException("Active ride already exists for rider", e);
        } catch (VersionMismatchedException | DaoException e) {
            throw new InternalServiceException("RideDao.insert failed:" + e.getMessage());
        } finally {
            UnitOfWork.end();
        }
    }

    public Optional<Ride> getCurrent(int riderId) throws InternalServiceException, UserNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();
            
            Rider rider = findRiderById(conn, riderId);
            
            // Load rider's current ride via RideDao for correctness (filters + LIMIT 1)
            var rideOpt = RideDao.getInstance().findCurrentForRider(conn, riderId);
            if (rideOpt.isPresent()) {
                rider.setCurrentRide(rideOpt.get());
            }
            var ride = rider.getCurrentRide();

            UnitOfWork.commit();
            return ride; 
        } catch (DuplicateException | VersionMismatchedException | DaoException e) {
            throw new InternalServiceException("RideDao.findCurrentForRider failed", e);
        } finally {
            UnitOfWork.end();
        }
    }

    public Ride cancelRide(int riderId, int rideId)
            throws InternalServiceException, UserNotFoundException, ForbiddenException, InvalidRideStateException, RideNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            Rider rider = findRiderById(conn, riderId);

            var rideOpt = RideDao.getInstance().findById(conn, rideId);
            Ride ride = rideOpt.get();
            ride.cancel(rider);

            UnitOfWork.commit();
            return ride;
        } catch (VersionMismatchedException e) {
            throw new InvalidRideStateException("Ride version mismatch", e);
        } catch (DuplicateException | DaoException e) {
            throw new InternalServiceException("RiderRideService.cancelRide failed", e);
        } finally {
            UnitOfWork.end();
        }
    }

    public List<Map<String, Object>> getRideHistory(int riderId)
            throws InternalServiceException, UserNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            //  check user exist and is rider
            findRiderById(conn, riderId);

            List<Map<String, Object>> items =
                    PostgresPaymentRecordDao.getInstance().findRiderHistoryWithPayment(conn, riderId);

            UnitOfWork.commit();
            return items;
        } catch (DaoException | VersionMismatchedException|DuplicateException e) {
            throw new InternalServiceException("RiderRideService.getRideHistory failed", e);
        } catch (UserNotFoundException e) {
            throw new UserNotFoundException("User not found");
        }
        finally {
            UnitOfWork.end();
        }
    }

    private Rider findRiderById(Connection conn, int riderId, EagerLoadOption... options) throws UserNotFoundException, DaoException {
        var user = UserDao.getInstance().findById(conn, riderId);
        if (user.isEmpty() || !user.get().isRider()) {
            throw new UserNotFoundException("User not found");
        }
        return (Rider) user.get();
    }
}
