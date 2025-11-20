# Invoice Payment System - Spring Boot Application

## Overview

Spring Boot REST API application for invoice payment processing, converted from COBOL. Uses Spring JDBC for database operations with handler/dao/controller architecture.

## Architecture

### Package Structure

```
com.invoice.payment
├── controller/          # REST API endpoints
│   ├── InvoiceController
│   ├── PaymentController
│   └── EsrdController
├── handler/            # Business logic layer
│   ├── InvoiceProcessingHandler
│   ├── PaymentValidationHandler
│   ├── TaxCalculationHandler
│   └── EsrdPaymentHandler
├── dao/                # Data access layer (Spring JDBC)
│   ├── InvoiceDao
│   └── PaymentDao
└── model/              # Data models
    ├── InvoiceRecord
    ├── PaymentRecord
    ├── EsrdPaymentData
    └── ProcessingResult
```

## Technology Stack

- **Spring Boot 2.7.14**
- **Spring JDBC** (no JPA/Hibernate)
- **Spring Web** for REST APIs
- **DB2 JDBC Driver**
- **Lombok** for reducing boilerplate
- **Java 11**

## Prerequisites

- Java 11 or higher
- Maven 3.6+
- DB2 database with INVOICE and PAYMENT tables

## Database Schema

```sql
CREATE TABLE INVOICE (
    CUSTOMER_NBR CHAR(10) NOT NULL,
    INVOICE_NBR CHAR(20) NOT NULL,
    INVOICE_DATE DATE NOT NULL,
    INVOICE_AMT DECIMAL(11,2) NOT NULL,
    INVOICE_DUE_AMT DECIMAL(11,2) NOT NULL,
    PRIMARY KEY (CUSTOMER_NBR, INVOICE_NBR)
);

CREATE TABLE PAYMENT (
    CUSTOMER_NBR CHAR(10) NOT NULL,
    INVOICE_NBR CHAR(20) NOT NULL,
    INVOICE_AMT DECIMAL(11,2) NOT NULL,
    INVOICE_DUE_AMT DECIMAL(11,2) NOT NULL,
    INVOICE_DATE DATE NOT NULL,
    PAYMENT_AMT DECIMAL(11,2) NOT NULL,
    PAYMENT_DATE DATE NOT NULL,
    BANK_NAME VARCHAR(10),
    PRIMARY KEY (CUSTOMER_NBR, INVOICE_NBR)
);
```

## Configuration

Edit `src/main/resources/application.properties`:

```properties
# Database Configuration
spring.datasource.url=jdbc:db2://localhost:50000/INVOICEDB
spring.datasource.username=db2admin
spring.datasource.password=changeme

# Server Configuration
server.port=8080

# Tax Configuration
tax.vat.rate=0.20
```

## Building and Running

### Build

```bash
mvn clean package
```

### Run

```bash
mvn spring-boot:run
```

Or run the JAR:

```bash
java -jar target/invoice-payment-springboot-1.0.0.jar
```

The application will start on `http://localhost:8080`

## REST API Endpoints

### Invoice Processing

#### Process Invoice
```http
POST /api/invoices/process
Content-Type: application/json

{
  "customerNumber": "CUST001",
  "invoiceNumber": "INV001",
  "invoiceAmount": 1000.00,
  "invoiceDueAmount": 500.00,
  "invoiceDate": "2023-01-15",
  "paymentAmount": 500.00,
  "paymentDate": "2023-01-15"
}
```

Response:
```json
{
  "success": true,
  "message": "Invoice processed successfully",
  "recordsProcessed": 1,
  "recordsWithErrors": 0,
  "paymentsProcessed": 1,
  "taxCalculationsCompleted": 1
}
```

#### Load Invoice Array
```http
GET /api/invoices/load-array
```

#### Health Check
```http
GET /api/invoices/health
```

### Payment Management

#### Create Payment
```http
POST /api/payments
Content-Type: application/json

{
  "customerNumber": "CUST001",
  "invoiceNumber": "INV001",
  "invoiceAmount": 1000.00,
  "invoiceDueAmount": 500.00,
  "invoiceDate": "2023-01-15",
  "paymentAmount": 500.00,
  "paymentDate": "2023-01-15",
  "bankName": "BANK001"
}
```

