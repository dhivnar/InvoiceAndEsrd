package com.invoice.payment.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public class EsrdPaymentData {
    private String claimId;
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

    public EsrdPaymentData() {
    }

    public String getClaimId() {
        return claimId;
    }

    public void setClaimId(String claimId) {
        this.claimId = claimId;
    }

    public LocalDate getServiceDate() {
        return serviceDate;
    }

    public void setServiceDate(LocalDate serviceDate) {
        this.serviceDate = serviceDate;
    }

    public int getPatientAge() {
        return patientAge;
    }

    public void setPatientAge(int patientAge) {
        this.patientAge = patientAge;
    }

    public BigDecimal getBodySurfaceArea() {
        return bodySurfaceArea;
    }

    public void setBodySurfaceArea(BigDecimal bodySurfaceArea) {
        this.bodySurfaceArea = bodySurfaceArea;
    }

    public BigDecimal getBodyMassIndex() {
        return bodyMassIndex;
    }

    public void setBodyMassIndex(BigDecimal bodyMassIndex) {
        this.bodyMassIndex = bodyMassIndex;
    }

    public boolean isHasComorbidConditions() {
        return hasComorbidConditions;
    }

    public void setHasComorbidConditions(boolean hasComorbidConditions) {
        this.hasComorbidConditions = hasComorbidConditions;
    }

    public String getCbsaCode() {
        return cbsaCode;
    }

    public void setCbsaCode(String cbsaCode) {
        this.cbsaCode = cbsaCode;
    }

    public BigDecimal getCbsaWageIndex() {
        return cbsaWageIndex;
    }

    public void setCbsaWageIndex(BigDecimal cbsaWageIndex) {
        this.cbsaWageIndex = cbsaWageIndex;
    }

    public BigDecimal getLaborAmount() {
        return laborAmount;
    }

    public void setLaborAmount(BigDecimal laborAmount) {
        this.laborAmount = laborAmount;
    }

    public BigDecimal getNonLaborAmount() {
        return nonLaborAmount;
    }

    public void setNonLaborAmount(BigDecimal nonLaborAmount) {
        this.nonLaborAmount = nonLaborAmount;
    }

    public BigDecimal getBaseWageAmount() {
        return baseWageAmount;
    }

    public void setBaseWageAmount(BigDecimal baseWageAmount) {
        this.baseWageAmount = baseWageAmount;
    }

    public BigDecimal getFinalPaymentAmount() {
        return finalPaymentAmount;
    }

    public void setFinalPaymentAmount(BigDecimal finalPaymentAmount) {
        this.finalPaymentAmount = finalPaymentAmount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EsrdPaymentData that = (EsrdPaymentData) o;
        return Objects.equals(claimId, that.claimId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(claimId);
    }

    @Override
    public String toString() {
        return "EsrdPaymentData{" +
                "claimId='" + claimId + '\'' +
                ", serviceDate=" + serviceDate +
                ", patientAge=" + patientAge +
                ", bodySurfaceArea=" + bodySurfaceArea +
                ", bodyMassIndex=" + bodyMassIndex +
                ", hasComorbidConditions=" + hasComorbidConditions +
                ", cbsaCode='" + cbsaCode + '\'' +
                ", cbsaWageIndex=" + cbsaWageIndex +
                ", finalPaymentAmount=" + finalPaymentAmount +
                '}';
    }
}
