# Invoice Payment System - Java Implementation

## Overview

This is a complete Java conversion of the COBOL-based invoice payment processing system. The system validates incoming invoice records, reconciles them against existing database records, routes them to categorized output files based on date criteria, processes payments through database upserts with retry logic, and calculates tax via an integrated module.

## Features

- **Payment Validation**: Comprehensive validation of invoice and payment data including amount limits, date validation, and format checking
- **Database Operations**: Robust payment persistence with automatic retry logic for deadlock handling
- **Tax Calculation**: Integrated tax calculation with configurable VAT rates
- **ESRD Payment Calculation**: Advanced ESRD payment calculations with age, BSA, BMI, and comorbidity adjustments
- **File Processing**: Batch processing of invoice files with automatic routing based on date criteria
- **Error Handling**: Comprehensive error handling with detailed logging and error file generation
- **Audit Trail**: Complete audit trail for all payment changes and processing activities

## System Architecture

### Core Components

1. **Model Classes** (`com.invoice.payment.model`)
   - `InvoiceRecord`: Invoice data structure
   - `PaymentRecord`: Payment data structure with bank information
   - `EsrdPaymentData`: ESRD-specific payment calculation data

2. **Validator** (`com.invoice.payment.validator`)
   - `PaymentValidator`: Validates invoice and payment data against business rules

3. **Repository** (`com.invoice.payment.repository`)
   - `PaymentRepository`: Database operations with retry logic for deadlock handling

4. **Calculators** (`com.invoice.payment.calculator`)
   - `TaxCalculator`: Tax calculation with configurable VAT rates
   - `EsrdPaymentCalculator`: ESRD payment calculations with multiple adjustment factors

5. **Processor** (`com.invoice.payment.processor`)
   - `InvoiceProcessor`: Main orchestration class for invoice processing workflow

## Business Rules

### Payment Validation Rules

- **Maximum Payment Amount**: 999,999,999.99
- **Payment Date**: Must be on or before invoice date
- **Positive Amount**: Only payments with amount > 0 are processed
- **Invoice Number Format**: Must contain only alphanumeric characters (max 20 chars)
- **Date Format**: YYYY-MM-DD format required

### Database Operations

- **Upsert Pattern**: DELETE existing record, then INSERT new record
- **Retry Mechanism**: 
  - Up to 3 retry attempts on database deadlock (SQLCODE -911)
  - Up to 3 retry attempts on rollback (SQLCODE -913)
  - 30-second delay between retry attempts
  - All retry attempts are logged

### ESRD Payment Calculations

#### Age Adjustments
- Under 18: 1.235x multiplier
- 18-44: 1.000x multiplier
- 45-59: 0.989x multiplier
- 60-69: 0.972x multiplier
- 70-79: 0.950x multiplier
- 80+: 0.925x multiplier

#### Body Surface Area (BSA) Adjustments
- BSA < 1.50: 0.950x multiplier
- BSA 1.50-2.00: 1.000x multiplier
- BSA > 2.00: 1.050x multiplier

#### Body Mass Index (BMI) Adjustments
- BMI < 18.5: 0.975x multiplier
- BMI 18.5-30.0: 1.000x multiplier
- BMI > 30.0: 1.025x multiplier

#### Comorbid Conditions
- Has comorbidities: 1.150x multiplier
- No comorbidities: 1.000x multiplier

#### Wage Index Calculation
- Labor amount = Base rate × Labor share (57.6%) × CBSA wage index
- Non-labor amount = Base rate × Non-labor share (42.4%)
- Final payment = Labor amount + Non-labor amount

## Prerequisites

- Java 11 or higher
- Maven 3.6 or higher
- DB2 database (or compatible JDBC database)
- Database with INVOICE and PAYMENT tables

## Database Schema

### INVOICE Table
```sql
CREATE TABLE INVOICE (
    CUSTOMER_NBR CHAR(10) NOT NULL,
    INVOICE_NBR CHAR(20) NOT NULL,
    INVOICE_DATE DATE NOT NULL,
    INVOICE_AMT DECIMAL(11,2) NOT NULL,
    INVOICE_DUE_AMT DECIMAL(11,2) NOT NULL,
    PRIMARY KEY (CUSTOMER_NBR, INVOICE_NBR)
);
```

### PAYMENT Table
```sql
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

## Building the Project

```bash
# Clone or extract the project
cd invoice-payment-system

# Build the project
mvn clean package

# Run tests
mvn test
```

## Configuration

Edit `src/main/resources/application.properties` to configure:

```properties
# Database Configuration
db.url=jdbc:db2://localhost:50000/INVOICEDB
db.user=db2admin
db.password=changeme

