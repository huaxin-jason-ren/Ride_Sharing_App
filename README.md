## SWEN90007 Project

### Overview

This repository contains the project files for **SWEN90007**.
 It includes documentation, source code, and data used for simulations/demonstrations.

 ---

### Repository Structure

```
docs/           # Project documentation (reports, meeting minutes, etc.)
  ├── part1/    # Part 1 documentation (Part 1A & 1B)
  ├── part2/    # Part 2 documentation
  ├── part3/    # Part 3 documentation
data-samples/   # Input data for simulations or demonstrations
src/            # Source code
README.md       # Project overview and details
```

### Deployment Link

https://eightam-express.onrender.com/

---

### Test Data

**The deployed application includes pre-populated test data for comprehensive testing.**

📋 **Quick Access:** All test users have password `password123`

**Test Users:**
- **Sarah Johnson** (`sarah.johnson@email.com`) - Rider with $10,000 balance (sufficient funds)
- **Michael Chen** (`michael.chen@email.com`) - Rider with $5.00 balance (insufficient funds)  
- **David Rodriguez** (`david.rodriguez@email.com`) - Driver (no schedule restrictions by default)

📖 **Detailed Documentation:** See [`docs/data-samples/README.md`](docs/data-samples/README.md) for complete test scenarios and step-by-step testing instructions.

**Key Test Scenarios:**
1. **Successful Ride Request:** Login as Sarah Johnson → Request ride
2. **Insufficient Funds:** Login as Michael Chen → Attempt ride request (will fail due to insufficent balance)
3. **Driver Acceptance:** Login as David Rodriguez → View and accept available rides
---

### Team Members

- Yu Ming Soh
- Kelven Lai
- Siyuan Luo
- Huaxin Ren

### Changelog

- **2025-08-15** — Created initial repository structure and added Part 1 documentation.

  
