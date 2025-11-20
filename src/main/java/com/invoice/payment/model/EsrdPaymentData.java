package com.invoice.payment.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EsrdPaymentData {
    
    private String claimId;
    
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate serviceDate;
    
    private int patientAge;
    private BigDecimal bodySurfaceArea;
    private BigDecimal bodyMassIndex;
    private boolean hasComorbidConditions;
    private String cbsaCode;
    private BigDecimal cbsaWageIndex;
    private BigDecimal laborAmount;
    private BigDecimal nonLaborAmount;
    private BigDecimal baseWageAmount;
    private BigDecimal finalPaymentAmount;
}
