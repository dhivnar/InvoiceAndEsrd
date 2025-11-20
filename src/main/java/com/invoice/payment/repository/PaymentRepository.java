package com.invoice.payment.repository;

import com.invoice.payment.model.PaymentRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDate;

public class PaymentRepository {
    private static final Logger logger = LoggerFactory.getLogger(PaymentRepository.class);
    
    private static final int DEADLOCK_SQLCODE = -911;
    private static final int ROLLBACK_SQLCODE = -913;
    private static final int MAX_RETRY_ATTEMPTS = 3;
    private static final int RETRY_DELAY_SECONDS = 30;
    
    private final Connection connection;

    public PaymentRepository(Connection connection) {
        this.connection = connection;
    }

    public boolean upsertPayment(PaymentRecord payment) throws SQLException {
        logger.info("Upserting payment for customer {} invoice {}", 
            payment.getCustomerNumber(), payment.getInvoiceNumber());
        
        boolean exists = checkPaymentExists(payment.getCustomerNumber(), payment.getInvoiceNumber());
        
        if (exists) {
            deletePayment(payment.getCustomerNumber(), payment.getInvoiceNumber());
        }
        
        return insertPaymentWithRetry(payment);
    }

    private boolean checkPaymentExists(String customerNumber, String invoiceNumber) throws SQLException {
        String sql = "SELECT COUNT(*) FROM PAYMENT WHERE CUSTOMER_NBR = ? AND INVOICE_NBR = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, customerNumber);
            stmt.setString(2, invoiceNumber);
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        
        return false;
    }

    private void deletePayment(String customerNumber, String invoiceNumber) throws SQLException {
        String sql = "DELETE FROM PAYMENT WHERE CUSTOMER_NBR = ? AND INVOICE_NBR = ?";
        
        logger.debug("Deleting existing payment for customer {} invoice {}", 
            customerNumber, invoiceNumber);
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, customerNumber);
            stmt.setString(2, invoiceNumber);
            
            int rowsDeleted = stmt.executeUpdate();
            logger.debug("Deleted {} payment record(s)", rowsDeleted);
        }
    }

    private boolean insertPaymentWithRetry(PaymentRecord payment) throws SQLException {
        int attemptCount = 0;
        SQLException lastException = null;
        
        while (attemptCount < MAX_RETRY_ATTEMPTS) {
            attemptCount++;
            
            try {
                insertPayment(payment);
                logger.info("Successfully inserted payment on attempt {}", attemptCount);
                return true;
                
            } catch (SQLException e) {
                lastException = e;
                int errorCode = e.getErrorCode();
                
                if (errorCode == DEADLOCK_SQLCODE || errorCode == ROLLBACK_SQLCODE) {
                    logger.warn("Database deadlock/rollback detected (SQLCODE {}), attempt {}/{}", 
                        errorCode, attemptCount, MAX_RETRY_ATTEMPTS);
                    
                    if (attemptCount < MAX_RETRY_ATTEMPTS) {
                        try {
                            logger.info("Waiting {} seconds before retry...", RETRY_DELAY_SECONDS);
                            Thread.sleep(RETRY_DELAY_SECONDS * 1000L);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            throw new SQLException("Retry interrupted", ie);
                        }
                    }
                } else {
                    throw e;
                }
            }
        }
        
        logger.error("Failed to insert payment after {} attempts", MAX_RETRY_ATTEMPTS);
        throw lastException;
    }

    private void insertPayment(PaymentRecord payment) throws SQLException {
        String sql = "INSERT INTO PAYMENT " +
                    "(CUSTOMER_NBR, INVOICE_NBR, INVOICE_AMT, INVOICE_DUE_AMT, " +
                    "INVOICE_DATE, PAYMENT_AMT, PAYMENT_DATE, BANK_NAME) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, payment.getCustomerNumber());
            stmt.setString(2, payment.getInvoiceNumber());
            stmt.setBigDecimal(3, payment.getInvoiceAmount());
            stmt.setBigDecimal(4, payment.getInvoiceDueAmount());
            stmt.setDate(5, Date.valueOf(payment.getInvoiceDate()));
            stmt.setBigDecimal(6, payment.getPaymentAmount());
            stmt.setDate(7, Date.valueOf(payment.getPaymentDate()));
            stmt.setString(8, payment.getBankName());
            
            int rowsInserted = stmt.executeUpdate();
            
            if (rowsInserted == 0) {
                throw new SQLException("Failed to insert payment record");
            }
            
            logger.debug("Inserted payment record successfully");
        }
    }

    public PaymentRecord getPayment(String customerNumber, String invoiceNumber) throws SQLException {
        String sql = "SELECT CUSTOMER_NBR, INVOICE_NBR, INVOICE_AMT, INVOICE_DUE_AMT, " +
                    "INVOICE_DATE, PAYMENT_AMT, PAYMENT_DATE, BANK_NAME " +
                    "FROM PAYMENT WHERE CUSTOMER_NBR = ? AND INVOICE_NBR = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, customerNumber);
            stmt.setString(2, invoiceNumber);
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    PaymentRecord payment = new PaymentRecord();
                    payment.setCustomerNumber(rs.getString("CUSTOMER_NBR"));
                    payment.setInvoiceNumber(rs.getString("INVOICE_NBR"));
                    payment.setInvoiceAmount(rs.getBigDecimal("INVOICE_AMT"));
                    payment.setInvoiceDueAmount(rs.getBigDecimal("INVOICE_DUE_AMT"));
                    
                    Date invoiceDate = rs.getDate("INVOICE_DATE");
                    payment.setInvoiceDate(invoiceDate != null ? invoiceDate.toLocalDate() : null);
                    
                    payment.setPaymentAmount(rs.getBigDecimal("PAYMENT_AMT"));
                    
                    Date paymentDate = rs.getDate("PAYMENT_DATE");
                    payment.setPaymentDate(paymentDate != null ? paymentDate.toLocalDate() : null);
                    
                    payment.setBankName(rs.getString("BANK_NAME"));
                    
                    return payment;
                }
            }
        }
        
        return null;
    }
}
