# Spring Boot Project Template with Authentication

[![Java Version](https://img.shields.io/badge/Java-17-brightgreen)](https://www.oracle.com/java/technologies/javase/jdk17-archive-downloads.html)
[![Spring Boot Version](https://img.shields.io/badge/Spring%20Boot-3.2.x-brightgreen)](https://spring.io/projects/spring-boot)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

A ready-to-use Spring Boot project template with JWT authentication, user roles, and refresh token functionality. This template provides a solid foundation for building secure REST APIs with proper authentication and authorization.

## Features

- **JWT Authentication**: Secure user authentication with JSON Web Tokens
- **Refresh Token**: Support for token refresh to maintain user sessions
- **User Roles**: Role-based access control (RBAC) with USER and ADMIN roles
- **Testcontainers Integration**: Testing with real MySQL databases in isolated containers
- **Comprehensive Exception Handling**: Global exception handler for consistent API responses
- **API Documentation**: Swagger/OpenAPI integration (optional)

## Prerequisites

- JDK 17 or higher
- Gradle 7.6+ or Maven 3.6+
- Docker (for running tests with Testcontainers)
- MySQL (for development/production)

## Getting Started

### Clone the Repository

```bash
git clone <repository-url>
cd project-template-with-auth
```

### Database Setup

The application uses MySQL as the database. You can run it locally or use Docker:

```bash
docker run --name mysql -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=projectdb -e MYSQL_USER=user -e MYSQL_PASSWORD=password -p 3306:3306 -d mysql:8.0
```

### Application Configuration

Update the `application.properties` file with your database connection details:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/projectdb
spring.datasource.username=user
spring.datasource.password=password
```

### JWT Configuration

Customize your JWT secret and expiration times in `application.properties`:

```properties
app.jwt-secret=your-secure-jwt-secret-key
app.jwt-expiration-milliseconds=86400000
app.jwt-refresh-expiration-milliseconds=604800000
```

### Build and Run

#### Using Gradle:

```bash
./gradlew bootRun
```

#### Using Maven:

```bash
./mvnw spring-boot:run
```

The application will start at `http://localhost:8080`.

## API Endpoints

### Authentication

| Method | URL                      | Description                     | Request Body                                  | Access        |
|--------|--------------------------|---------------------------------|----------------------------------------------|---------------|
| POST   | `/api/auth/signup`       | Register a new user             | `{"username":"user","email":"email@example.com","password":"password"}` | Public        |
| POST   | `/api/auth/login`        | Authenticate user               | `{"usernameOrEmail":"user","password":"password"}` | Public        |
| POST   | `/api/auth/refreshtoken` | Refresh authentication token    | `{"refreshToken":"your-refresh-token"}`      | Public        |
| POST   | `/api/auth/logout`       | Logout and invalidate token     | `{"refreshToken":"your-refresh-token"}`      | Authenticated |

## Testing

Run tests using:

```bash
./gradlew test
```

The tests utilize Testcontainers to spin up a real MySQL database instance in a Docker container, ensuring that tests run against an environment similar to production.

### Test Configuration

Test-specific configurations are in `application-test.properties`:

```properties
spring.datasource.url=jdbc:tc:mysql:8.0:///testdb
spring.datasource.driver-class-name=org.testcontainers.jdbc.ContainerDatabaseDriver
```

## Project Structure

```
src/
├── main/
│   ├── java/
│   │   └── com/
│   │       └── beniamin/
│   │           └── projecttemplatewithauth/
│   │               ├── config/          # Configuration classes
│   │               ├── controller/      # REST controllers
│   │               ├── dto/             # Data Transfer Objects
│   │               ├── entity/          # JPA entities
│   │               ├── exception/       # Exception handling
│   │               ├── repository/      # Spring Data repositories
│   │               ├── security/        # Security configuration
│   │               └── service/         # Business logic
│   └── resources/
│       └── application.properties       # Application configuration
└── test/
    ├── java/                            # Test classes
    └── resources/
        └── application-test.properties  # Test configuration
```

## Error Handling

The application implements a global exception handler that provides consistent error responses:

```json
{
  "timestamp": "2023-06-19 14:25:30",
  "message": "Error message",
  "errorCode": "ERR_AUTH_INVALID_CREDENTIALS"
}
```

## Contributing

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add some amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Acknowledgments

- [Spring Boot](https://spring.io/projects/spring-boot)
- [Spring Security](https://spring.io/projects/spring-security)
- [JSON Web Tokens](https://jwt.io/)
- [Testcontainers](https://www.testcontainers.org/)
