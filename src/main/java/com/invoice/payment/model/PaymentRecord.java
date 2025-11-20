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
public class PaymentRecord {
    
    private String customerNumber;
    private String invoiceNumber;
    private BigDecimal invoiceAmount;
    private BigDecimal invoiceDueAmount;
    
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate invoiceDate;
    
    private BigDecimal paymentAmount;
    
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate paymentDate;
    
    private String bankName;
    
    public static PaymentRecord fromInvoiceRecord(InvoiceRecord invoice, String bankName) {
        return new PaymentRecord(
            invoice.getCustomerNumber(),
            invoice.getInvoiceNumber(),
            invoice.getInvoiceAmount(),
            invoice.getInvoiceDueAmount(),
            invoice.getInvoiceDate(),
            invoice.getPaymentAmount(),
            invoice.getPaymentDate(),
            bankName
        );
    }
}
