package com.invoice.payment.processor;

import com.invoice.payment.calculator.TaxCalculator;
import com.invoice.payment.model.InvoiceRecord;
import com.invoice.payment.model.PaymentRecord;
import com.invoice.payment.repository.PaymentRepository;
import com.invoice.payment.validator.PaymentValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class InvoiceProcessor {
    private static final Logger logger = LoggerFactory.getLogger(InvoiceProcessor.class);
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int MAX_INVOICE_ARRAY_SIZE = 3000;
    
    private final PaymentValidator validator;
    private final TaxCalculator taxCalculator;
    private Connection connection;
    private PaymentRepository paymentRepository;
    
    private int recordsProcessed = 0;
    private int recordsWithErrors = 0;
    private int paymentsProcessed = 0;
    private int taxCalculationsCompleted = 0;

    public InvoiceProcessor() {
        this.validator = new PaymentValidator();
        this.taxCalculator = new TaxCalculator();
    }

    public void processInvoices(String inputFile, String errorFile, String currentFile,
                               String olderFile, String futureFile, String taxFile,
                               String dbUrl, String dbUser, String dbPassword) {
        logger.info("Starting invoice processing");
        logger.info("Input file: {}", inputFile);
        
        try {
            initializeDatabase(dbUrl, dbUser, dbPassword);
            
            List<InvoiceRecord> invoiceArray = loadInvoiceArray();
            logger.info("Loaded {} invoices into memory array", invoiceArray.size());
            
            processInputFile(inputFile, errorFile, currentFile, olderFile, 
                           futureFile, taxFile, invoiceArray);
            
            displayStatistics();
            
        } catch (Exception e) {
            logger.error("Fatal error during invoice processing: {}", e.getMessage(), e);
            throw new RuntimeException("Invoice processing failed", e);
        } finally {
            cleanup();
        }
    }

    private void initializeDatabase(String dbUrl, String dbUser, String dbPassword) 
            throws SQLException {
        logger.info("Initializing database connection");
        
        try {
            Class.forName("com.ibm.db2.jcc.DB2Driver");
        } catch (ClassNotFoundException e) {
            logger.error("DB2 driver not found", e);
            throw new SQLException("DB2 driver not found", e);
        }
        
        connection = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
        connection.setAutoCommit(true);
        
        paymentRepository = new PaymentRepository(connection);
        
        logger.info("Database connection established successfully");
    }

    private List<InvoiceRecord> loadInvoiceArray() throws SQLException {
        logger.info("Loading invoice array from database");
        
        List<InvoiceRecord> invoiceArray = new ArrayList<>();
        
        String sql = "SELECT CUSTOMER_NBR, INVOICE_NBR, INVOICE_DATE, " +
                    "INVOICE_AMT, INVOICE_DUE_AMT FROM INVOICE " +
                    "FETCH FIRST " + MAX_INVOICE_ARRAY_SIZE + " ROWS ONLY";
        
        try (var stmt = connection.createStatement();
             var rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                InvoiceRecord invoice = new InvoiceRecord();
                invoice.setCustomerNumber(rs.getString("CUSTOMER_NBR"));
                invoice.setInvoiceNumber(rs.getString("INVOICE_NBR"));
                
                var invoiceDate = rs.getDate("INVOICE_DATE");
                invoice.setInvoiceDate(invoiceDate != null ? invoiceDate.toLocalDate() : null);
                
                invoice.setInvoiceAmount(rs.getBigDecimal("INVOICE_AMT"));
                invoice.setInvoiceDueAmount(rs.getBigDecimal("INVOICE_DUE_AMT"));
                
                invoiceArray.add(invoice);
            }
        }
        
        logger.info("Loaded {} invoice records into array", invoiceArray.size());
        return invoiceArray;
    }

    private void processInputFile(String inputFile, String errorFile, String currentFile,
                                 String olderFile, String futureFile, String taxFile,
                                 List<InvoiceRecord> invoiceArray) throws IOException {
        logger.info("Processing input file: {}", inputFile);
        
        LocalDate today = LocalDate.now();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(inputFile));
             BufferedWriter errorWriter = new BufferedWriter(new FileWriter(errorFile));
             BufferedWriter currentWriter = new BufferedWriter(new FileWriter(currentFile));
             BufferedWriter olderWriter = new BufferedWriter(new FileWriter(olderFile));
             BufferedWriter futureWriter = new BufferedWriter(new FileWriter(futureFile));
             BufferedWriter taxWriter = new BufferedWriter(new FileWriter(taxFile))) {
            
            String line;
            int lineNumber = 0;
            
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                recordsProcessed++;
                
                try {
                    InvoiceRecord record = parseInvoiceRecord(line);
                    
                    PaymentValidator.ValidationResult validationResult = validator.validate(record);
                    
                    if (!validationResult.isValid()) {
                        writeErrorRecord(errorWriter, line, validationResult.getErrorMessage());
                        recordsWithErrors++;
                        continue;
                    }
                    
                    boolean foundInArray = findInvoiceInArray(record, invoiceArray);
                    
                    if (!foundInArray) {
                        writeErrorRecord(errorWriter, line, 
                            "Invoice not found in database: " + record.getInvoiceNumber());
                        recordsWithErrors++;
                        continue;
                    }
                    
                    routeByDate(record, today, currentWriter, olderWriter, futureWriter);
                    
                    if (record.getPaymentAmount() != null && 
                        record.getPaymentAmount().compareTo(BigDecimal.ZERO) > 0) {
                        handlePayment(record, taxWriter);
                    }
                    
                } catch (Exception e) {
                    logger.error("Error processing line {}: {}", lineNumber, e.getMessage(), e);
                    writeErrorRecord(errorWriter, line, "Processing error: " + e.getMessage());
                    recordsWithErrors++;
                }
            }
        }
        
        logger.info("Completed processing input file");
    }

    private InvoiceRecord parseInvoiceRecord(String line) throws Exception {
        String[] fields = line.split(",", -1);
        
        if (fields.length < 7) {
            throw new Exception("Invalid record format: expected 7 fields, found " + fields.length);
        }
        
        InvoiceRecord record = new InvoiceRecord();
        
        record.setCustomerNumber(fields[0].trim());
        record.setInvoiceNumber(fields[1].trim());
        
        try {
            record.setInvoiceAmount(new BigDecimal(fields[2].trim()));
        } catch (NumberFormatException e) {
            throw new Exception("Invalid invoice amount: " + fields[2]);
        }
        
        try {
            record.setInvoiceDueAmount(new BigDecimal(fields[3].trim()));
        } catch (NumberFormatException e) {
            throw new Exception("Invalid invoice due amount: " + fields[3]);
        }
        
        try {
            record.setInvoiceDate(LocalDate.parse(fields[4].trim(), DATE_FORMATTER));
        } catch (DateTimeParseException e) {
            throw new Exception("Invalid invoice date format: " + fields[4]);
        }
        
        String paymentAmtStr = fields[5].trim();
        if (!paymentAmtStr.isEmpty()) {
            try {
                record.setPaymentAmount(new BigDecimal(paymentAmtStr));
            } catch (NumberFormatException e) {
                throw new Exception("Invalid payment amount: " + paymentAmtStr);
            }
        }
        
        String paymentDateStr = fields[6].trim();
        if (!paymentDateStr.isEmpty()) {
            try {
                record.setPaymentDate(LocalDate.parse(paymentDateStr, DATE_FORMATTER));
            } catch (DateTimeParseException e) {
                throw new Exception("Invalid payment date format: " + paymentDateStr);
            }
        }
        
        return record;
    }

    private boolean findInvoiceInArray(InvoiceRecord record, List<InvoiceRecord> invoiceArray) {
        for (InvoiceRecord invoice : invoiceArray) {
            if (invoice.getCustomerNumber().equals(record.getCustomerNumber()) &&
                invoice.getInvoiceNumber().equals(record.getInvoiceNumber())) {
                return true;
            }
        }
        return false;
    }

    private void routeByDate(InvoiceRecord record, LocalDate today,
                           BufferedWriter currentWriter, BufferedWriter olderWriter,
                           BufferedWriter futureWriter) throws IOException {
        LocalDate invoiceDate = record.getInvoiceDate();
        
        String recordLine = formatInvoiceRecord(record);
        
        if (invoiceDate.isEqual(today)) {
            currentWriter.write(recordLine);
            currentWriter.newLine();
        } else if (invoiceDate.isBefore(today)) {
            olderWriter.write(recordLine);
            olderWriter.newLine();
        } else {
            futureWriter.write(recordLine);
            futureWriter.newLine();
        }
    }

    private void handlePayment(InvoiceRecord record, BufferedWriter taxWriter) {
        try {
            PaymentRecord payment = PaymentRecord.fromInvoiceRecord(record, null);
            
            boolean success = paymentRepository.upsertPayment(payment);
            
            if (success) {
                paymentsProcessed++;
                
                TaxCalculator.TaxCalculationResult taxResult = taxCalculator.calculateTax(record);
                
                if (taxResult.isSuccess()) {
                    taxCalculationsCompleted++;
                    writeTaxRecord(taxWriter, record, taxResult.getVatAmount());
                } else {
                    logger.warn("Tax calculation failed for invoice {}: {}", 
                        record.getInvoiceNumber(), taxResult.getErrorMessage());
                }
            } else {
                logger.error("Failed to upsert payment for invoice {}", record.getInvoiceNumber());
            }
            
        } catch (Exception e) {
            logger.error("Error handling payment for invoice {}: {}", 
                record.getInvoiceNumber(), e.getMessage(), e);
        }
    }

    private void writeErrorRecord(BufferedWriter writer, String originalLine, 
                                 String errorMessage) throws IOException {
        String errorRecord = originalLine + " | " + errorMessage;
        writer.write(errorRecord);
        writer.newLine();
    }

    private void writeTaxRecord(BufferedWriter writer, InvoiceRecord record, 
                               BigDecimal vatAmount) throws IOException {
        String taxRecord = String.format("%s,%s,%s,%s,%s,%s,%s,%s",
            record.getCustomerNumber(),
            record.getInvoiceNumber(),
            record.getInvoiceAmount(),
            record.getInvoiceDueAmount(),
            record.getInvoiceDate().format(DATE_FORMATTER),
            record.getPaymentAmount(),
            record.getPaymentDate().format(DATE_FORMATTER),
            vatAmount);
        
        writer.write(taxRecord);
        writer.newLine();
    }

    private String formatInvoiceRecord(InvoiceRecord record) {
        return String.format("%s,%s,%s,%s,%s,%s,%s",
            record.getCustomerNumber(),
            record.getInvoiceNumber(),
            record.getInvoiceAmount(),
            record.getInvoiceDueAmount(),
            record.getInvoiceDate().format(DATE_FORMATTER),
            record.getPaymentAmount() != null ? record.getPaymentAmount() : "",
            record.getPaymentDate() != null ? record.getPaymentDate().format(DATE_FORMATTER) : "");
    }

    private void displayStatistics() {
        logger.info("=== Invoice Processing Statistics ===");
        logger.info("Total records processed: {}", recordsProcessed);
        logger.info("Records with errors: {}", recordsWithErrors);
        logger.info("Payments processed: {}", paymentsProcessed);
        logger.info("Tax calculations completed: {}", taxCalculationsCompleted);
        logger.info("====================================");
    }

    private void cleanup() {
        if (connection != null) {
            try {
                connection.close();
                logger.info("Database connection closed");
            } catch (SQLException e) {
                logger.error("Error closing database connection", e);
            }
        }
    }

    public static void main(String[] args) {
        if (args.length < 9) {
            System.err.println("Usage: InvoiceProcessor <inputFile> <errorFile> <currentFile> " +
                             "<olderFile> <futureFile> <taxFile> <dbUrl> <dbUser> <dbPassword>");
            System.exit(1);
        }
        
        InvoiceProcessor processor = new InvoiceProcessor();
        
        try {
            processor.processInvoices(
                args[0],  // inputFile
                args[1],  // errorFile
                args[2],  // currentFile
                args[3],  // olderFile
                args[4],  // futureFile
                args[5],  // taxFile
                args[6],  // dbUrl
                args[7],  // dbUser
                args[8]   // dbPassword
            );
            
            System.out.println("Invoice processing completed successfully");
            
        } catch (Exception e) {
            System.err.println("Invoice processing failed: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
