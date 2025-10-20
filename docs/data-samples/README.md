# Test Data for 8AM Express Application

This document describes the pre-populated test data available in the deployed 8AM Express application. The database contains realistic sample data to enable comprehensive testing of all application features.

## Quick Access Information

**All test users have the password: `password123`**

## Test Users

### 1. Test Rider
- **Name:** Alice Williams
- **Email:** `alice.williams@email.com`
- **Role:** RIDER
- **Initial State:** $0.00 balance, 0 rides
- **Purpose:** Test all rider functionality (insufficient funds, wallet top-up, ride request, ride cancellation, ride history)

### 2. Test Driver
- **Name:** Elena Martinez
- **Email:** `elena.martinez@email.com`
- **Role:** DRIVER
- **Initial State:** No schedule, 0 rides
- **Purpose:** Test all driver functionality (view rides, accept rides, begin ride, complete ride)

## Available Data

The database includes:
- **2 Users:** 1 Rider + 1 Driver with realistic names and email addresses
- **2 Wallets:** Different balance scenarios for testing
- **Refresh tokens:** For testing authentication flows
- **Driver schedules:** Can be created by drivers for availability tracking

## Business Rules

1. **Active Ride Constraint:** Each rider can only have one active ride (REQUESTED, ACCEPTED, or ENROUTE status)
2. **Driver Availability:** By default, drivers have no schedule restrictions and can accept any available rides
3. **Balance Validation:** Riders must have sufficient balance before ride creation
4. **State Transitions:** Rides follow strict state transitions (REQUESTED → ACCEPTED → ENROUTE → COMPLETED)