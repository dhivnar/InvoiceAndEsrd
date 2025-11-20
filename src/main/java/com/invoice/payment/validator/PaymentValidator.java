package com.invoice.payment.validator;

import com.invoice.payment.model.InvoiceRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class PaymentValidator {
    private static final Logger logger = LoggerFactory.getLogger(PaymentValidator.class);
    
    private static final BigDecimal MAX_PAYMENT_AMOUNT = new BigDecimal("999999999.99");
    private static final Pattern INVOICE_NUMBER_PATTERN = Pattern.compile("^[A-Z0-9]{1,20}$");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public ValidationResult validate(InvoiceRecord record) {
        List<String> errors = new ArrayList<>();

        if (record == null) {
            errors.add("Invoice record cannot be null");
            return new ValidationResult(false, errors);
        }

        validateCustomerNumber(record.getCustomerNumber(), errors);
        validateInvoiceNumber(record.getInvoiceNumber(), errors);
        validateInvoiceAmount(record.getInvoiceAmount(), errors);
        validateInvoiceDueAmount(record.getInvoiceDueAmount(), errors);
        validateInvoiceDate(record.getInvoiceDate(), errors);
        
        if (record.getPaymentAmount() != null && record.getPaymentAmount().compareTo(BigDecimal.ZERO) > 0) {
            validatePaymentAmount(record.getPaymentAmount(), errors);
            validatePaymentDate(record.getPaymentDate(), record.getInvoiceDate(), errors);
        }

        boolean isValid = errors.isEmpty();
        if (!isValid) {
            logger.warn("Validation failed for invoice {}: {}", 
                record.getInvoiceNumber(), String.join("; ", errors));
        }

        return new ValidationResult(isValid, errors);
    }

    private void validateCustomerNumber(String customerNumber, List<String> errors) {
        if (customerNumber == null || customerNumber.trim().isEmpty()) {
            errors.add("Customer number is required");
        } else if (customerNumber.length() > 10) {
            errors.add("Customer number exceeds maximum length of 10 characters");
        }
    }

    private void validateInvoiceNumber(String invoiceNumber, List<String> errors) {
        if (invoiceNumber == null || invoiceNumber.trim().isEmpty()) {
            errors.add("Invoice number is required");
        } else if (invoiceNumber.length() > 20) {
            errors.add("Invoice number exceeds maximum length of 20 characters");
        } else if (!INVOICE_NUMBER_PATTERN.matcher(invoiceNumber).matches()) {
            errors.add("Invoice number must contain only alphanumeric characters");
        }
    }

    private void validateInvoiceAmount(BigDecimal amount, List<String> errors) {
        if (amount == null) {
            errors.add("Invoice amount is required");
        } else if (amount.compareTo(BigDecimal.ZERO) < 0) {
            errors.add("Invoice amount cannot be negative");
        } else if (amount.compareTo(MAX_PAYMENT_AMOUNT) > 0) {
            errors.add("Invoice amount exceeds maximum allowed value of " + MAX_PAYMENT_AMOUNT);
        }
    }

    private void validateInvoiceDueAmount(BigDecimal amount, List<String> errors) {
        if (amount == null) {
            errors.add("Invoice due amount is required");
        } else if (amount.compareTo(BigDecimal.ZERO) < 0) {
            errors.add("Invoice due amount cannot be negative");
        } else if (amount.compareTo(MAX_PAYMENT_AMOUNT) > 0) {
            errors.add("Invoice due amount exceeds maximum allowed value of " + MAX_PAYMENT_AMOUNT);
        }
    }

    private void validateInvoiceDate(LocalDate date, List<String> errors) {
        if (date == null) {
            errors.add("Invoice date is required");
        }
    }

    private void validatePaymentAmount(BigDecimal amount, List<String> errors) {
        if (amount == null) {
            errors.add("Payment amount is required when payment exists");
        } else if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("Payment amount must be greater than zero");
        } else if (amount.compareTo(MAX_PAYMENT_AMOUNT) > 0) {
            errors.add("Payment amount exceeds maximum allowed value of " + MAX_PAYMENT_AMOUNT);
        }
    }

    private void validatePaymentDate(LocalDate paymentDate, LocalDate invoiceDate, List<String> errors) {
        if (paymentDate == null) {
            errors.add("Payment date is required when payment exists");
            return;
        }
        
        if (invoiceDate != null && paymentDate.isAfter(invoiceDate)) {
            errors.add("Payment date must be on or before invoice date");
        }
    }

    public static LocalDate parseDate(String dateStr) throws DateTimeParseException {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }
        return LocalDate.parse(dateStr, DATE_FORMATTER);
    }

    public static String formatDate(LocalDate date) {
        if (date == null) {
            return "";
        }
        return date.format(DATE_FORMATTER);
    }

    public static class ValidationResult {
        private final boolean valid;
        private final List<String> errors;

        public ValidationResult(boolean valid, List<String> errors) {
            this.valid = valid;
            this.errors = errors;
        }

        public boolean isValid() {
            return valid;
        }

        public List<String> getErrors() {
            return errors;
        }

        public String getErrorMessage() {
            return String.join("; ", errors);
        }
    }
}
