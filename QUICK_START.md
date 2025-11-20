# Quick Start Guide - Invoice Payment System

## Prerequisites Check

Before running the system, ensure you have:

- [ ] Java 11 or higher installed (`java -version`)
- [ ] DB2 database accessible
- [ ] Database tables created (INVOICE and PAYMENT)
- [ ] Input file prepared in correct CSV format

## 5-Minute Setup

### 1. Verify Java Installation

```bash
java -version
# Should show Java 11 or higher
```

### 2. Configure Database Connection

Edit `src/main/resources/application.properties`:

```properties
db.url=jdbc:db2://YOUR_HOST:50000/YOUR_DATABASE
db.user=YOUR_USERNAME
db.password=YOUR_PASSWORD
```

### 3. Create Database Tables

```sql
-- INVOICE table (read-only, should already exist)
CREATE TABLE INVOICE (
    CUSTOMER_NBR CHAR(10) NOT NULL,
    INVOICE_NBR CHAR(20) NOT NULL,
    INVOICE_DATE DATE NOT NULL,
    INVOICE_AMT DECIMAL(11,2) NOT NULL,
    INVOICE_DUE_AMT DECIMAL(11,2) NOT NULL,
    PRIMARY KEY (CUSTOMER_NBR, INVOICE_NBR)
);

-- PAYMENT table (read-write)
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

### 4. Prepare Input File

Create `data/invoice_input.dat` with CSV format:

```csv
CUST001,INV001,1000.00,500.00,2023-01-15,500.00,2023-01-15
CUST002,INV002,2500.00,1000.00,2023-01-16,1000.00,2023-01-16
CUST003,INV003,5000.00,2000.00,2023-01-17,2000.00,2023-01-17
```

Format: `CUSTOMER_NBR,INVOICE_NBR,INVOICE_AMT,INVOICE_DUE_AMT,INVOICE_DATE,PAYMENT_AMT,PAYMENT_DATE`

### 5. Create Data Directory

```bash
mkdir -p data
```

### 6. Run the Application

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

### 7. Check Results

```bash
# View processing statistics in console output
# Check error file for any validation failures
cat data/invoice_error.dat

# Check output files
ls -lh data/

# View logs
tail -f logs/invoice-payment-system.log
```

## Common Issues

### Issue: "DB2 driver not found"
**Solution:** Ensure DB2 JDBC driver is in classpath. Add to pom.xml if needed.

### Issue: "Connection refused"
**Solution:** Verify database URL, port, and network connectivity.

### Issue: "Table not found"
**Solution:** Create INVOICE and PAYMENT tables using SQL scripts above.

### Issue: "Invalid record format"
**Solution:** Verify input file has exactly 7 comma-separated fields per line.

### Issue: "Payment amount exceeds maximum"
**Solution:** Check that payment amounts are ≤ 999,999,999.99

## Testing the System

### Run Unit Tests

```bash
mvn test
```

Expected output: `Tests run: 32, Failures: 0, Errors: 0, Skipped: 0`

### Test with Sample Data

1. Create sample input file with 3-5 records
2. Run the application
3. Verify output files are created
4. Check database for payment records
5. Review logs for any errors

## Next Steps

1. Review `README.md` for complete documentation
2. Review `IMPLEMENTATION_NOTES.md` for COBOL-to-Java mapping details
3. Customize validation rules in `PaymentValidator` if needed
4. Adjust ESRD calculation parameters in `EsrdPaymentCalculator` if needed
5. Configure logging levels in `src/main/resources/logback.xml`

## Support

For detailed information, see:
- `README.md` - Complete system documentation
- `IMPLEMENTATION_NOTES.md` - COBOL conversion details
- `logs/invoice-payment-system.log` - Application logs
- `logs/invoice-payment-system-error.log` - Error logs only

## Production Deployment Checklist

- [ ] Database connection pooling configured
- [ ] Appropriate JVM heap size set (`-Xmx2g` or higher)
- [ ] Log rotation configured
- [ ] Monitoring and alerting set up
- [ ] Backup and recovery procedures in place
- [ ] Performance testing completed
- [ ] Security review completed
- [ ] Documentation updated with production settings
