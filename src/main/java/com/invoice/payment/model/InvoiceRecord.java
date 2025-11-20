package com.invoice.payment.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceRecord {
    
    @NotBlank(message = "Customer number is required")
    private String customerNumber;
    
    @NotBlank(message = "Invoice number is required")
    private String invoiceNumber;
    
    @NotNull(message = "Invoice amount is required")
    private BigDecimal invoiceAmount;
    
    @NotNull(message = "Invoice due amount is required")
    private BigDecimal invoiceDueAmount;
    
    @NotNull(message = "Invoice date is required")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate invoiceDate;
    
    private BigDecimal paymentAmount;
    
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate paymentDate;
}
