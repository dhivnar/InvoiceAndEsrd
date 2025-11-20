package com.invoice.payment.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public class InvoiceRecord {
    private String customerNumber;
    private String invoiceNumber;
    private BigDecimal invoiceAmount;
    private BigDecimal invoiceDueAmount;
    private LocalDate invoiceDate;
    private BigDecimal paymentAmount;
    private LocalDate paymentDate;

    public InvoiceRecord() {
    }

    public InvoiceRecord(String customerNumber, String invoiceNumber, 
                        BigDecimal invoiceAmount, BigDecimal invoiceDueAmount,
                        LocalDate invoiceDate, BigDecimal paymentAmount, 
                        LocalDate paymentDate) {
        this.customerNumber = customerNumber;
        this.invoiceNumber = invoiceNumber;
        this.invoiceAmount = invoiceAmount;
        this.invoiceDueAmount = invoiceDueAmount;
        this.invoiceDate = invoiceDate;
        this.paymentAmount = paymentAmount;
        this.paymentDate = paymentDate;
    }

    public String getCustomerNumber() {
        return customerNumber;
    }

    public void setCustomerNumber(String customerNumber) {
        this.customerNumber = customerNumber;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public BigDecimal getInvoiceAmount() {
        return invoiceAmount;
    }

    public void setInvoiceAmount(BigDecimal invoiceAmount) {
        this.invoiceAmount = invoiceAmount;
    }

    public BigDecimal getInvoiceDueAmount() {
        return invoiceDueAmount;
    }

    public void setInvoiceDueAmount(BigDecimal invoiceDueAmount) {
        this.invoiceDueAmount = invoiceDueAmount;
    }

    public LocalDate getInvoiceDate() {
        return invoiceDate;
    }

    public void setInvoiceDate(LocalDate invoiceDate) {
        this.invoiceDate = invoiceDate;
    }

    public BigDecimal getPaymentAmount() {
        return paymentAmount;
    }

    public void setPaymentAmount(BigDecimal paymentAmount) {
        this.paymentAmount = paymentAmount;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InvoiceRecord that = (InvoiceRecord) o;
        return Objects.equals(customerNumber, that.customerNumber) &&
               Objects.equals(invoiceNumber, that.invoiceNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(customerNumber, invoiceNumber);
    }

    @Override
    public String toString() {
        return "InvoiceRecord{" +
                "customerNumber='" + customerNumber + '\'' +
                ", invoiceNumber='" + invoiceNumber + '\'' +
                ", invoiceAmount=" + invoiceAmount +
                ", invoiceDueAmount=" + invoiceDueAmount +
                ", invoiceDate=" + invoiceDate +
                ", paymentAmount=" + paymentAmount +
                ", paymentDate=" + paymentDate +
                '}';
    }
}
