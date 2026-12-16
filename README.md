# AgriLink – Agricultural Marketplace and Equipment Rental Platform

> This repository was originally created for Tools subject practice. It has been extended to include the AgriLink agricultural marketplace project.

## 1. Project Overview

AgriLink is a web-based agricultural marketplace designed to connect farmers and customers. It provides functionality for agricultural product listings, equipment rentals, user accounts, communication, and marketplace transactions.

The project contains a frontend application and a Spring Boot backend.

## 2. Main Objectives

- Connect farmers and customers through an online marketplace.
- Allow farmers to publish and manage agricultural product listings.
- Allow farmers to list equipment for rental.
- Allow customers to request equipment rentals.
- Support user registration, login, and profile management.
- Provide account password recovery functionality.
- Support communication and notifications.
- Protect user operations through authentication and authorization.

## 3. Technologies Used

### Frontend

- HTML5
- CSS3
- JavaScript

### Backend

- Java
- Spring Boot
- Maven
- REST API
- JUnit
- Spring Boot Test
- MockMvc

### Development Tools

- Visual Studio Code
- Git and GitHub
- PowerShell
- Maven

## 4. Project Structure

```text
Tools_practice_htmlcss/
│
├── README.md
│
├── agrilink-frontend/
│   ├── index.html
│   ├── css/
│   └── JavaScript files
│
├── agrilink-backend/
│
└── spring-backend/
    ├── pom.xml
    └── src/
        ├── main/
        │   ├── java/
        │   │   └── com/agrilink/
        │   └── resources/
        │       ├── application.properties
        │       └── schema.sql
        │
        └── test/
            └── java/
                └── com/agrilink/
                    ├── ApiIntegrationTest.java
                    ├── AdditionalApiTest.java
                    ├── MarketplaceTest.java
                    └── RentalWorkflowTest.java
```

## 5. Implemented Project Modifications

The following modifications and features were implemented during project development.

### 5.1 Frontend Modifications

- Updated the main frontend page.
- Modified dashboard styling.
- Corrected frontend symbols and character encoding issues.
- Improved the presentation of marketplace content and sections.
- Worked on profile and login interface corrections.
- Maintained the existing frontend CSS structure.

### 5.2 Backend and API Modifications

- Extended the Spring Boot backend functionality.
- Implemented and improved authentication-related API operations.
- Added profile reading and updating functionality.
- Added registration validation.
- Added password recovery and reset validation.
- Improved marketplace product and equipment operations.
- Added product ownership checks.
- Improved equipment rental request workflows.
- Added rental authorization and status validation.
- Tested messaging and notification API operations.

### 5.3 Profile Management

- Read authenticated user profile information.
- Update profile information.
- Prevent unauthenticated profile access.

### 5.4 Authentication and Password Recovery

- Validate user registration.
- Reject duplicate email addresses.
- Reject passwords that do not meet minimum requirements.
- Support password recovery verification.
- Validate new passwords.
- Support logout and session invalidation.

### 5.5 Marketplace Management

- Farmers can create product listings.
- Farmers can create equipment listings.
- Farmers can update their own products.
- Farmers can delete their own products.
- Customers cannot create farmer-only listings.
- Validate product prices, quantities, and equipment rental prices.
- Prevent unauthorized modifications to another farmer's listings.

### 5.6 Equipment Rental Management

- Customers can request equipment rentals.
- Farmers cannot rent their own equipment.
- Validate equipment availability dates.
- Prevent overlapping rental requests.
- Equipment owners can approve or reject requests.
- Renters can cancel their own requests.
- Prevent unauthorized rental status changes.

### 5.7 Communication and Notifications

- Test public API access to applicable message and notification endpoints.
- Test authenticated message and notification access.
- Verify that protected contact operations require authentication.

## 6. Backend Test Implementation

Four Java test classes are included in:

`spring-backend/src/test/java/com/agrilink/`

| Test class              | Number of tests |
| ----------------------- | --------------- |
| ApiIntegrationTest.java | 4               |
| AdditionalApiTest.java  | 11              |
| MarketplaceTest.java    | 8               |
| RentalWorkflowTest.java | 12              |
| **Total**               | **35**          |

### 6.1 ApiIntegrationTest.java – 4 Tests

1. Verify registration, login, and product listings do not expose or store national IDs.
2. Verify two customers cannot purchase more than the remaining product stock.
3. Verify cart quantity respects available stock.
4. Verify rental requests are serialized and only the farmer can approve or reject them.

### 6.2 AdditionalApiTest.java – 11 Tests

1. Registration rejects short passwords.
2. Registration rejects duplicate email addresses.
3. Authenticated users can read and update their profiles.
4. Unauthenticated users cannot read protected profiles.
5. Logout invalidates the user session.
6. Invalid password recovery verification codes are rejected.
7. Short new passwords are rejected.
8. Product categories can be accessed publicly.
9. Product and equipment listings can be accessed publicly.
10. Public message and notification endpoints are tested, including protected contacts access.
11. Authenticated users can access messaging and notification operations.

### 6.3 MarketplaceTest.java – 8 Tests

1. Farmers can create product and equipment listings.
2. Customers cannot create farmer-only product or equipment listings.
3. Product creation rejects invalid prices and quantities.
4. Equipment creation rejects invalid rental prices.
5. Farmers can update their own products.
6. Farmers cannot update another farmer's products.
7. Farmers cannot delete another farmer's products.
8. Farmers can remove their own products, while unauthenticated users cannot create marketplace listings.

### 6.4 RentalWorkflowTest.java – 12 Tests

1. Customers can request equipment rentals.
2. Farmers cannot rent their own equipment.
3. Rental requests before equipment availability are rejected.
4. Rental requests after equipment availability are rejected.
5. Overlapping rental requests are rejected.
6. Equipment owners can approve rental requests.
7. Equipment owners can reject rental requests.
8. Renters can cancel their own rental requests.
9. Unrelated users cannot update rental requests.
10. Equipment owners cannot set invalid rental statuses.
11. Renters and equipment owners can view their rental requests.
12. Unauthenticated users cannot create rental requests.

## 7. Running the Backend

### Requirements

- Java Development Kit compatible with the project's Java configuration.
- Maven.
- Visual Studio Code or another Java IDE.

### Step 1: Open the project

Open the repository folder in Visual Studio Code.

### Step 2: Open the backend folder

```powershell
cd spring-backend
```

### Step 3: Run all tests

```powershell
mvn test
```

### Step 4: Run the backend application

```powershell
mvn spring-boot:run
```

## 8. Test Results

The complete backend test suite was executed successfully.

| Result    | Count |
| --------- | ----- |
| Tests run | 35    |
| Failures  | 0     |
| Errors    | 0     |
| Skipped   | 0     |

**Build result: BUILD SUCCESS**

These results confirm that all 35 implemented backend tests passed in the tested environment. They do not represent complete test coverage of every project feature.

## 9. GitHub Repository

**Repository:**
[https://github.com/ethiopialife76-ed/Tools_practice-](https://github.com/ethiopialife76-ed/Tools_practice-)


## 10. Future Improvements

Potential future development and testing areas include:

- Additional frontend integration tests.
- More authentication and authorization scenarios.
- Cart and checkout workflow testing.
- Image upload validation.
- Additional messaging and notification scenarios.
- Database integration and error-handling tests.
- Broader end-to-end testing.

## 11. Conclusion

AgriLink provides an agricultural marketplace with product listings, equipment rentals, user account operations, and communication functionality.

The backend test suite currently contains 35 passing tests across four test classes. These tests provide a foundation for validating the implemented API, marketplace, authentication, and rental workflows.
