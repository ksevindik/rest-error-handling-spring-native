# REST Error Handling in Spring Boot

This is a Spring Boot demonstration project that showcases REST API error handling patterns using Kotlin. The project demonstrates the critical difference between **proprietary Spring Boot error responses** and **RFC 9457 compliant error responses**.

## Table of Contents

- [Key Concept: RFC 9457 Compliance](#key-concept-rfc-9457-compliance)
  - [The Main Difference](#the-main-difference)
  - [⚠️ Critical Requirement for RFC 9457 Compliance](#️-critical-requirement-for-rfc-9457-compliance)
- [Technology Stack](#technology-stack)
- [Key Dependencies](#key-dependencies)
- [Error Handling Examples](#error-handling-examples)
  - [Example 1: Non-RFC 9457 Compliant Error (Proprietary Spring Format)](#example-1-non-rfc-9457-compliant-error-proprietary-spring-format)
  - [Example 2: RFC 9457 Compliant Error (Standard Problem Details)](#example-2-rfc-9457-compliant-error-standard-problem-details)
  - [Example 3: Custom ErrorResponseException with Specific Status Codes](#example-3-custom-errorresponseexception-with-specific-status-codes)
  - [Example 4: Automatic Validation Error Handling](#example-4-automatic-validation-error-handling)
  - [Example 5: Localizing Error Responses](#example-5-localizing-error-responses)
- [API Endpoints](#api-endpoints)
  - [POST /users](#post-users)
  - [GET /users?name={name}](#get-usersnamename)
- [Project Components](#project-components)
  - [Global Error Handler](#global-error-handler)
  - [Custom Exceptions](#custom-exceptions)
- [Running the Application](#running-the-application)
- [Testing the Error Handling](#testing-the-error-handling)
  - [Test 1: Trigger Non-RFC 9457 Compliant Error](#test-1-trigger-non-rfc-9457-compliant-error-proprietary-format)
  - [Test 2: Trigger RFC 9457 Compliant Error (HTTP 403)](#test-2-trigger-rfc-9457-compliant-error-http-403)
  - [Test 3: Trigger RFC 9457 Compliant Error (HTTP 404)](#test-3-trigger-rfc-9457-compliant-error-http-404)
  - [Test 4: Trigger RFC 9457 Compliant Error (HTTP 451)](#test-4-trigger-rfc-9457-compliant-error-http-451)
  - [Test 5: Trigger Validation Error (POST Request Body)](#test-5-trigger-validation-error-post-request-body)
  - [Test 6: Trigger Validation Error (GET Query Parameter)](#test-6-trigger-validation-error-get-query-parameter)
  - [Test 7: Localized Error Response (English)](#test-7-localized-error-response-english)
  - [Test 8: Localized Error Response (Turkish)](#test-8-localized-error-response-turkish)
- [Key Takeaways](#key-takeaways)
- [Implementation Steps for RFC 9457 Compliance](#implementation-steps-for-rfc-9457-compliance)
  - [Step 1: Create a ControllerAdvice](#step-1-create-a-controlleradvice)
  - [Step 2: Create Custom Exceptions](#step-2-create-custom-exceptions)
  - [Step 3: Throw These Exceptions in Your Controllers](#step-3-throw-these-exceptions-in-your-controllers)
  - [Step 4 (Optional): Enhance Validation Error Responses with Field-Level Details](#step-4-optional-enhance-validation-error-responses-with-field-level-details)
  - [Step 5 (Optional): Localize Error Responses](#step-5-optional-localize-error-responses)
- [Production Considerations](#production-considerations)

## Key Concept: RFC 9457 Compliance

**RFC 9457** (previously RFC 7807) defines the "Problem Details for HTTP APIs" standard - a machine-readable format for specifying errors in HTTP API responses. 

### The Main Difference:

- **Exceptions NOT inheriting from `ErrorResponseException`**: Spring returns a proprietary error format
- **Exceptions inheriting from `ErrorResponseException`**: Spring returns RFC 9457 compliant Problem Details format

This project demonstrates both approaches to highlight why RFC 9457 compliance matters for API interoperability.

### ⚠️ Critical Requirement for RFC 9457 Compliance

For Spring Boot to generate RFC 9457 compliant error responses, you **must** add a `@ControllerAdvice` (or `@RestControllerAdvice`) that extends `ResponseEntityExceptionHandler`. Without this, even exceptions inheriting from `ErrorResponseException` will return proprietary error formats.

This project includes the required configuration:

```kotlin
@RestControllerAdvice
class TestGlobalErrorAdvice : ResponseEntityExceptionHandler() {
}
```

**Why is this necessary?**

- `ResponseEntityExceptionHandler` is Spring's built-in support class for RFC 9457 compliance
- It automatically converts `ErrorResponse` exceptions (including `ErrorResponseException`) into Problem Details format
- Without it, Spring falls back to its legacy error handling mechanism, which produces proprietary error responses
- The class can be empty - simply extending `ResponseEntityExceptionHandler` is sufficient for basic RFC 9457 support
- You can override methods in this class to customize error handling for specific exception types

## Technology Stack

- **Spring Boot:** 3.5.7
- **Kotlin:** 1.9.25
- **Java:** 17
- **Build Tool:** Gradle (Kotlin DSL)

## Key Dependencies

- Spring Boot Starter Web
- Spring Boot Starter Validation
- Spring Boot Starter Actuator
- Jackson Kotlin Module

## Error Handling Examples

### Example 1: Non-RFC 9457 Compliant Error (Proprietary Spring Format)

When a REST POST request is sent to the `/users` endpoint with the following request body:

```json
{
  "name": "xxx"
}
```

#### What Happens:

1. **Request Processing**: The request arrives at the `UserController.create()` method
2. **Validation**: Spring validates the request body against the `@Valid` annotation
3. **Business Logic Check**: The controller checks if the name equals "xxx"
4. **Exception Thrown**: When the condition is met, the controller throws a `UserCreationFailedException`:
   ```kotlin
   if(user.name == "xxx") {
       throw UserCreationFailedException()
   }
   ```
5. **Error Response Generation**: Since `UserCreationFailedException` is a plain `RuntimeException` (NOT inheriting from `ErrorResponseException`), Spring Boot's default error handling returns a **proprietary error format**

#### Proprietary Spring Error Response:

Spring Boot returns an error response with the following **non-standard** structure:

```json
{
    "timestamp": "2025-11-11T15:26:49.225+00:00",
    "status": 500,
    "error": "Internal Server Error",
    "trace": "com.example.errorhandling.UserCreationNotAllowedException\n\tat com.example.errorhandling.UserController.create(UserController.kt:22)\n\t...",
    "message": "No message available",
    "path": "/users"
}
```

#### Proprietary Response Fields:

- **timestamp**: ISO 8601 formatted timestamp when the error occurred
- **status**: HTTP status code (500 - Internal Server Error)
- **error**: Human-readable HTTP status description
- **trace**: Full stack trace showing the exception origin and call hierarchy
- **message**: Exception message (shows "No message available" when no custom message is provided)
- **path**: The request URI that caused the error

#### Why Status 500?

Since `UserCreationFailedException` is a custom `RuntimeException` without any specific error handling (like `@ExceptionHandler` or `@ResponseStatus`), Spring Boot treats it as an unexpected internal server error and returns HTTP 500.

#### ❌ Problem with This Approach:

This error format is **proprietary to Spring Boot** and does **NOT comply with RFC 9457**. This means:
- It's not a standard format recognized by other systems
- It lacks standardized fields like `type`, `title`, `detail`, `instance`
- API clients expecting RFC 9457 compliance will not be able to parse it correctly
- It exposes internal stack traces by default (security concern)

### Example 2: RFC 9457 Compliant Error (Standard Problem Details)

Now let's see what happens when we use exceptions that inherit from `ErrorResponseException`.

#### Scenario: Using ErrorResponseException

When a REST POST request is sent to the `/users` endpoint with the following request body:

```json
{
  "name": "yyy"
}
```

The controller throws:
```kotlin
if (user.name == "yyy") {
    throw ErrorResponseException(HttpStatusCode.valueOf(403))
}
```

#### RFC 9457 Compliant Response:

Spring Boot returns a **standard Problem Details** response:

```json
{
  "type": "about:blank",
  "title": "Forbidden",
  "status": 403,
  "instance": "/users"
}
```

#### Standard RFC 9457 Fields:

- **type**: A URI reference that identifies the problem type (defaults to "about:blank")
- **title**: A short, human-readable summary of the problem type
- **status**: The HTTP status code
- **detail**: (optional) A human-readable explanation specific to this occurrence
- **instance**: A URI reference identifying the specific occurrence of the problem

#### Response Headers:

- **Content-Type**: `application/problem+json` - The standard media type defined by RFC 9457 for Problem Details responses

#### ✅ Benefits of This Approach:

- **Standard compliance**: Follows RFC 9457 specification with proper `application/problem+json` content type
- **Interoperability**: Can be parsed by any client expecting Problem Details
- **No stack traces**: Doesn't expose internal implementation details
- **Extensible**: Can add custom properties while maintaining standard fields
- **Better security**: Doesn't leak sensitive information
- **Proper content negotiation**: Clients can request `application/problem+json` explicitly

### Example 3: Custom ErrorResponseException with Specific Status Codes

The project also demonstrates custom exceptions that extend `ErrorResponseException` with specific HTTP status codes.

#### Scenario: Custom 404 Exception

When a REST GET request is sent to the `/users` endpoint with query parameter `name=xxx`:

```bash
GET /users?name=xxx
```

The controller throws a custom exception:
```kotlin
if(name == "xxx") {
    throw UserNotFoundException()
}
```

Where `UserNotFoundException` is defined as:
```kotlin
class UserNotFoundException : ErrorResponseException(HttpStatusCode.valueOf(404))
```

#### RFC 9457 Compliant Response:

Spring Boot returns a **standard Problem Details** response with HTTP 404 status:

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "instance": "/users"
}
```

**Response Headers:**
- `Content-Type: application/problem+json` - This is the standard media type for RFC 9457 Problem Details

This demonstrates how custom exceptions can be created with specific HTTP status codes while maintaining RFC 9457 compliance.

### Example 4: Automatic Validation Error Handling

One of the key benefits of using `ResponseEntityExceptionHandler` is that it **automatically handles validation errors** and converts them to RFC 9457 compliant responses. You don't need to write any custom code for validation error handling.

#### Scenario 1: Request Body Validation Failure (POST)

When a REST POST request is sent to the `/users` endpoint with an empty or null name:

```json
{
  "name": ""
}
```

The `@Valid` annotation on the request body triggers Spring's validation:

```kotlin
@PostMapping
fun create(@RequestBody @Valid user: User) : ResponseEntity<Void>
```

Where the `User` data class has validation constraints:

```kotlin
data class User(@field:NotNull val name:String?)
```

#### RFC 9457 Compliant Validation Error Response:

Spring Boot automatically returns a **standard Problem Details** response with HTTP 400:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Invalid request content.",
  "instance": "/users"
}
```

**Response Headers:**
- `Content-Type: application/problem+json`

#### Scenario 2: Query Parameter Validation Failure (GET)

When a REST GET request is sent to the `/users` endpoint with a missing or null name parameter:

```bash
GET /users?name=
```

The `@NotNull` annotation on the query parameter triggers validation:

```kotlin
@GetMapping
@Validated
fun find(@NotNull @RequestParam name:String?) : User
```

#### RFC 9457 Compliant Validation Error Response:

Spring Boot automatically returns a **standard Problem Details** response with HTTP 400:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failure",
  "instance": "/users"
}
```

**Response Headers:**
- `Content-Type: application/problem+json`

#### ✅ Key Benefits:

- **Automatic RFC 9457 compliance**: Validation errors are automatically formatted as Problem Details
- **No custom code required**: `ResponseEntityExceptionHandler` handles all validation errors out-of-the-box
- **Consistent error format**: Both request body validation and query parameter validation return the same RFC 9457 format
- **Proper HTTP status**: Returns HTTP 400 (Bad Request) as per REST best practices
- **Informative detail field**: Includes human-readable error descriptions ("Invalid request content." or "Validation failure")

This demonstrates that `ResponseEntityExceptionHandler` provides comprehensive error handling, not just for custom exceptions, but also for framework-level validation errors.

#### Customizing Validation Error Responses

**Important:** Validation errors are **already RFC 9457 compliant** without any customization. `ResponseEntityExceptionHandler` automatically converts validation failures into proper Problem Details responses. The customization shown below is **optional** and adds field-specific error information to make the responses more helpful for API clients.

While the automatic RFC 9457 compliance is sufficient for most use cases, you can **enhance the error responses** to include additional information. This is done by overriding the `handleExceptionInternal` method in your `@ControllerAdvice`.

The project includes a customized error handler that adds field-specific validation errors to the response:

```kotlin
@RestControllerAdvice
class TestGlobalErrorAdvice : ResponseEntityExceptionHandler() {
    override fun handleExceptionInternal(
        ex: Exception,
        body: Any?,
        headers: HttpHeaders,
        statusCode: HttpStatusCode,
        request: WebRequest
    ): ResponseEntity<in Any>? {
        if(ex is MethodArgumentNotValidException || ex is HandlerMethodValidationException) {
            var pd : ProblemDetail? = null
            if(ex is MethodArgumentNotValidException) {
                pd = ex.body
            } else if (ex is HandlerMethodValidationException){
                pd = ex.body
            }
            val validationErrors = mutableMapOf<String, String>()
            if (ex is MethodArgumentNotValidException) {
                ex.bindingResult.fieldErrors.forEach {
                    validationErrors[it.field] = it.defaultMessage!!
                }
            } else if (ex is HandlerMethodValidationException) {
                ex.parameterValidationResults.forEach { validationResult ->
                    validationResult.resolvableErrors.forEach { error ->
                        validationErrors[validationResult.methodParameter.parameterName
                            ?: validationResult.methodParameter.parameterIndex.toString()] = error.defaultMessage!!
                    }
                }
            }
            pd!!.setProperty("validationErrors", validationErrors)
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request)
    }
}
```

**What This Does:**

1. **Intercepts validation exceptions**: Catches `MethodArgumentNotValidException` (for @Valid on request bodies) and `HandlerMethodValidationException` (for @NotNull on parameters)
2. **Extracts field errors**: Loops through all validation errors and extracts the field names and error messages
3. **Adds custom property**: Uses `setProperty("validationErrors", ...)` to add a custom field to the **already RFC 9457 compliant** Problem Details response
4. **Maintains RFC 9457 compliance**: The custom property is added as an extension, keeping the standard fields intact

**Note:** Without this customization, validation errors are still returned in RFC 9457 format with the standard fields (`type`, `title`, `status`, `detail`, `instance`). This override simply enhances the response with field-specific error details.

**Enhanced Validation Error Responses:**

With this customization, validation errors now include detailed field-level error information:

**For POST /users with empty name:**
```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Invalid request content.",
  "instance": "/users",
  "validationErrors": {
    "name": "must not be blank"
  }
}
```

**For GET /users?name= with missing parameter:**
```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failure",
  "instance": "/users",
  "validationErrors": {
    "name": "must not be blank"
  }
}
```

**Benefits of This Optional Customization:**

- **Field-specific errors**: Clients can identify exactly which fields failed validation and why
- **RFC 9457 extensibility**: Custom properties can be added without breaking the standard
- **Better developer experience**: Frontend developers can easily map errors to form fields
- **Maintains consistency**: Both request body and query parameter validation errors use the same enhanced format

**Without customization**, validation errors would still be RFC 9457 compliant, but would not include the `validationErrors` field:
```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Invalid request content.",
  "instance": "/users"
}
```

### Example 5: Localizing Error Responses

Spring Boot provides built-in support for **internationalizing (i18n) error responses** using `messages.properties` files. This allows you to customize the `type`, `title`, and `detail` fields of RFC 9457 Problem Details responses based on the client's locale.

#### Configuration

The project includes localization files in `src/main/resources/`:

**messages.properties** (Custom type URIs):
```properties
problemDetail.type.com.example.errorhandling.UserNotFoundException=http://www.example.com/users/user-not-found
problemDetail.type.org.springframework.web.ErrorResponseException=http://www.example.com/users/unknown-error
problemDetail.type.org.springframework.web.bind.MethodArgumentNotValidException=http://www.example.com/users/validation-failure
problemDetail.type.org.springframework.web.method.annotation.HandlerMethodValidationException=http://www.example.com/users/validation-failure
```

**messages_en.properties** (English messages):
```properties
problemDetail.title.org.springframework.web.ErrorResponseException=Unknown Error
problemDetail.org.springframework.web.ErrorResponseException=Unknown error occurred

problemDetail.title.com.example.errorhandling.UserNotFoundException=User Not Found
problemDetail.com.example.errorhandling.UserNotFoundException=Specified user not found in the system

problemDetail.title.org.springframework.web.bind.MethodArgumentNotValidException=Validation Error
problemDetail.org.springframework.web.bind.MethodArgumentNotValidException=The provided data is invalid. Please check your input and try again.

problemDetail.title.org.springframework.web.method.annotation.HandlerMethodValidationException=Validation Error
problemDetail.org.springframework.web.method.annotation.HandlerMethodValidationException=The provided data is invalid. Please check your input and try again.
```

**messages_tr.properties** (Turkish messages):
```properties
problemDetail.title.org.springframework.web.ErrorResponseException=Bilinmeyen Hata
problemDetail.org.springframework.web.ErrorResponseException=Bilinmeyen bir hata oldu

problemDetail.title.com.example.errorhandling.UserNotFoundException=Kullanıcı Bulunamadı
problemDetail.com.example.errorhandling.UserNotFoundException=Belirtilen kullanıcı sistemde bulunamadı

problemDetail.title.org.springframework.web.bind.MethodArgumentNotValidException=Validasyon Hatası
problemDetail.org.springframework.web.bind.MethodArgumentNotValidException=Gönderilen veri hatalı, kontrol edip tekrar gönderin

problemDetail.title.org.springframework.web.method.annotation.HandlerMethodValidationException=Validasyon Hatası
problemDetail.org.springframework.web.method.annotation.HandlerMethodValidationException=Gönderilen veri hatalı, kontrol edip tekrar gönderin
```

#### Property Naming Convention

Spring uses the following naming convention for Problem Details localization:

- **`problemDetail.type.<ExceptionClassName>`**: Custom type URI for the error
- **`problemDetail.title.<ExceptionClassName>`**: Localized title for the error
- **`problemDetail.<ExceptionClassName>`**: Localized detail message for the error

Replace `<ExceptionClassName>` with the fully qualified class name of the exception.

#### Localized Response Examples

**English Response** (Header: `Accept-Language: en`):

When sending a request with `Accept-Language: en`, the response will use English messages:

```json
{
  "type": "http://www.example.com/users/user-not-found",
  "title": "User Not Found",
  "status": 404,
  "detail": "Specified user not found in the system",
  "instance": "/users"
}
```

**Turkish Response** (Header: `Accept-Language: tr`):

When sending a request with `Accept-Language: tr`, the response will use Turkish messages:

```json
{
  "type": "http://www.example.com/users/user-not-found",
  "title": "Kullanıcı Bulunamadı",
  "status": 404,
  "detail": "Belirtilen kullanıcı sistemde bulunamadı",
  "instance": "/users"
}
```

**Validation Error - English**:

```json
{
  "type": "http://www.example.com/users/validation-failure",
  "title": "Validation Error",
  "status": 400,
  "detail": "The provided data is invalid. Please check your input and try again.",
  "instance": "/users",
  "validationErrors": {
    "name": "must not be blank"
  }
}
```

**Validation Error - Turkish**:

```json
{
  "type": "http://www.example.com/users/validation-failure",
  "title": "Validasyon Hatası",
  "status": 400,
  "detail": "Gönderilen veri hatalı, kontrol edip tekrar gönderin",
  "instance": "/users",
  "validationErrors": {
    "name": "must not be blank"
  }
}
```

#### ✅ Key Benefits of Localization:

- **International audience support**: Provide error messages in users' native languages
- **Custom type URIs**: Replace generic "about:blank" with meaningful, domain-specific URIs
- **Better user experience**: Users understand errors in their preferred language
- **RFC 9457 compliance maintained**: Localization works seamlessly with the standard
- **No code changes required**: All customization is done through properties files
- **Standard Spring i18n**: Uses Spring's built-in internationalization mechanism with `Accept-Language` header

#### How to Test Localization

Add the `Accept-Language` header to your requests:

**English:**
```bash
curl -X GET "http://localhost:8080/users?name=xxx" \
  -H "Accept-Language: en"
```

**Turkish:**
```bash
curl -X GET "http://localhost:8080/users?name=xxx" \
  -H "Accept-Language: tr"
```

**Note:** If no `Accept-Language` header is provided, Spring will use the default locale or the base `messages.properties` file.

## API Endpoints

### POST /users
Creates a new user.

**Request Body:**
```json
{
  "name": "string (required)"
}
```

**Behavior:**
- Returns HTTP 201 (Created) on success
- Throws `UserCreationFailedException` (plain RuntimeException) if name is "xxx" → **Proprietary Spring error format with HTTP 500**
- Throws `ErrorResponseException` with HTTP 403 if name is "yyy" → **RFC 9457 compliant format**
- Returns HTTP 400 (Bad Request) if validation fails (null or missing name)

### GET /users?name={name}
Finds a user by name.

**Query Parameters:**
- `name` (required): The user name to search for

**Behavior:**
- Returns the user if found
- Throws `UserNotFoundException` (extends ErrorResponseException) if name is "xxx" → **RFC 9457 compliant with HTTP 404**
- Throws `ErrorResponseException` with HTTP 451 if name is "yyy" → **RFC 9457 compliant format**
- Returns HTTP 400 (Bad Request) if name parameter is null or missing

## Project Components

### Global Error Handler

The project includes a `@RestControllerAdvice` that extends `ResponseEntityExceptionHandler` with custom validation error handling:

```kotlin
@RestControllerAdvice
class TestGlobalErrorAdvice : ResponseEntityExceptionHandler() {
    override fun handleExceptionInternal(
        ex: Exception,
        body: Any?,
        headers: HttpHeaders,
        statusCode: HttpStatusCode,
        request: WebRequest
    ): ResponseEntity<in Any>? {
        // Custom logic to add validation errors to Problem Details
        // ... (see Example 4 for full implementation)
        return super.handleExceptionInternal(ex, body, headers, statusCode, request)
    }
}
```

**This component is essential** for RFC 9457 compliance. It enables Spring Boot to:
1. Recognize exceptions implementing the `ErrorResponse` interface
2. Convert them into RFC 9457 compliant Problem Details responses
3. **Automatically handle validation errors** (@Valid, @NotNull, @Validated) and convert them to RFC 9457 format - no customization required
4. **Optionally add custom properties** to validation error responses (e.g., field-specific error messages via `handleExceptionInternal` override)
5. Handle other Spring framework exceptions in a standard way

### Custom Exceptions

The project defines three custom exception types to demonstrate different approaches:

#### Non-RFC 9457 Compliant:
- **UserCreationFailedException**: Extends `RuntimeException` → Returns proprietary Spring error format

#### RFC 9457 Compliant:
- **UserNotFoundException**: Extends `ErrorResponseException(HttpStatusCode.valueOf(404))` → Returns standard Problem Details with HTTP 404

**Note:** Both approaches require the `ResponseEntityExceptionHandler` to be present, but only exceptions inheriting from `ErrorResponseException` will produce RFC 9457 compliant responses.

## Running the Application

```bash
./gradlew bootRun
```

The application will start on `http://localhost:8080`

## Testing the Error Handling

### Test 1: Trigger Non-RFC 9457 Compliant Error (Proprietary Format)

```bash
curl -X POST http://localhost:8080/users \
  -H "Content-Type: application/json" \
  -d '{"name":"xxx"}'
```

**Expected Response:** HTTP 500 with proprietary Spring error format (includes timestamp, error, trace, message, path)

### Test 2: Trigger RFC 9457 Compliant Error (HTTP 403)

```bash
curl -X POST http://localhost:8080/users \
  -H "Content-Type: application/json" \
  -d '{"name":"yyy"}'
```

**Expected Response:** HTTP 403 Forbidden with RFC 9457 Problem Details format:

**Response Headers:**
```
Content-Type: application/problem+json
```

**Response Body:**
```json
{
  "type": "about:blank",
  "title": "Forbidden",
  "status": 403,
  "instance": "/users"
}
```

### Test 3: Trigger RFC 9457 Compliant Error (HTTP 404)

```bash
curl -X GET "http://localhost:8080/users?name=xxx"
```

**Expected Response:** HTTP 404 Not Found with RFC 9457 Problem Details format:

**Response Headers:**
```
Content-Type: application/problem+json
```

**Response Body:**
```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "instance": "/users"
}
```

This demonstrates a custom exception (`UserNotFoundException`) that extends `ErrorResponseException` with HTTP 404 status.

### Test 4: Trigger RFC 9457 Compliant Error (HTTP 451)

```bash
curl -X GET "http://localhost:8080/users?name=yyy"
```

**Expected Response:** HTTP 451 Unavailable For Legal Reasons with RFC 9457 Problem Details format:

**Response Headers:**
```
Content-Type: application/problem+json
```

**Response Body:**
```json
{
  "type": "about:blank",
  "title": "Unavailable For Legal Reasons",
  "status": 451,
  "instance": "/users"
}
```

### Test 5: Trigger Validation Error (POST Request Body)

```bash
curl -X POST http://localhost:8080/users \
  -H "Content-Type: application/json" \
  -d '{"name":""}'
```

**Expected Response:** HTTP 400 Bad Request with RFC 9457 Problem Details format:

**Response Headers:**
```
Content-Type: application/problem+json
```

**Response Body:**
```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Invalid request content.",
  "instance": "/users",
  "validationErrors": {
    "name": "must not be blank"
  }
}
```

This demonstrates automatic validation error handling by `ResponseEntityExceptionHandler` for request body validation failures, with custom field-level error details added by the overridden `handleExceptionInternal` method.

### Test 6: Trigger Validation Error (GET Query Parameter)

```bash
curl -X GET "http://localhost:8080/users?name="
```

**Expected Response:** HTTP 400 Bad Request with RFC 9457 Problem Details format:

**Response Headers:**
```
Content-Type: application/problem+json
```

**Response Body:**
```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failure",
  "instance": "/users",
  "validationErrors": {
    "name": "must not be blank"
  }
}
```

This demonstrates automatic validation error handling by `ResponseEntityExceptionHandler` for query parameter validation failures, with custom field-level error details added by the overridden `handleExceptionInternal` method.

### Test 7: Localized Error Response (English)

```bash
curl -X GET "http://localhost:8080/users?name=xxx" \
  -H "Accept-Language: en"
```

**Expected Response:** HTTP 404 Not Found with localized English messages:

**Response Headers:**
```
Content-Type: application/problem+json
```

**Response Body:**
```json
{
  "type": "http://www.example.com/users/user-not-found",
  "title": "User Not Found",
  "status": 404,
  "detail": "Specified user not found in the system",
  "instance": "/users"
}
```

This demonstrates localized error responses using `messages_en.properties`.

### Test 8: Localized Error Response (Turkish)

```bash
curl -X GET "http://localhost:8080/users?name=xxx" \
  -H "Accept-Language: tr"
```

**Expected Response:** HTTP 404 Not Found with localized Turkish messages:

**Response Headers:**
```
Content-Type: application/problem+json
```

**Response Body:**
```json
{
  "type": "http://www.example.com/users/user-not-found",
  "title": "Kullanıcı Bulunamadı",
  "status": 404,
  "detail": "Belirtilen kullanıcı sistemde bulunamadı",
  "instance": "/users"
}
```

This demonstrates localized error responses using `messages_tr.properties`, showing how the same error returns different messages based on the `Accept-Language` header.

## Key Takeaways

1. **ResponseEntityExceptionHandler is mandatory**: You MUST create a `@ControllerAdvice` extending `ResponseEntityExceptionHandler` for RFC 9457 compliant error responses to work
2. **Always use ErrorResponseException** (or exceptions that extend it) for REST API error handling to ensure RFC 9457 compliance
3. **Plain RuntimeExceptions** result in proprietary Spring error formats that are not standards-compliant
4. **RFC 9457 responses use `application/problem+json` content type**: This is the standard media type for Problem Details, enabling proper content negotiation
5. **Validation errors are automatically RFC 9457 compliant**: `ResponseEntityExceptionHandler` converts all Spring validation errors (@Valid, @NotNull, etc.) into RFC 9457 compliant responses automatically, without any custom code required
   - Can be optionally enhanced by overriding `handleExceptionInternal` to add field-specific error details
6. **Error responses can be localized**: Use `messages.properties` files to customize `type`, `title`, and `detail` fields based on the client's `Accept-Language` header
7. **RFC 9457 compliance** improves API interoperability and security by providing a standard error format
8. **Custom status codes** can be easily set by extending `ErrorResponseException` with specific HTTP status codes
9. **Problem Details format** is cleaner, more secure, and better for production use (no stack traces exposed)

## Implementation Steps for RFC 9457 Compliance

To implement RFC 9457 compliant error handling in your Spring Boot application:

### Step 1: Create a ControllerAdvice

```kotlin
@RestControllerAdvice
class GlobalErrorAdvice : ResponseEntityExceptionHandler() {
}
```

This is **mandatory** - without this class, RFC 9457 compliance will not work.

### Step 2: Create Custom Exceptions

Extend `ErrorResponseException` with appropriate status codes:

```kotlin
class UserNotFoundException : ErrorResponseException(HttpStatusCode.valueOf(404))
class UserCreationNotAllowedException : ErrorResponseException(HttpStatusCode.valueOf(403))
```

### Step 3: Throw These Exceptions in Your Controllers

```kotlin
@RestController
class UserController {
    @GetMapping("/users/{id}")
    fun getUser(@PathVariable id: Long): User {
        return userRepository.findById(id)
            ?: throw UserNotFoundException()
    }
}
```

### Step 4 (Optional): Enhance Validation Error Responses with Field-Level Details

**Note:** This step is completely optional. Validation errors are already RFC 9457 compliant without this customization. This enhancement adds field-specific error details to make the responses more helpful for API clients.

Override `handleExceptionInternal` to add field-specific validation errors:

```kotlin
@RestControllerAdvice
class GlobalErrorAdvice : ResponseEntityExceptionHandler() {
    override fun handleExceptionInternal(
        ex: Exception,
        body: Any?,
        headers: HttpHeaders,
        statusCode: HttpStatusCode,
        request: WebRequest
    ): ResponseEntity<in Any>? {
        if(ex is MethodArgumentNotValidException || ex is HandlerMethodValidationException) {
            var pd : ProblemDetail? = null
            if(ex is MethodArgumentNotValidException) {
                pd = ex.body
            } else if (ex is HandlerMethodValidationException){
                pd = ex.body
            }
            val validationErrors = mutableMapOf<String, String>()
            if (ex is MethodArgumentNotValidException) {
                ex.bindingResult.fieldErrors.forEach {
                    validationErrors[it.field] = it.defaultMessage!!
                }
            } else if (ex is HandlerMethodValidationException) {
                ex.parameterValidationResults.forEach { validationResult ->
                    validationResult.resolvableErrors.forEach { error ->
                        validationErrors[validationResult.methodParameter.parameterName
                            ?: validationResult.methodParameter.parameterIndex.toString()] = error.defaultMessage!!
                    }
                }
            }
            pd!!.setProperty("validationErrors", validationErrors)
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request)
    }
}
```

This adds a `validationErrors` field to the already RFC 9457 compliant Problem Details response, providing field-specific error messages. Without this customization, validation errors are still RFC 9457 compliant but won't include field-level details.

### Step 5 (Optional): Localize Error Responses

Create `messages.properties` files to support multiple languages:

**src/main/resources/messages.properties** (Custom type URIs):
```properties
problemDetail.type.com.example.errorhandling.UserNotFoundException=http://www.example.com/users/user-not-found
problemDetail.type.org.springframework.web.ErrorResponseException=http://www.example.com/users/unknown-error
```

**src/main/resources/messages_en.properties** (English):
```properties
problemDetail.title.com.example.errorhandling.UserNotFoundException=User Not Found
problemDetail.com.example.errorhandling.UserNotFoundException=The requested user could not be found in the system
```

**src/main/resources/messages_fr.properties** (French):
```properties
problemDetail.title.com.example.errorhandling.UserNotFoundException=Utilisateur non trouvé
problemDetail.com.example.errorhandling.UserNotFoundException=L'utilisateur demandé est introuvable dans le système
```

Spring will automatically use the appropriate messages based on the `Accept-Language` header in the request.

## Production Considerations

For production deployments:

1. **Always create a ControllerAdvice extending ResponseEntityExceptionHandler** - this is mandatory for RFC 9457
2. **Always use RFC 9457 compliant exceptions** (extend `ErrorResponseException`)
3. **Optionally override handleExceptionInternal for validation errors** - adds field-specific error messages to help clients identify validation issues (validation errors are RFC 9457 compliant even without this)
4. **Implement localization with messages.properties** - provide error messages in multiple languages for international users
5. Disable stack traces: `server.error.include-stacktrace=never` in `application.properties`
6. Implement custom `@ExceptionHandler` methods to add meaningful `detail` fields to Problem Details responses
7. Use specific HTTP status codes (400, 403, 404, 409, etc.) instead of generic 500 errors
8. Add custom properties to Problem Details for domain-specific error information while maintaining RFC 9457 compliance
9. Use meaningful domain-specific URIs in the `type` field instead of "about:blank"

