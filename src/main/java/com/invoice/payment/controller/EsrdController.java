package com.invoice.payment.controller;

import com.invoice.payment.handler.EsrdPaymentHandler;
import com.invoice.payment.model.EsrdPaymentData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/esrd")
public class EsrdController {
    
    private static final Logger logger = LoggerFactory.getLogger(EsrdController.class);
    
    private final EsrdPaymentHandler esrdPaymentHandler;
    
    public EsrdController(EsrdPaymentHandler esrdPaymentHandler) {
        this.esrdPaymentHandler = esrdPaymentHandler;
    }
    
    @PostMapping("/calculate")
    public ResponseEntity<EsrdPaymentHandler.EsrdPaymentCalculationResult> calculatePayment(
            @Valid @RequestBody EsrdPaymentData data) {
        
        logger.info("Received request to calculate ESRD payment for claim {}", 
            data.getClaimId());
        
        EsrdPaymentHandler.EsrdPaymentCalculationResult result = 
            esrdPaymentHandler.calculatePayment(data);
        
        if (result.isSuccess()) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
        }
    }
}
