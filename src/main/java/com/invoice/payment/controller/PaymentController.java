package com.invoice.payment.controller;

import com.invoice.payment.dao.PaymentDao;
import com.invoice.payment.model.PaymentRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentController.class);
    
    private final PaymentDao paymentDao;
    
    public PaymentController(PaymentDao paymentDao) {
        this.paymentDao = paymentDao;
    }
    
    @PostMapping
    public ResponseEntity<String> createPayment(@Valid @RequestBody PaymentRecord payment) {
        logger.info("Received request to create payment for customer {} invoice {}", 
            payment.getCustomerNumber(), payment.getInvoiceNumber());
        
        boolean success = paymentDao.upsertPayment(payment);
        
        if (success) {
            return ResponseEntity.ok("Payment created successfully");
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Failed to create payment");
        }
    }
    
    @GetMapping("/{customerNumber}/{invoiceNumber}")
    public ResponseEntity<PaymentRecord> getPayment(
            @PathVariable String customerNumber,
            @PathVariable String invoiceNumber) {
        
        logger.info("Received request to get payment for customer {} invoice {}", 
            customerNumber, invoiceNumber);
        
        PaymentRecord payment = paymentDao.getPayment(customerNumber, invoiceNumber);
        
        if (payment != null) {
            return ResponseEntity.ok(payment);
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
