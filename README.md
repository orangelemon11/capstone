# Help desk system - backend

## Project overview

This is a help desk application (backend only). 
It is built to help manage various issues that customers may have.
The target audience includes small companies and growing businesses.
The application provides the following features:
- submitting support tickets
- tracking ticket status
- assigning tickets to agents
- facilitating customer issue resolution   
- enabling communication between agents and customers
- role-based access control

## Technology stack

1. Java - whole project is written in java programming language
2. Spring Boot
3. Spring Security - authentication and authorization
4. Spring Data JPA - data persistence
5. Hibernate - ORM
6. PostgreSQL - database
7. Maven - dependency management
8. JUnit 5 - automated tests
9. Mockito - unit test and mocks
10. MockMvc - Http integration tests
11. Swagger/OpenApi - Api documentation
12. BCrypt - password hashing

## Architecture

The backend follows a three-layer architecture,
which separates the presentation layer,
business logic layer and data access layer.
The advantage of this kind of architecture is separation of concerns,
which facilitates application maintainability, scalability and testing.

- **Presentation layer** - responsible for handling http requests and returning responses.
- **Business logic layer** - responsible for business logic and enforcing access control.
- **Data access layer** - responsible for persisting data and interacting with the database.


## Prerequisites

The project was developed and tested using: 

- Java JDK 25
- Apache Maven 3.9.12
- PostgreSQL 18.6
- Git

## Database setup

### Creating PostgreSQL user

```sql
CREATE USER capstone_user WITH PASSWORD 'some_password';
```

### Creating the database

```sql
CREATE DATABASE capstone OWNER capstone_user;
CREATE DATABASE capstone_test OWNER capstone_user;
```

`capstone` - main database used in the application.
`capstone_test` - application for test purposes.

### Database structure import 

```bash
psql -h localhost -U capstone_user -d capstone -f db-schema.sql
```

## Configuration

There are two main configuration files
1. `/src/main/resources/application.properties` - main configuration file for the entire application.
2. `/src/test/resources/application.properties` - configuration file only for test purposes.

Both configuration files use two variables that you need to configure.
`DB_USERNAME` and `DB_PASSWORD`, which are the username and the password for your database.

## Running the application

### Clone the repository

```
git clone https://github.com/orangelemon11/capstone
cd capstone
```

### Set the environment variables

```
export DB_USERNAME=capstone_user
read -s -p "password: " DB_PASSWORD
export DB_PASSWORD
```

### Start the application

```mvn spring-boot:run```

### Access the application

The backend will be available at the url below.
`http://localhost:8080`

## Api documentation

Api documentation is generated automatically by Swagger/OpenAPI.
Swagger allows to find and test available api endoints.
Secured endpoints require Http Basic authentication.

[Swagger UI](http://localhost:8080/swagger-ui/index.html)
[OpenApi Json](http://localhost:8080/v3/api-docs)

## Authentication and security

This application uses HTTP Basic Authentication. So the users can authenticate using e-mail address and password.
Passwords are hashed in the before stored in the database using BCrypt.
The application also uses Role-Based Access Control.

### User roles

- **CUSTOMER** - is allowed to create own tickets, request ticket status and communicate with agents.
- **AGENT** - is allowed to manage tickets assigned to them, change ticket status and communicate with customers.
- **ADMIN** - can manage tickets and see ticket statistics.

#### How to Use the CSRF Token

1. Send a GET request to `/api/csrf`.
2. Retrieve the CSRF token from the response.
3. Include the `XSRF-TOKEN` cookie in subsequent requests.
4. Send the token in the `X-XSRF-TOKEN` request header for state-changing requests.

## Authors

Tymon Mickiewicz