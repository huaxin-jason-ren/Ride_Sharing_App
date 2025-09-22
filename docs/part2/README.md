# Part 2: Design Patterns and Architecture Documentation

## Overview

This document provides documentation of the design patterns and architectural decisions implemented in the 8AM Express ride-sharing application for Part 2 of the Software Design and Architecture course.

- [Design Patterns and Principles](https://github.com/SWEN90007-2025-sem2/8AM-Express/tree/main/docs/part2#design-patterns-and-principles)
- [Deliverables](https://github.com/SWEN90007-2025-sem2/8AM-Express/tree/main/docs/part2#deliverables)

---

## Design Patterns and Principles
_This section outlines the design patterns and principles behind our implementation, with justification._

### 1. Layered Architecture
Our system is structured with a clear separation of concerns across the following layers:
- presentation (Web frontend with simple validation logic for required inputs)
- security filter (Checks token and role validity for protected servlet endpoints)
- servlets (Checks for parameter validity, eg. no missing inputs, and calls service to process request)
- service (Acts as a system API that can be called by the servlets. Coordinates interaction between domain models and data mappers)
- domain model (Encapsulates business logic such as state and transition validation)
- data source (Data mappers or DAOs handle writing and reading from database into domain models)

### 2. Domain Model Pattern
- Business logic such as state and transition validation are encapsulated in the domain models. Does not contain data persistence logic. For eg, `Ride.acceptByDriver()` ensures that `Ride` is in `REQUESTED` state before allowing it to be accepted by driver.

### 3. Identity Field
- We used database table generated serial id keys for faster performance and storage efficiency: integer comparisons and indexing are faster than string-based ids. The only exception is the refresh token id, which uses UUID. This is a security measure to prevent enumeration attacks as these tokens are exposed to the frontend. The unpredictability of UUIDs makes it computationally infeasible to guess valid token IDs.

### 4. Foreign Key Mapping
- Object references are stored as foreign keys in models for simplicity and separation of concerns. Storing object references directly either requires lazy loading, which is complicated to implement and may suffer from N+1 queries, or loading all references up front, which is wasteful since not all references may be required. Instead, our design explicitly loads required references at the service layer and pass them into model methods when domain logic requires them. For example, the `Rider.requestRide` method accepts a `Wallet` object to ensure sufficient balance before return a new ride object. 

- By loading only what a use case needs and passing it into domain methods, we keep the domain focused on business rules while retaining performance and clarity. This strikes a balance between efficient data handling and enforcing domain modelling.

### 5. Inheritance Pattern
- The Single Table Inheritance pattern was chosen for implementing `Driver` and `Rider`. There are two reasons for our choice. First, both `Driver` and `Rider` share the same exact attributes, which means there are no wasted columns. Second, enforcing the email uniqueness constraint is simpler and faster with an index on a single table.

### 6. Data Mapper
- Our data source layer implement Data Mappers through our Data Access Object (DAO) classes for data persistence. Certain business constraints are modelled in database queries for further consistency guarantees, for eg. valid ride state transitions.

### 7. Authentication and Authorisation
- We used Spring Security Framework to implement our authentication and authorization features, using JWT tokens. All frontend requests pass through a `TokenAuthenticationFilter` that checks for token validity and enforces role-based access control before reaching protected servlet endpoints. The JWT tokens are stored in database to allow session invalidation, in the event that a token is known to be compromised.

---

## Deliverables

**Note:** All PlantUML diagram files are located in `docs/part2/` directory and images are located in `out/docs/part2/`.

### 1. Class Diagram
*[To be completed by team member]*

### 2. Foreign Key Mapping Pattern
*[To be completed by team member]*

### 3. Inheritance Pattern
The diagrams below show how the Driver and Rider are implemented using Single Table Inheritance pattern.

#### Relational diagram
<img width="274" height="147" alt="inheritance" src="https://github.com/user-attachments/assets/3d506eac-fe5e-439b-8f65-74655e6f4baf" />


#### Partial diagram
<img width="767" height="449" alt="partial_user_class_diagram" src="https://github.com/user-attachments/assets/f50f29c4-215c-42b5-b3f0-4b831cdecb2c" />




### 4. Request Ride Sequence Diagram

The following sequence diagram illustrates the implementation and use of the Data Mapper pattern in the "Request Ride - Rider" use case.

![Request Ride Sequence Diagram](https://github.com/SWEN90007-2025-sem2/8AM-Express/blob/main/out/docs/part2/request_ride_sequence/request_ride_sequence.png)


