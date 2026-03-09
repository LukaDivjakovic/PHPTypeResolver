# PHP Type Resolver

A lightweight static analysis tool for PHP variable type resolution based on PHPDoc `@var` tags. This project provides a Kotlin implementation for inferring types from documentation blocks, handling standard types, union types, and named variable tags.

## Core Functionality

The primary logic is implemented in `inferTypeFromDoc(variable: PhpVariable): PhpType`. It resolves types using a three-phase approach:

1.  **Explicit Name Match**: Searches for a `@var` tag that explicitly mentions the variable name (e.g., `/** @var Type $name */` or `/** @var $name Type */`).
2.  **Unnamed Tag Fallback**: If no explicit match is found, it uses the first `@var` tag that does not contain any variable name (e.g., `/** @var Type */`).
3.  **Mixed Fallback**: If no applicable tag is found or no DocBlock exists, it returns a `mixed` type.

### Supported Features
-   **Standard Types**: e.g., `/** @var User */`
-   **Union Types**: e.g., `/** @var string|int */`
-   **Named Tags**: e.g., `/** @var Logger $log */` for variable `$log`
-   **Multiple Tags**: Correctly picks the relevant tag for the specific variable name.
-   **Description Handling**: Ignores additional text in the tag value after the type/name.

## API Interfaces

The tool relies on the following interfaces (defined in `api.kt`):

-   **`PhpVariable`**: Represents a PHP variable with a name and an optional DocBlock.
-   **`PhpDocBlock`**: Represents the documentation block associated with a variable.
-   **`DocTag`**: Represents an individual tag (like `@var`) within a DocBlock.
-   **`TypeFactory`**: Responsible for creating `PhpType` and union type objects.
-   **`PhpType`**: Represents a resolved PHP type.

## Project Structure

-   `src/main/kotlin/TypeResolver.kt`: Contains the implementation of the `inferTypeFromDoc` function and type parsing logic.
-   `src/main/kotlin/api.kt`: Defines the core API interfaces.
-   `src/test/kotlin/TypeResolverTest.kt`: Comprehensive test suite covering all requirements and edge cases.

## Getting Started

### Prerequisites
-   Java JDK 11 or higher
-   Gradle (included via wrapper)

### Running Tests
To verify the implementation and ensure all scenarios are covered, run the tests using Gradle:

```bash
./gradlew test
```
