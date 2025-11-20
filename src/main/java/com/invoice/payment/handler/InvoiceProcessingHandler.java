package com.invoice.payment.handler;

import com.invoice.payment.dao.InvoiceDao;
import com.invoice.payment.dao.PaymentDao;
import com.invoice.payment.model.InvoiceRecord;
import com.invoice.payment.model.PaymentRecord;
import com.invoice.payment.model.ProcessingResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class InvoiceProcessingHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(InvoiceProcessingHandler.class);
    
    private final InvoiceDao invoiceDao;
    private final PaymentDao paymentDao;
    private final PaymentValidationHandler validationHandler;
    private final TaxCalculationHandler taxCalculationHandler;
    
    public InvoiceProcessingHandler(InvoiceDao invoiceDao,
                                   PaymentDao paymentDao,
                                   PaymentValidationHandler validationHandler,
                                   TaxCalculationHandler taxCalculationHandler) {
        this.invoiceDao = invoiceDao;
        this.paymentDao = paymentDao;
        this.validationHandler = validationHandler;
        this.taxCalculationHandler = taxCalculationHandler;
    }
    
    public ProcessingResult processInvoice(InvoiceRecord invoice) {
        logger.info("Processing invoice {} for customer {}", 
            invoice.getInvoiceNumber(), invoice.getCustomerNumber());
        
        try {
            PaymentValidationHandler.ValidationResult validationResult = 
                validationHandler.validate(invoice);
            
            if (!validationResult.isValid()) {
                logger.warn("Validation failed for invoice {}: {}", 
                    invoice.getInvoiceNumber(), validationResult.getErrorMessage());
                return new ProcessingResult(false, 
                    "Validation failed: " + validationResult.getErrorMessage(), 
                    0, 1, 0, 0);
            }
            
            boolean invoiceExists = invoiceDao.invoiceExists(
                invoice.getCustomerNumber(), 
                invoice.getInvoiceNumber()
            );
            
            if (!invoiceExists) {
                logger.warn("Invoice {} not found in database", invoice.getInvoiceNumber());
                return new ProcessingResult(false, 
                    "Invoice not found in database", 
                    0, 1, 0, 0);
            }
            
            int paymentsProcessed = 0;
            int taxCalculationsCompleted = 0;
            
            if (invoice.getPaymentAmount() != null && 
                invoice.getPaymentAmount().compareTo(BigDecimal.ZERO) > 0) {
                
                PaymentRecord payment = PaymentRecord.fromInvoiceRecord(invoice, null);
                boolean paymentSuccess = paymentDao.upsertPayment(payment);
                
                if (paymentSuccess) {
                    paymentsProcessed = 1;
                    logger.info("Payment processed successfully for invoice {}", 
                        invoice.getInvoiceNumber());
                    
                    TaxCalculationHandler.TaxCalculationResult taxResult = 
                        taxCalculationHandler.calculateTax(invoice);
                    
                    if (taxResult.isSuccess()) {
                        taxCalculationsCompleted = 1;
                        logger.info("Tax calculated successfully for invoice {}: {}", 
                            invoice.getInvoiceNumber(), taxResult.getVatAmount());
                    } else {
                        logger.warn("Tax calculation failed for invoice {}: {}", 
                            invoice.getInvoiceNumber(), taxResult.getErrorMessage());
                    }
                } else {
                    logger.error("Failed to process payment for invoice {}", 
                        invoice.getInvoiceNumber());
                    return new ProcessingResult(false, 
                        "Failed to process payment", 
                        1, 0, 0, 0);
                }
            }
            
            return new ProcessingResult(true, 
                "Invoice processed successfully", 
                1, 0, paymentsProcessed, taxCalculationsCompleted);
            
        } catch (Exception e) {
            logger.error("Error processing invoice {}: {}", 
                invoice.getInvoiceNumber(), e.getMessage(), e);
            return new ProcessingResult(false, 
                "Processing error: " + e.getMessage(), 
                0, 1, 0, 0);
        }
    }
    
    public List<InvoiceRecord> loadInvoiceArray() {
        logger.info("Loading invoice array from database");
        return invoiceDao.loadInvoiceArray();
    }
}
