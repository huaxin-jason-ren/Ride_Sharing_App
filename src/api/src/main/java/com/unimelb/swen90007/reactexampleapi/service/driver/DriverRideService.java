package com.unimelb.swen90007.reactexampleapi.service.driver;

import com.unimelb.swen90007.reactexampleapi.api.exception.ForbiddenException;
import com.unimelb.swen90007.reactexampleapi.dao.*;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ActiveRideException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;
import com.unimelb.swen90007.reactexampleapi.model.Driver;
import com.unimelb.swen90007.reactexampleapi.model.PaymentRecord;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.model.Rider;
import com.unimelb.swen90007.reactexampleapi.model.Wallet;
import com.unimelb.swen90007.reactexampleapi.dao.WalletDao;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideStateException;
import com.unimelb.swen90007.reactexampleapi.service.exception.DriverNotAvailableException;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;
import com.unimelb.swen90007.reactexampleapi.service.exception.RideNotFoundException;
import com.unimelb.swen90007.reactexampleapi.service.exception.UserNotFoundException;

import java.sql.Connection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class DriverRideService {
    public List<Ride> listAvailable(int driverId) throws InternalServiceException, UserNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            List<Ride> rides = RideDao.getInstance().findAvailable(conn);
            Driver driver = findDriverById(conn, driverId);
            
            // Schedule is now eagerly loaded in the DAO

            java.util.ArrayList<Ride> visibleRides = new java.util.ArrayList<>();
            for (Ride r : rides) {
                if (driver.canSeeRide(r)) {
                    visibleRides.add(r);
                }
            }

            UnitOfWork.commit();
            return visibleRides;
        } catch (DuplicateException | VersionMismatchedException | DaoException e) {
            throw new InternalServiceException("DriverRideService.listAvailable RideDao.findAvailable failed", e);
        } finally {
            UnitOfWork.end();
        }
    }

    public Ride accept(int rideId, int driverId) throws DriverNotAvailableException, InvalidRideStateException, ActiveRideException, InternalServiceException, RideNotFoundException, UserNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            // Load ride and driver
            Ride ride = findById(conn, rideId);
            Driver driver = findDriverById(conn, driverId);
            
            // Schedule is now eagerly loaded in the DAO

            // Accept the ride
            driver.acceptRide(ride);

            UnitOfWork.commit();
            return ride;
        } catch (DuplicateException | DaoException e) {
            throw new InternalServiceException("DriverRideService.accept RideDao.assignDriver failed", e);
        } catch (VersionMismatchedException e) {
            throw new InvalidRideStateException("Ride version mismatch", e);
        } finally {
            UnitOfWork.end();
        }
    }

    public Optional<Ride> getCurrent(int driverId) throws InternalServiceException, UserNotFoundException {
        try { 
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();
            
            Driver driver = findDriverById(conn, driverId);
            
            // Load driver's current ride
            var rideOpt = RideDao.getInstance().findCurrentForDriver(conn, driverId);
            if (rideOpt.isPresent()) {
                driver.setCurrentRide(rideOpt.get());
            }
            
            Optional<Ride> ride = driver.getCurrentRide();

            UnitOfWork.commit();
            return ride;
        }
        catch (DuplicateException | VersionMismatchedException | DaoException e) { 
            throw new InternalServiceException("DriverRideService.getCurrent RideDao.findCurrentForDriver failed", e); 
        } finally {
            UnitOfWork.end();
        }
    }

    public Ride completeRide(int rideId, int driverId) throws InvalidRideStateException, InternalServiceException, RideNotFoundException, UserNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            // Load ride and driver
            Ride ride = findById(conn, rideId);
            Driver driver = findDriverById(conn, driverId);
            
            // Complete the ride (transition from ENROUTE to COMPLETED)
            ride.complete(driver);
            
            // Load rider and driver with eager wallet
            Rider rider = (Rider) UserDao.getInstance()
                    .findById(conn, ride.getRider().getId(), EagerLoadOption.WALLET)
                    .orElseThrow(() -> new UserNotFoundException("Rider not found"));

            Driver driverFull = (Driver) UserDao.getInstance()
                    .findById(conn, driver.getId(), EagerLoadOption.WALLET)
                    .orElseThrow(() -> new UserNotFoundException("Driver not found"));

            // Lock rider wallet
            Wallet riderWallet = WalletDao.getInstance()
                    .findByUserIdForUpdate(conn, rider.getId())
                    .orElseThrow(() -> new InternalServiceException("Rider wallet not found"));
            Wallet driverWallet = WalletDao.getInstance()
                    .findByUserId(conn, driverFull.getId())
                    .orElseThrow(() -> new InternalServiceException("Driver wallet not found"));
            
            // Process payment
            int ridePrice = ride.getPriceCents();
            riderWallet.debitIfEnough(ridePrice);  // Deduct from rider
            driverWallet.credit(ridePrice);        // Credit to driver
            
            // Create payment record
            PaymentRecord.create(ride.getId(), ridePrice);
            
            UnitOfWork.commit();
            return ride;
        } catch (DuplicateException | DaoException e) {
            throw new InternalServiceException("DriverRideService.completeRide failed", e);
        } catch (VersionMismatchedException e) {
            throw new InvalidRideStateException("Ride version mismatch", e);
        } finally {
            UnitOfWork.end();
        }
    }

    private Ride findById(Connection conn, int rideId) throws InternalServiceException, RideNotFoundException {
        try { 
            Optional<Ride> ride = RideDao.getInstance().findById(conn, rideId);
            if (ride.isEmpty()) {
                throw new RideNotFoundException("Ride not found: " + rideId);
            }
            return ride.get();
        }
        catch (DaoException e) { 
            throw new InternalServiceException("DriverRideService.getById RideDao.findById failed", e); 
        }
    }

    private Driver findDriverById(Connection conn, int driverId) throws UserNotFoundException, DaoException {
        // Load driver with wallet and schedule using flexible eager loading (current ride loaded via RideDao when needed)
        var user = UserDao.getInstance().findById(conn, driverId,
            EagerLoadOption.WALLET, EagerLoadOption.SCHEDULE);
        if (user.isEmpty() || !user.get().isDriver()) {
            throw new UserNotFoundException("User not found");
        }
        return (Driver) user.get();
    }

    public Ride beginRide(int driverId, int rideId)
            throws InternalServiceException, UserNotFoundException,
            InvalidRideStateException, RideNotFoundException, ForbiddenException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            Driver driver = findDriverById(conn, driverId);
            Ride ride = findById(conn, rideId);

            ride.enroute(driver);

            UnitOfWork.commit();
            return ride;

        } catch (VersionMismatchedException e) {
            throw new InvalidRideStateException("Ride version mismatch", e);
        } catch (DuplicateException | DaoException e) {
            throw new InternalServiceException("DriverRideService.beginRide failed", e);
        } finally {
            UnitOfWork.end();
        }
    }

    public List<Map<String, Object>> getRideHistory(int driverId)
            throws InternalServiceException, UserNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            findDriverById(conn, driverId);
            List<Map<String, Object>> items =
                    PostgresPaymentRecordDao.getInstance().findDriverHistoryWithPayment(conn, driverId);

            UnitOfWork.commit();
            return items;
        } catch (DaoException | DuplicateException e) {
            throw new InternalServiceException("DriverRideService.getRideHistory failed", e);
        } catch (VersionMismatchedException e) {
            throw new RuntimeException(e);
        } finally {
            UnitOfWork.end();
        }
    }


}
