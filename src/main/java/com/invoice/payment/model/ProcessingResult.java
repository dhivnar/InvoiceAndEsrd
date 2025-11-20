package com.invoice.payment.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProcessingResult {
    
    private boolean success;
    private String message;
    private int recordsProcessed;
    private int recordsWithErrors;
    private int paymentsProcessed;
    private int taxCalculationsCompleted;
}