#### Get Payment
```http
GET /api/payments/{customerNumber}/{invoiceNumber}
```

### ESRD Payment Calculation

#### Calculate ESRD Payment
```http
POST /api/esrd/calculate
Content-Type: application/json

{
  "claimId": "CLAIM001",
  "serviceDate": "2021-06-15",
  "patientAge": 25,
  "bodySurfaceArea": 1.75,
  "bodyMassIndex": 25.0,
  "hasComorbidConditions": false,
  "cbsaCode": "12345",
  "cbsaWageIndex": 1.0
}
```

Response:
```json
{
  "success": true,
  "paymentAmount": 240.00,
  "errorMessage": null
}
```

## Business Rules

### Payment Validation
- Maximum payment amount: 999,999,999.99
- Payment date must be on or before invoice date
- Only positive payment amounts processed
- Invoice number: alphanumeric, max 20 characters

### Database Operations
- Upsert pattern: DELETE then INSERT
- Retry mechanism: 3 attempts, 30 sec delay
- Deadlock handling (SQLCODE -911, -913)

### Tax Calculation
- Default VAT rate: 20% (configurable)
- Triggered after successful payment persistence

### ESRD Payment Calculation
- Age adjustments (6 brackets)
- BSA adjustments (3 ranges)
- BMI adjustments (3 ranges)
- Comorbidity adjustments (1.150x)
- Wage index calculations (57.6% labor, 42.4% non-labor)

## Testing

```bash
# Run all tests
mvn test

# Run with coverage
mvn test jacoco:report
```

## Logging

Logs are written to:
- Console (INFO level)
- `logs/invoice-payment-system.log` (DEBUG level for com.invoice.payment)

Configure logging in `application.properties`:
```properties
logging.level.com.invoice.payment=DEBUG
```

## Example Usage with cURL

### Process an Invoice
```bash
curl -X POST http://localhost:8080/api/invoices/process \
  -H "Content-Type: application/json" \
  -d '{
    "customerNumber": "CUST001",
    "invoiceNumber": "INV001",
    "invoiceAmount": 1000.00,
    "invoiceDueAmount": 500.00,
    "invoiceDate": "2023-01-15",
    "paymentAmount": 500.00,
    "paymentDate": "2023-01-15"
  }'
```

### Get Payment
```bash
curl http://localhost:8080/api/payments/CUST001/INV001
```

### Calculate ESRD Payment
```bash
curl -X POST http://localhost:8080/api/esrd/calculate \
  -H "Content-Type: application/json" \
  -d '{
    "claimId": "CLAIM001",
    "serviceDate": "2021-06-15",
    "patientAge": 25,
    "bodySurfaceArea": 1.75,
    "bodyMassIndex": 25.0,
    "hasComorbidConditions": false,
    "cbsaCode": "12345",
    "cbsaWageIndex": 1.0
  }'
```

## Key Features

✅ RESTful API architecture
✅ Spring JDBC for database operations
✅ Handler/DAO/Controller separation
✅ Comprehensive validation
✅ Retry logic for database deadlocks
✅ Tax calculation integration
✅ ESRD payment calculations
✅ Configurable via application.properties
✅ Comprehensive logging

## Differences from Original Java Version

1. **REST API**: Exposes functionality via HTTP endpoints instead of command-line
2. **Spring JDBC**: Uses Spring's JdbcTemplate instead of raw JDBC
3. **Dependency Injection**: Spring manages all dependencies
4. **Configuration**: Externalized configuration via application.properties
5. **Package Structure**: Organized into handler/dao/controller packages

## Production Deployment

1. Configure database connection in application.properties
2. Set appropriate logging levels
3. Configure connection pool settings
4. Build: `mvn clean package`
5. Deploy JAR to server
6. Run: `java -jar invoice-payment-springboot-1.0.0.jar`

## Monitoring

- Health endpoint: `GET /api/invoices/health`
- Application logs: `logs/invoice-payment-system.log`
- Spring Boot Actuator (can be added for advanced monitoring)

## Version

**1.0.0** - Initial Spring Boot conversion from COBOL system
