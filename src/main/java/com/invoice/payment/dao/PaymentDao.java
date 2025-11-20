package com.invoice.payment.dao;

import com.invoice.payment.model.PaymentRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;

@Repository
public class PaymentDao {
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentDao.class);
    
    private static final int DEADLOCK_SQLCODE = -911;
    private static final int ROLLBACK_SQLCODE = -913;
    private static final int MAX_RETRY_ATTEMPTS = 3;
    private static final int RETRY_DELAY_SECONDS = 30;
    
    private final JdbcTemplate jdbcTemplate;
    
    public PaymentDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }
    
    public boolean upsertPayment(PaymentRecord payment) {
        logger.info("Upserting payment for customer {} invoice {}", 
            payment.getCustomerNumber(), payment.getInvoiceNumber());
        
        try {
            boolean exists = checkPaymentExists(payment.getCustomerNumber(), 
                payment.getInvoiceNumber());
            
            if (exists) {
                deletePayment(payment.getCustomerNumber(), payment.getInvoiceNumber());
            }
            
            return insertPaymentWithRetry(payment);
            
        } catch (Exception e) {
            logger.error("Error upserting payment: {}", e.getMessage(), e);
            return false;
        }
    }
    
    private boolean checkPaymentExists(String customerNumber, String invoiceNumber) {
        String sql = "SELECT COUNT(*) FROM PAYMENT " +
                    "WHERE CUSTOMER_NBR = ? AND INVOICE_NBR = ?";
        
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, 
            customerNumber, invoiceNumber);
        
        return count != null && count > 0;
    }
    
    private void deletePayment(String customerNumber, String invoiceNumber) {
        String sql = "DELETE FROM PAYMENT " +
                    "WHERE CUSTOMER_NBR = ? AND INVOICE_NBR = ?";
        
        logger.debug("Deleting existing payment for customer {} invoice {}", 
            customerNumber, invoiceNumber);
        
        int rowsDeleted = jdbcTemplate.update(sql, customerNumber, invoiceNumber);
        logger.debug("Deleted {} payment record(s)", rowsDeleted);
    }
    
    private boolean insertPaymentWithRetry(PaymentRecord payment) {
        int attemptCount = 0;
        Exception lastException = null;
        
        while (attemptCount < MAX_RETRY_ATTEMPTS) {
            attemptCount++;
            
            try {
                insertPayment(payment);
                logger.info("Successfully inserted payment on attempt {}", attemptCount);
                return true;
                
            } catch (DataAccessException e) {
                lastException = e;
                
                if (isDeadlockOrRollback(e)) {
                    logger.warn("Database deadlock/rollback detected, attempt {}/{}", 
                        attemptCount, MAX_RETRY_ATTEMPTS);
                    
                    if (attemptCount < MAX_RETRY_ATTEMPTS) {
                        try {
                            logger.info("Waiting {} seconds before retry...", RETRY_DELAY_SECONDS);
                            Thread.sleep(RETRY_DELAY_SECONDS * 1000L);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            logger.error("Retry interrupted", ie);
                            return false;
                        }
                    }
                } else {
                    logger.error("Non-retryable database error: {}", e.getMessage());
                    return false;
                }
            }
        }
        
        logger.error("Failed to insert payment after {} attempts", MAX_RETRY_ATTEMPTS);
        if (lastException != null) {
            logger.error("Last exception: {}", lastException.getMessage());
        }
        return false;
    }
    
    private void insertPayment(PaymentRecord payment) {
        String sql = "INSERT INTO PAYMENT " +
                    "(CUSTOMER_NBR, INVOICE_NBR, INVOICE_AMT, INVOICE_DUE_AMT, " +
                    "INVOICE_DATE, PAYMENT_AMT, PAYMENT_DATE, BANK_NAME) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        
        int rowsInserted = jdbcTemplate.update(sql,
            payment.getCustomerNumber(),
            payment.getInvoiceNumber(),
            payment.getInvoiceAmount(),
            payment.getInvoiceDueAmount(),
            Date.valueOf(payment.getInvoiceDate()),
            payment.getPaymentAmount(),
            Date.valueOf(payment.getPaymentDate()),
            payment.getBankName()
        );
        
        if (rowsInserted == 0) {
            throw new DataAccessException("Failed to insert payment record") {};
        }
        
        logger.debug("Inserted payment record successfully");
    }
    
    private boolean isDeadlockOrRollback(DataAccessException e) {
        String message = e.getMessage();
        if (message != null) {
            return message.contains("-911") || message.contains("-913") ||
                   message.toLowerCase().contains("deadlock") ||
                   message.toLowerCase().contains("rollback");
        }
        return false;
    }
    
    public PaymentRecord getPayment(String customerNumber, String invoiceNumber) {
        String sql = "SELECT CUSTOMER_NBR, INVOICE_NBR, INVOICE_AMT, INVOICE_DUE_AMT, " +
                    "INVOICE_DATE, PAYMENT_AMT, PAYMENT_DATE, BANK_NAME " +
                    "FROM PAYMENT WHERE CUSTOMER_NBR = ? AND INVOICE_NBR = ?";
        
        try {
            return jdbcTemplate.queryForObject(sql, new PaymentRowMapper(), 
                customerNumber, invoiceNumber);
        } catch (DataAccessException e) {
            logger.debug("Payment not found for customer {} invoice {}", 
                customerNumber, invoiceNumber);
            return null;
        }
    }
    
    private static class PaymentRowMapper implements RowMapper<PaymentRecord> {
        @Override
        public PaymentRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
            PaymentRecord payment = new PaymentRecord();
            payment.setCustomerNumber(rs.getString("CUSTOMER_NBR"));
            payment.setInvoiceNumber(rs.getString("INVOICE_NBR"));
            payment.setInvoiceAmount(rs.getBigDecimal("INVOICE_AMT"));
            payment.setInvoiceDueAmount(rs.getBigDecimal("INVOICE_DUE_AMT"));
            
            var invoiceDate = rs.getDate("INVOICE_DATE");
            payment.setInvoiceDate(invoiceDate != null ? invoiceDate.toLocalDate() : null);
            
            payment.setPaymentAmount(rs.getBigDecimal("PAYMENT_AMT"));
            
            var paymentDate = rs.getDate("PAYMENT_DATE");
            payment.setPaymentDate(paymentDate != null ? paymentDate.toLocalDate() : null);
            
            payment.setBankName(rs.getString("BANK_NAME"));
            
            return payment;
        }
    }
}
