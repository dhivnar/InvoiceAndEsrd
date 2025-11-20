package com.invoice.payment.calculator;

import com.invoice.payment.model.InvoiceRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class TaxCalculatorTest {
    
    private TaxCalculator calculator;
    
    @BeforeEach
    void setUp() {
        calculator = new TaxCalculator();
    }
    
    @Test
    void testCalculateTaxWithValidPayment() {
        InvoiceRecord invoice = createInvoiceWithPayment(new BigDecimal("1000.00"));
        
        TaxCalculator.TaxCalculationResult result = calculator.calculateTax(invoice);
        
        assertTrue(result.isSuccess());
        assertEquals(new BigDecimal("200.00"), result.getVatAmount());
        assertNull(result.getErrorMessage());
    }
    
    @Test
    void testCalculateTaxWithNullInvoice() {
        TaxCalculator.TaxCalculationResult result = calculator.calculateTax(null);
        
        assertFalse(result.isSuccess());
        assertEquals(BigDecimal.ZERO, result.getVatAmount());
        assertNotNull(result.getErrorMessage());
    }
    
    @Test
    void testCalculateTaxWithNoPayment() {
        InvoiceRecord invoice = createInvoiceWithPayment(null);
        
        TaxCalculator.TaxCalculationResult result = calculator.calculateTax(invoice);
        
        assertFalse(result.isSuccess());
        assertEquals(BigDecimal.ZERO, result.getVatAmount());
        assertTrue(result.getErrorMessage().contains("No payment amount"));
    }
    
    @Test
    void testCalculateTaxWithZeroPayment() {
        InvoiceRecord invoice = createInvoiceWithPayment(BigDecimal.ZERO);
        
        TaxCalculator.TaxCalculationResult result = calculator.calculateTax(invoice);
        
        assertFalse(result.isSuccess());
        assertEquals(BigDecimal.ZERO, result.getVatAmount());
    }
    
    @Test
    void testCalculateTaxWithCustomRate() {
        InvoiceRecord invoice = createInvoiceWithPayment(new BigDecimal("1000.00"));
        BigDecimal customRate = new BigDecimal("0.15");
        
        TaxCalculator.TaxCalculationResult result = calculator.calculateTaxWithCustomRate(invoice, customRate);
        
        assertTrue(result.isSuccess());
        assertEquals(new BigDecimal("150.00"), result.getVatAmount());
    }
    
    @Test
    void testCalculateTaxRounding() {
        InvoiceRecord invoice = createInvoiceWithPayment(new BigDecimal("123.45"));
        
        TaxCalculator.TaxCalculationResult result = calculator.calculateTax(invoice);
        
        assertTrue(result.isSuccess());
        assertEquals(new BigDecimal("24.69"), result.getVatAmount());
    }
    
    @Test
    void testCalculateTaxWithInvalidCustomRate() {
        InvoiceRecord invoice = createInvoiceWithPayment(new BigDecimal("1000.00"));
        BigDecimal invalidRate = new BigDecimal("-0.10");
        
        TaxCalculator.TaxCalculationResult result = calculator.calculateTaxWithCustomRate(invoice, invalidRate);
        
        assertFalse(result.isSuccess());
        assertTrue(result.getErrorMessage().contains("Invalid VAT rate"));
    }
    
    private InvoiceRecord createInvoiceWithPayment(BigDecimal paymentAmount) {
        InvoiceRecord invoice = new InvoiceRecord();
        invoice.setCustomerNumber("CUST001");
        invoice.setInvoiceNumber("INV001");
        invoice.setInvoiceAmount(new BigDecimal("1000.00"));
        invoice.setInvoiceDueAmount(new BigDecimal("500.00"));
        invoice.setInvoiceDate(LocalDate.of(2023, 1, 15));
        invoice.setPaymentAmount(paymentAmount);
        invoice.setPaymentDate(LocalDate.of(2023, 1, 15));
        return invoice;
    }
}
