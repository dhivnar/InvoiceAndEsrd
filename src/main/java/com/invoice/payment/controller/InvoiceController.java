package com.invoice.payment.controller;

import com.invoice.payment.handler.InvoiceProcessingHandler;
import com.invoice.payment.model.InvoiceRecord;
import com.invoice.payment.model.ProcessingResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {
    
    private static final Logger logger = LoggerFactory.getLogger(InvoiceController.class);
    
    private final InvoiceProcessingHandler processingHandler;
    
    public InvoiceController(InvoiceProcessingHandler processingHandler) {
        this.processingHandler = processingHandler;
    }
    
    @PostMapping("/process")
    public ResponseEntity<ProcessingResult> processInvoice(
            @Valid @RequestBody InvoiceRecord invoice) {
        
        logger.info("Received request to process invoice {} for customer {}", 
            invoice.getInvoiceNumber(), invoice.getCustomerNumber());
        
        ProcessingResult result = processingHandler.processInvoice(invoice);
        
        if (result.isSuccess()) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
        }
    }
    
    @GetMapping("/load-array")
    public ResponseEntity<List<InvoiceRecord>> loadInvoiceArray() {
        logger.info("Received request to load invoice array");
        
        try {
            List<InvoiceRecord> invoices = processingHandler.loadInvoiceArray();
            return ResponseEntity.ok(invoices);
        } catch (Exception e) {
            logger.error("Error loading invoice array: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Invoice Payment System is running");
    }
}
