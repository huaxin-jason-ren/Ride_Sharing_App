package com.unimelb.swen90007.reactexampleapi.model;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidPostcodeException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserException;
import com.unimelb.swen90007.reactexampleapi.service.exception.InsufficientFundsException;

public class Rider extends User {
    private Ride currentRide;
    private List<Ride> rides; // Foreign key mapping - list of all rides

    protected Rider(int id, String name, String email, String passwordHash, int version) throws InvalidUserException {
        super(id, name, email, passwordHash, Role.RIDER, version);
    }

    public Ride requestRide(Connection conn, Quote quote) throws InvalidRideException, InvalidPostcodeException, InsufficientFundsException, DaoException {
        // Check if the rider has enough funds
        int balance = getWallet(conn).getBalanceCents();
        if (balance < quote.getPriceCents()) {
            throw new InsufficientFundsException("Insufficient funds");
        }

        return Ride.create(this.getId(), quote.getPickupPostcode(), quote.getDropPostcode(), quote.getScheduledAt(), quote.getPriceCents());
    }

    public Optional<Ride> getCurrentRide(Connection conn) throws DaoException {
        if (currentRide == null) {
            var ride = RideDao.getInstance().findCurrentForRider(conn, this.getId());
            if (ride.isPresent()) {
                currentRide = ride.get();
            }
        }
        
        return Optional.ofNullable(currentRide);
    }
    
    /**
     * Get all rides for this rider (foreign key mapping).
     * Uses lazy loading - only loads from database when first accessed.
     */
    public List<Ride> getRides(Connection conn) throws DaoException {
        if (rides == null) {
            rides = RideDao.getInstance().findByRiderId(conn, this.getId());
        }
        return rides;
    }
}
