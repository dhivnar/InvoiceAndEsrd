package com.invoice.payment.validator;

import com.invoice.payment.model.InvoiceRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PaymentValidatorTest {
    
    private PaymentValidator validator;
    
    @BeforeEach
    void setUp() {
        validator = new PaymentValidator();
    }
    
    @Test
    void testValidInvoiceRecord() {
        InvoiceRecord record = createValidInvoiceRecord();
        
        PaymentValidator.ValidationResult result = validator.validate(record);
        
        assertTrue(result.isValid());
        assertTrue(result.getErrors().isEmpty());
    }
    
    @Test
    void testNullInvoiceRecord() {
        PaymentValidator.ValidationResult result = validator.validate(null);
        
        assertFalse(result.isValid());
        assertFalse(result.getErrors().isEmpty());
        assertTrue(result.getErrorMessage().contains("cannot be null"));
    }
    
    @Test
    void testMissingCustomerNumber() {
        InvoiceRecord record = createValidInvoiceRecord();
        record.setCustomerNumber(null);
        
        PaymentValidator.ValidationResult result = validator.validate(record);
        
        assertFalse(result.isValid());
        assertTrue(result.getErrorMessage().contains("Customer number is required"));
    }
    
    @Test
    void testInvalidInvoiceNumber() {
        InvoiceRecord record = createValidInvoiceRecord();
        record.setInvoiceNumber("INV-123-456");
        
        PaymentValidator.ValidationResult result = validator.validate(record);
        
        assertFalse(result.isValid());
        assertTrue(result.getErrorMessage().contains("alphanumeric"));
    }
    
    @Test
    void testPaymentAmountExceedsMaximum() {
        InvoiceRecord record = createValidInvoiceRecord();
        record.setPaymentAmount(new BigDecimal("1000000000.00"));
        
        PaymentValidator.ValidationResult result = validator.validate(record);
        
        assertFalse(result.isValid());
        assertTrue(result.getErrorMessage().contains("exceeds maximum"));
    }
    
    @Test
    void testPaymentDateAfterInvoiceDate() {
        InvoiceRecord record = createValidInvoiceRecord();
        record.setInvoiceDate(LocalDate.of(2023, 1, 1));
        record.setPaymentDate(LocalDate.of(2023, 1, 2));
        
        PaymentValidator.ValidationResult result = validator.validate(record);
        
        assertFalse(result.isValid());
        assertTrue(result.getErrorMessage().contains("Payment date must be on or before invoice date"));
    }
    
    @Test
    void testPaymentDateEqualToInvoiceDate() {
        InvoiceRecord record = createValidInvoiceRecord();
        LocalDate date = LocalDate.of(2023, 1, 1);
        record.setInvoiceDate(date);
        record.setPaymentDate(date);
        
        PaymentValidator.ValidationResult result = validator.validate(record);
        
        assertTrue(result.isValid());
    }
    
    @Test
    void testPaymentDateBeforeInvoiceDate() {
        InvoiceRecord record = createValidInvoiceRecord();
        record.setInvoiceDate(LocalDate.of(2023, 1, 2));
        record.setPaymentDate(LocalDate.of(2023, 1, 1));
        
        PaymentValidator.ValidationResult result = validator.validate(record);
        
        assertTrue(result.isValid());
    }
    
    @Test
    void testNegativeInvoiceAmount() {
        InvoiceRecord record = createValidInvoiceRecord();
        record.setInvoiceAmount(new BigDecimal("-100.00"));
        
        PaymentValidator.ValidationResult result = validator.validate(record);
        
        assertFalse(result.isValid());
        assertTrue(result.getErrorMessage().contains("cannot be negative"));
    }
    
    @Test
    void testZeroPaymentAmount() {
        InvoiceRecord record = createValidInvoiceRecord();
        record.setPaymentAmount(BigDecimal.ZERO);
        
        PaymentValidator.ValidationResult result = validator.validate(record);
        
        assertTrue(result.isValid());
    }
    
    @Test
    void testDateParsing() {
        LocalDate date = PaymentValidator.parseDate("2023-01-15");
        
        assertNotNull(date);
        assertEquals(2023, date.getYear());
        assertEquals(1, date.getMonthValue());
        assertEquals(15, date.getDayOfMonth());
    }
    
    @Test
    void testDateFormatting() {
        LocalDate date = LocalDate.of(2023, 1, 15);
        String formatted = PaymentValidator.formatDate(date);
        
        assertEquals("2023-01-15", formatted);
    }
    
    private InvoiceRecord createValidInvoiceRecord() {
        InvoiceRecord record = new InvoiceRecord();
        record.setCustomerNumber("CUST001");
        record.setInvoiceNumber("INV001");
        record.setInvoiceAmount(new BigDecimal("1000.00"));
        record.setInvoiceDueAmount(new BigDecimal("500.00"));
        record.setInvoiceDate(LocalDate.of(2023, 1, 15));
        record.setPaymentAmount(new BigDecimal("500.00"));
        record.setPaymentDate(LocalDate.of(2023, 1, 15));
        return record;
    }
}
