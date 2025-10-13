package com.unimelb.swen90007.reactexampleapi.model;

import java.sql.Connection;
import java.util.Optional;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidPostcodeException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserException;
import com.unimelb.swen90007.reactexampleapi.service.exception.InsufficientFundsException;

public class Rider extends User {
    private Ride currentRide;

    protected Rider(int id, String name, String email, String passwordHash, int version) throws InvalidUserException {
        super(id, name, email, passwordHash, Role.RIDER, version);
    }

    public Ride requestRide(Connection conn, Quote quote) throws InvalidRideException, InvalidPostcodeException, InsufficientFundsException, DaoException {
        // Check if the rider has enough funds
        int balance = getWallet(conn).getBalanceCents();
        if (balance < quote.getPriceCents()) {
            throw new InsufficientFundsException("Insufficient funds");
        }

        return Ride.create(this, quote.getPickupPostcode(), quote.getDropPostcode(), quote.getScheduledAt(), quote.getPriceCents());
    }

    // Current ride should be loaded by service layer and passed to domain methods
    public void setCurrentRide(Ride ride) {
        this.currentRide = ride;
    }
    
    public Optional<Ride> getCurrentRide() {
        return Optional.ofNullable(currentRide);
    }
    
}
