package com.invoice.payment.calculator;

import com.invoice.payment.model.InvoiceRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class TaxCalculator {
    private static final Logger logger = LoggerFactory.getLogger(TaxCalculator.class);
    
    private static final BigDecimal DEFAULT_VAT_RATE = new BigDecimal("0.20");
    private static final int DECIMAL_SCALE = 2;

    public TaxCalculationResult calculateTax(InvoiceRecord invoice) {
        if (invoice == null) {
            logger.error("Cannot calculate tax for null invoice");
            return new TaxCalculationResult(false, BigDecimal.ZERO, "Invoice is null");
        }

        if (invoice.getPaymentAmount() == null || 
            invoice.getPaymentAmount().compareTo(BigDecimal.ZERO) <= 0) {
            logger.warn("No payment amount for invoice {}, skipping tax calculation", 
                invoice.getInvoiceNumber());
            return new TaxCalculationResult(false, BigDecimal.ZERO, "No payment amount");
        }

        try {
            BigDecimal vatAmount = calculateVAT(invoice.getPaymentAmount());
            
            logger.info("Calculated VAT {} for invoice {} with payment amount {}", 
                vatAmount, invoice.getInvoiceNumber(), invoice.getPaymentAmount());
            
            return new TaxCalculationResult(true, vatAmount, null);
            
        } catch (Exception e) {
            logger.error("Error calculating tax for invoice {}: {}", 
                invoice.getInvoiceNumber(), e.getMessage(), e);
            return new TaxCalculationResult(false, BigDecimal.ZERO, e.getMessage());
        }
    }

    private BigDecimal calculateVAT(BigDecimal paymentAmount) {
        BigDecimal vatAmount = paymentAmount.multiply(DEFAULT_VAT_RATE);
        return vatAmount.setScale(DECIMAL_SCALE, RoundingMode.HALF_UP);
    }

    public TaxCalculationResult calculateTaxWithCustomRate(InvoiceRecord invoice, BigDecimal vatRate) {
        if (invoice == null) {
            logger.error("Cannot calculate tax for null invoice");
            return new TaxCalculationResult(false, BigDecimal.ZERO, "Invoice is null");
        }

        if (vatRate == null || vatRate.compareTo(BigDecimal.ZERO) < 0) {
            logger.error("Invalid VAT rate: {}", vatRate);
            return new TaxCalculationResult(false, BigDecimal.ZERO, "Invalid VAT rate");
        }

        if (invoice.getPaymentAmount() == null || 
            invoice.getPaymentAmount().compareTo(BigDecimal.ZERO) <= 0) {
            logger.warn("No payment amount for invoice {}, skipping tax calculation", 
                invoice.getInvoiceNumber());
            return new TaxCalculationResult(false, BigDecimal.ZERO, "No payment amount");
        }

        try {
            BigDecimal vatAmount = invoice.getPaymentAmount().multiply(vatRate);
            vatAmount = vatAmount.setScale(DECIMAL_SCALE, RoundingMode.HALF_UP);
            
            logger.info("Calculated VAT {} for invoice {} with payment amount {} and rate {}", 
                vatAmount, invoice.getInvoiceNumber(), invoice.getPaymentAmount(), vatRate);
            
            return new TaxCalculationResult(true, vatAmount, null);
            
        } catch (Exception e) {
            logger.error("Error calculating tax for invoice {}: {}", 
                invoice.getInvoiceNumber(), e.getMessage(), e);
            return new TaxCalculationResult(false, BigDecimal.ZERO, e.getMessage());
        }
    }

    public static class TaxCalculationResult {
        private final boolean success;
        private final BigDecimal vatAmount;
        private final String errorMessage;

        public TaxCalculationResult(boolean success, BigDecimal vatAmount, String errorMessage) {
            this.success = success;
            this.vatAmount = vatAmount;
            this.errorMessage = errorMessage;
        }

        public boolean isSuccess() {
            return success;
        }

        public BigDecimal getVatAmount() {
            return vatAmount;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        @Override
        public String toString() {
            return "TaxCalculationResult{" +
                    "success=" + success +
                    ", vatAmount=" + vatAmount +
                    ", errorMessage='" + errorMessage + '\'' +
                    '}';
        }
    }
}
