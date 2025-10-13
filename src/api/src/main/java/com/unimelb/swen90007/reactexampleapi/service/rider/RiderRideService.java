package com.unimelb.swen90007.reactexampleapi.service.rider;

import com.unimelb.swen90007.reactexampleapi.dao.EagerLoadOption;
import com.unimelb.swen90007.reactexampleapi.dao.UnitOfWork;
import com.unimelb.swen90007.reactexampleapi.dao.UserDao;
import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ActiveRideException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;
import com.unimelb.swen90007.reactexampleapi.model.Quote;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.model.Rider;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidPostcodeException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideException;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;
import com.unimelb.swen90007.reactexampleapi.service.exception.QuoteMismatchException;
import com.unimelb.swen90007.reactexampleapi.service.exception.UserNotFoundException;
import com.unimelb.swen90007.reactexampleapi.service.exception.InsufficientFundsException;

import java.sql.Connection;
import java.util.Optional;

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
            Rider rider = findRiderById(conn, riderId);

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

    private Rider findRiderById(Connection conn, int riderId) throws UserNotFoundException, DaoException {
        var user = UserDao.getInstance().findById(conn, riderId, EagerLoadOption.WALLET);
        if (user.isEmpty() || !user.get().isRider()) {
            throw new UserNotFoundException("User not found");
        }
        return (Rider) user.get();
    }
}
