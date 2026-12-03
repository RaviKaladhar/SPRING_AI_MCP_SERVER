# Spring AI MCP Server

Enterprise-grade Model Context Protocol (MCP) server implementation using Spring AI for AI-driven ticket management and data retrieval.

## Features

- **MCP Tools**: Retrieves cricket history, current date/time, ticket summaries, creates tickets
- **Comprehensive Evaluators**: Validates all MCP tool outputs against business requirements
- **Production-Ready**: 75%+ code coverage, global exception handling, configuration management
- **Spring AI Integration**: Leverages Spring AI for LLM capabilities
- **Docker Support**: Ready for containerized deployment

## Tech Stack

- Java 21
- Spring Boot 4.1.0
- Spring AI (MCP Server)
- JUnit 5, Mockito, Hamcrest
- Jacoco (75% code coverage)
- H2/MySQL
- Gradle

## Build & Run

```bash
./gradlew clean build
./gradlew bootRun
```

## Testing

```bash
./gradlew test
# Coverage report in build/jacoco/index.html
```

## Project Structure

```
src/
├── main/java/com/project/springAI/
│   ├── tools/           - MCP tool implementations
│   ├── evaluator/       - Output validators for MCP tools
│   ├── exception/       - Global exception handlers
│   ├── dto/            - Data transfer objects
│   ├── entity/         - JPA entities
│   └── config/         - Application configuration
└── test/java/           - Comprehensive unit tests
```

## API & MCP Tools

The server provides 5 MCP tools:
1. **retrieveCricketHistory** - Get cricket match data
2. **currentDate** - Get current date in specified timezone
3. **currentTime** - Get current time
4. **ticketSummary** - Retrieve support ticket details
5. **createTicket** - Create new support ticket

## Code Quality

- **Testing**: 6+ integration tests, 20+ unit tests
- **Coverage**: 75% minimum code coverage (Jacoco)
- **CI/CD**: GitHub Actions pipeline with automated testing and coverage verification
- **Static Analysis**: Input validation, null safety, exception handling

## Configuration

- `application-dev.yml` - Development with H2 in-memory DB
- `application-test.yml` - Test configuration
- `application-prod.yml` - Production configuration with connection pooling

## License

MIT
