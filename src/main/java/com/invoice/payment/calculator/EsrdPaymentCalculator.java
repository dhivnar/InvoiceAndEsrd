package com.invoice.payment.calculator;

import com.invoice.payment.model.EsrdPaymentData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class EsrdPaymentCalculator {
    private static final Logger logger = LoggerFactory.getLogger(EsrdPaymentCalculator.class);
    
    private static final int DECIMAL_SCALE = 2;
    private static final BigDecimal BASE_RATE_2021 = new BigDecimal("240.00");
    private static final BigDecimal LABOR_SHARE = new BigDecimal("0.576");
    private static final BigDecimal NON_LABOR_SHARE = new BigDecimal("0.424");
    
    private static final BigDecimal AGE_ADJUSTMENT_UNDER_18 = new BigDecimal("1.235");
    private static final BigDecimal AGE_ADJUSTMENT_18_44 = new BigDecimal("1.000");
    private static final BigDecimal AGE_ADJUSTMENT_45_59 = new BigDecimal("0.989");
    private static final BigDecimal AGE_ADJUSTMENT_60_69 = new BigDecimal("0.972");
    private static final BigDecimal AGE_ADJUSTMENT_70_79 = new BigDecimal("0.950");
    private static final BigDecimal AGE_ADJUSTMENT_80_PLUS = new BigDecimal("0.925");
    
    private static final BigDecimal BSA_LOW_THRESHOLD = new BigDecimal("1.50");
    private static final BigDecimal BSA_HIGH_THRESHOLD = new BigDecimal("2.00");
    private static final BigDecimal BSA_LOW_ADJUSTMENT = new BigDecimal("0.950");
    private static final BigDecimal BSA_HIGH_ADJUSTMENT = new BigDecimal("1.050");
    
    private static final BigDecimal BMI_LOW_THRESHOLD = new BigDecimal("18.5");
    private static final BigDecimal BMI_HIGH_THRESHOLD = new BigDecimal("30.0");
    private static final BigDecimal BMI_LOW_ADJUSTMENT = new BigDecimal("0.975");
    private static final BigDecimal BMI_HIGH_ADJUSTMENT = new BigDecimal("1.025");
    
    private static final BigDecimal COMORBID_ADJUSTMENT = new BigDecimal("1.150");

    public EsrdPaymentCalculationResult calculatePayment(EsrdPaymentData data) {
        if (data == null) {
            logger.error("Cannot calculate payment for null ESRD data");
            return new EsrdPaymentCalculationResult(false, BigDecimal.ZERO, "ESRD data is null");
        }

        try {
            if (data.getServiceDate() == null) {
                return new EsrdPaymentCalculationResult(false, BigDecimal.ZERO, 
                    "Service date is required");
            }

            int serviceYear = data.getServiceDate().getYear();
            
            if (serviceYear < 2021) {
                logger.warn("Service year {} is before 2021, using legacy calculation", serviceYear);
                return calculateLegacyPayment(data);
            } else {
                return calculate2021Payment(data);
            }
            
        } catch (Exception e) {
            logger.error("Error calculating ESRD payment for claim {}: {}", 
                data.getClaimId(), e.getMessage(), e);
            return new EsrdPaymentCalculationResult(false, BigDecimal.ZERO, e.getMessage());
        }
    }

    private EsrdPaymentCalculationResult calculate2021Payment(EsrdPaymentData data) {
        logger.info("Calculating 2021+ ESRD payment for claim {}", data.getClaimId());
        
        BigDecimal baseRate = BASE_RATE_2021;
        
        BigDecimal ageAdjustment = calculateAgeAdjustment(data.getPatientAge());
        BigDecimal bsaAdjustment = calculateBSAAdjustment(data.getBodySurfaceArea());
        BigDecimal bmiAdjustment = calculateBMIAdjustment(data.getBodyMassIndex());
        BigDecimal comorbidAdjustment = data.isHasComorbidConditions() ? 
            COMORBID_ADJUSTMENT : BigDecimal.ONE;
        
        BigDecimal bundledFactor = ageAdjustment
            .multiply(bsaAdjustment)
            .multiply(bmiAdjustment)
            .multiply(comorbidAdjustment);
        
        logger.debug("Bundled factors - Age: {}, BSA: {}, BMI: {}, Comorbid: {}, Total: {}", 
            ageAdjustment, bsaAdjustment, bmiAdjustment, comorbidAdjustment, bundledFactor);
        
        BigDecimal adjustedBaseRate = baseRate.multiply(bundledFactor);
        
        BigDecimal wageIndex = data.getCbsaWageIndex() != null ? 
            data.getCbsaWageIndex() : BigDecimal.ONE;
        
        BigDecimal laborAmount = adjustedBaseRate
            .multiply(LABOR_SHARE)
            .multiply(wageIndex);
        
        BigDecimal nonLaborAmount = adjustedBaseRate
            .multiply(NON_LABOR_SHARE);
        
        BigDecimal baseWageAmount = laborAmount.add(nonLaborAmount);
        
        BigDecimal finalPaymentAmount = baseWageAmount.setScale(DECIMAL_SCALE, RoundingMode.HALF_UP);
        
        data.setLaborAmount(laborAmount.setScale(DECIMAL_SCALE, RoundingMode.HALF_UP));
        data.setNonLaborAmount(nonLaborAmount.setScale(DECIMAL_SCALE, RoundingMode.HALF_UP));
        data.setBaseWageAmount(baseWageAmount.setScale(DECIMAL_SCALE, RoundingMode.HALF_UP));
        data.setFinalPaymentAmount(finalPaymentAmount);
        
        logger.info("Calculated ESRD payment {} for claim {} (labor: {}, non-labor: {})", 
            finalPaymentAmount, data.getClaimId(), data.getLaborAmount(), data.getNonLaborAmount());
        
        return new EsrdPaymentCalculationResult(true, finalPaymentAmount, null);
    }

    private EsrdPaymentCalculationResult calculateLegacyPayment(EsrdPaymentData data) {
        logger.info("Calculating legacy ESRD payment for claim {}", data.getClaimId());
        
        BigDecimal legacyBaseRate = new BigDecimal("230.00");
        BigDecimal ageAdjustment = calculateAgeAdjustment(data.getPatientAge());
        BigDecimal adjustedAmount = legacyBaseRate.multiply(ageAdjustment);
        BigDecimal finalPaymentAmount = adjustedAmount.setScale(DECIMAL_SCALE, RoundingMode.HALF_UP);
        
        data.setFinalPaymentAmount(finalPaymentAmount);
        
        logger.info("Calculated legacy ESRD payment {} for claim {}", 
            finalPaymentAmount, data.getClaimId());
        
        return new EsrdPaymentCalculationResult(true, finalPaymentAmount, null);
    }

    private BigDecimal calculateAgeAdjustment(int age) {
        if (age < 18) {
            return AGE_ADJUSTMENT_UNDER_18;
        } else if (age <= 44) {
            return AGE_ADJUSTMENT_18_44;
        } else if (age <= 59) {
            return AGE_ADJUSTMENT_45_59;
        } else if (age <= 69) {
            return AGE_ADJUSTMENT_60_69;
        } else if (age <= 79) {
            return AGE_ADJUSTMENT_70_79;
        } else {
            return AGE_ADJUSTMENT_80_PLUS;
        }
    }

    private BigDecimal calculateBSAAdjustment(BigDecimal bsa) {
        if (bsa == null) {
            return BigDecimal.ONE;
        }
        
        if (bsa.compareTo(BSA_LOW_THRESHOLD) < 0) {
            return BSA_LOW_ADJUSTMENT;
        } else if (bsa.compareTo(BSA_HIGH_THRESHOLD) > 0) {
            return BSA_HIGH_ADJUSTMENT;
        } else {
            return BigDecimal.ONE;
        }
    }

    private BigDecimal calculateBMIAdjustment(BigDecimal bmi) {
        if (bmi == null) {
            return BigDecimal.ONE;
        }
        
        if (bmi.compareTo(BMI_LOW_THRESHOLD) < 0) {
            return BMI_LOW_ADJUSTMENT;
        } else if (bmi.compareTo(BMI_HIGH_THRESHOLD) > 0) {
            return BMI_HIGH_ADJUSTMENT;
        } else {
            return BigDecimal.ONE;
        }
    }

    public static class EsrdPaymentCalculationResult {
        private final boolean success;
        private final BigDecimal paymentAmount;
        private final String errorMessage;

        public EsrdPaymentCalculationResult(boolean success, BigDecimal paymentAmount, 
                                           String errorMessage) {
            this.success = success;
            this.paymentAmount = paymentAmount;
            this.errorMessage = errorMessage;
        }

        public boolean isSuccess() {
            return success;
        }

        public BigDecimal getPaymentAmount() {
            return paymentAmount;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        @Override
        public String toString() {
            return "EsrdPaymentCalculationResult{" +
                    "success=" + success +
                    ", paymentAmount=" + paymentAmount +
                    ", errorMessage='" + errorMessage + '\'' +
                    '}';
        }
    }
}
