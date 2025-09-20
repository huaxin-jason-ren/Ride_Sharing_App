package com.unimelb.swen90007.reactexampleapi.service.rider;

import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.service.UserService;
import com.unimelb.swen90007.reactexampleapi.service.WalletService;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ActiveRideException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.Quote;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.model.Rider;
import com.unimelb.swen90007.reactexampleapi.model.Wallet;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidPostcodeException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideException;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;
import com.unimelb.swen90007.reactexampleapi.service.exception.QuoteMismatchException;
import com.unimelb.swen90007.reactexampleapi.service.exception.UserNotFoundException;
import com.unimelb.swen90007.reactexampleapi.service.exception.InsufficientFundsException;

import java.util.Optional;

public class RiderRideService {
    private final RideDao rideDao;
    private final UserService userService;
    private final WalletService walletService;

    public RiderRideService(RideDao rides, UserService users, WalletService wallets) { 
        this.rideDao = rides; 
        this.userService = users;
        this.walletService = wallets; 
    }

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

            // Load the rider and wallet
            Rider rider = this.userService.findRiderById(riderId);
            Wallet wallet = this.walletService.findByUserId(riderId);

            // Request the ride
            Ride ride = rider.requestRide(quote, wallet);
            return rideDao.insert(ride);
        } catch (DaoException e) {
            throw new InternalServiceException("RideDao.insert failed:" + e.getMessage());
        }
    }

    public Optional<Ride> getCurrent(int riderId) throws InternalServiceException {
        try {
            return rideDao.findCurrentForRider(riderId); 
        } catch (DaoException e) {
            throw new InternalServiceException("RideDao.findCurrentForRider failed", e);
        }
    }
}