# File Paths
input.file=data/invoice_input.dat
error.file=data/invoice_error.dat
current.file=data/invoice_current.dat
older.file=data/invoice_older.dat
future.file=data/invoice_future.dat
tax.file=data/invoice_tax.dat

# Processing Configuration
max.invoice.array.size=3000
max.payment.amount=999999999.99

# Retry Configuration
deadlock.retry.attempts=3
deadlock.retry.delay.seconds=30

# Tax Configuration
default.vat.rate=0.20
```

## Running the Application

### Command Line

```bash
java -jar target/invoice-payment-system-1.0.0.jar \
  <inputFile> \
  <errorFile> \
  <currentFile> \
  <olderFile> \
  <futureFile> \
  <taxFile> \
  <dbUrl> \
  <dbUser> \
  <dbPassword>
```

### Example

```bash
java -jar target/invoice-payment-system-1.0.0.jar \
  data/invoice_input.dat \
  data/invoice_error.dat \
  data/invoice_current.dat \
  data/invoice_older.dat \
  data/invoice_future.dat \
  data/invoice_tax.dat \
  "jdbc:db2://localhost:50000/INVOICEDB" \
  db2admin \
  changeme
```

## Input File Format

CSV format with 7 fields:
```
CUSTOMER_NBR,INVOICE_NBR,INVOICE_AMT,INVOICE_DUE_AMT,INVOICE_DATE,PAYMENT_AMT,PAYMENT_DATE
```

Example:
```
CUST001,INV001,1000.00,500.00,2023-01-15,500.00,2023-01-15
CUST002,INV002,2500.00,1000.00,2023-01-16,1000.00,2023-01-16
```

## Output Files

1. **Error File** (`invoice_error.dat`): Records that failed validation with error messages
2. **Current File** (`invoice_current.dat`): Invoices with date equal to today
3. **Older File** (`invoice_older.dat`): Invoices with date before today
4. **Future File** (`invoice_future.dat`): Invoices with date after today
5. **Tax File** (`invoice_tax.dat`): Successful payments with calculated tax amounts

## Logging

Logs are written to:
- `logs/invoice-payment-system.log`: All log messages
- `logs/invoice-payment-system-error.log`: Error messages only

Log levels can be configured in `src/main/resources/logback.xml`.

## Testing

The project includes comprehensive unit tests for all components:

```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=PaymentValidatorTest

# Run with coverage
mvn test jacoco:report
```

### Test Coverage

- **PaymentValidatorTest**: 12 tests covering all validation rules
- **TaxCalculatorTest**: 7 tests covering tax calculation scenarios
- **EsrdPaymentCalculatorTest**: 13 tests covering ESRD payment calculations

All 32 tests pass successfully.

## Error Handling

The system provides comprehensive error handling:

1. **Validation Errors**: Detailed error messages for each validation failure
2. **Database Errors**: Automatic retry for deadlocks, detailed logging for other errors
3. **Processing Errors**: All errors logged with context, written to error file
4. **Fatal Errors**: System exits with error code and detailed error message

## Performance Considerations

- **In-Memory Array**: Loads up to 3,000 invoices into memory for fast lookups
- **Batch Processing**: Processes invoices in a single pass through the input file
- **Connection Pooling**: Single database connection reused for all operations
- **Efficient I/O**: Buffered readers and writers for file operations

## Maintenance

### Adding New Validation Rules

1. Add validation method to `PaymentValidator` class
2. Call method from `validate()` method
3. Add corresponding unit tests

### Modifying ESRD Calculations

1. Update constants in `EsrdPaymentCalculator` class
2. Modify calculation methods as needed
3. Update unit tests to reflect new calculations

### Changing Database Schema

1. Update model classes (`InvoiceRecord`, `PaymentRecord`)
2. Update SQL statements in `PaymentRepository`
3. Update `InvoiceProcessor` for any new fields

## Troubleshooting

### Database Connection Issues
- Verify database URL, username, and password
- Ensure DB2 driver is in classpath
- Check network connectivity to database server

### File Processing Issues
- Verify file paths are correct and accessible
- Check file permissions
- Ensure input file format matches expected CSV format

### Memory Issues
- Adjust JVM heap size: `-Xmx2g`
- Reduce `max.invoice.array.size` in configuration
- Process files in smaller batches

## Support

For issues or questions, refer to:
- System logs in `logs/` directory
- Error file for validation failures
- Unit tests for usage examples

## License

This software is provided as-is for internal use.

## Version History

### Version 1.0.0 (2025-11-20)
- Initial Java conversion from COBOL system
- Complete implementation of all business rules
- Comprehensive unit test coverage
- Production-ready error handling and logging
