package com.invoice.payment.calculator;

import com.invoice.payment.model.EsrdPaymentData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class EsrdPaymentCalculatorTest {
    
    private EsrdPaymentCalculator calculator;
    
    @BeforeEach
    void setUp() {
        calculator = new EsrdPaymentCalculator();
    }
    
    @Test
    void testCalculate2021PaymentWithAllFactors() {
        EsrdPaymentData data = create2021PaymentData();
        data.setPatientAge(25);
        data.setBodySurfaceArea(new BigDecimal("1.75"));
        data.setBodyMassIndex(new BigDecimal("25.0"));
        data.setHasComorbidConditions(false);
        data.setCbsaWageIndex(new BigDecimal("1.0"));
        
        EsrdPaymentCalculator.EsrdPaymentCalculationResult result = calculator.calculatePayment(data);
        
        assertTrue(result.isSuccess());
        assertNotNull(result.getPaymentAmount());
        assertTrue(result.getPaymentAmount().compareTo(BigDecimal.ZERO) > 0);
        assertNull(result.getErrorMessage());
    }
    
    @Test
    void testCalculatePaymentWithNullData() {
        EsrdPaymentCalculator.EsrdPaymentCalculationResult result = calculator.calculatePayment(null);
        
        assertFalse(result.isSuccess());
        assertEquals(BigDecimal.ZERO, result.getPaymentAmount());
        assertNotNull(result.getErrorMessage());
    }
    
    @Test
    void testCalculatePaymentWithNoServiceDate() {
        EsrdPaymentData data = new EsrdPaymentData();
        data.setClaimId("CLAIM001");
        
        EsrdPaymentCalculator.EsrdPaymentCalculationResult result = calculator.calculatePayment(data);
        
        assertFalse(result.isSuccess());
        assertTrue(result.getErrorMessage().contains("Service date is required"));
    }
    
    @Test
    void testAgeAdjustmentUnder18() {
        EsrdPaymentData data = create2021PaymentData();
        data.setPatientAge(15);
        data.setCbsaWageIndex(new BigDecimal("1.0"));
        
        EsrdPaymentCalculator.EsrdPaymentCalculationResult result = calculator.calculatePayment(data);
        
        assertTrue(result.isSuccess());
        assertTrue(result.getPaymentAmount().compareTo(new BigDecimal("240.00")) > 0);
    }
    
    @Test
    void testAgeAdjustment80Plus() {
        EsrdPaymentData data = create2021PaymentData();
        data.setPatientAge(85);
        data.setCbsaWageIndex(new BigDecimal("1.0"));
        
        EsrdPaymentCalculator.EsrdPaymentCalculationResult result = calculator.calculatePayment(data);
        
        assertTrue(result.isSuccess());
        assertTrue(result.getPaymentAmount().compareTo(new BigDecimal("240.00")) < 0);
    }
    
    @Test
    void testBSAAdjustmentLow() {
        EsrdPaymentData data = create2021PaymentData();
        data.setPatientAge(25);
        data.setBodySurfaceArea(new BigDecimal("1.40"));
        data.setCbsaWageIndex(new BigDecimal("1.0"));
        
        EsrdPaymentCalculator.EsrdPaymentCalculationResult result = calculator.calculatePayment(data);
        
        assertTrue(result.isSuccess());
        assertNotNull(result.getPaymentAmount());
    }
    
    @Test
    void testBSAAdjustmentHigh() {
        EsrdPaymentData data = create2021PaymentData();
        data.setPatientAge(25);
        data.setBodySurfaceArea(new BigDecimal("2.10"));
        data.setCbsaWageIndex(new BigDecimal("1.0"));
        
        EsrdPaymentCalculator.EsrdPaymentCalculationResult result = calculator.calculatePayment(data);
        
        assertTrue(result.isSuccess());
        assertNotNull(result.getPaymentAmount());
    }
    
    @Test
    void testBMIAdjustmentLow() {
        EsrdPaymentData data = create2021PaymentData();
        data.setPatientAge(25);
        data.setBodyMassIndex(new BigDecimal("17.0"));
        data.setCbsaWageIndex(new BigDecimal("1.0"));
        
        EsrdPaymentCalculator.EsrdPaymentCalculationResult result = calculator.calculatePayment(data);
        
        assertTrue(result.isSuccess());
        assertNotNull(result.getPaymentAmount());
    }
    
    @Test
    void testBMIAdjustmentHigh() {
        EsrdPaymentData data = create2021PaymentData();
        data.setPatientAge(25);
        data.setBodyMassIndex(new BigDecimal("35.0"));
        data.setCbsaWageIndex(new BigDecimal("1.0"));
        
        EsrdPaymentCalculator.EsrdPaymentCalculationResult result = calculator.calculatePayment(data);
        
        assertTrue(result.isSuccess());
        assertNotNull(result.getPaymentAmount());
    }
    
    @Test
    void testComorbidAdjustment() {
        EsrdPaymentData data = create2021PaymentData();
        data.setPatientAge(25);
        data.setHasComorbidConditions(true);
        data.setCbsaWageIndex(new BigDecimal("1.0"));
        
        EsrdPaymentCalculator.EsrdPaymentCalculationResult result = calculator.calculatePayment(data);
        
        assertTrue(result.isSuccess());
        assertTrue(result.getPaymentAmount().compareTo(new BigDecimal("240.00")) > 0);
    }
    
    @Test
    void testWageIndexAdjustment() {
        EsrdPaymentData data = create2021PaymentData();
        data.setPatientAge(25);
        data.setCbsaWageIndex(new BigDecimal("1.2"));
        
        EsrdPaymentCalculator.EsrdPaymentCalculationResult result = calculator.calculatePayment(data);
        
        assertTrue(result.isSuccess());
        assertTrue(result.getPaymentAmount().compareTo(new BigDecimal("240.00")) > 0);
    }
    
    @Test
    void testLegacyPaymentCalculation() {
        EsrdPaymentData data = new EsrdPaymentData();
        data.setClaimId("CLAIM001");
        data.setServiceDate(LocalDate.of(2020, 6, 15));
        data.setPatientAge(25);
        data.setCbsaCode("12345");
        
        EsrdPaymentCalculator.EsrdPaymentCalculationResult result = calculator.calculatePayment(data);
        
        assertTrue(result.isSuccess());
        assertNotNull(result.getPaymentAmount());
        assertTrue(result.getPaymentAmount().compareTo(BigDecimal.ZERO) > 0);
    }
    
    @Test
    void testLaborAndNonLaborAmountsCalculated() {
        EsrdPaymentData data = create2021PaymentData();
        data.setPatientAge(25);
        data.setCbsaWageIndex(new BigDecimal("1.0"));
        
        EsrdPaymentCalculator.EsrdPaymentCalculationResult result = calculator.calculatePayment(data);
        
        assertTrue(result.isSuccess());
        assertNotNull(data.getLaborAmount());
        assertNotNull(data.getNonLaborAmount());
        assertNotNull(data.getBaseWageAmount());
        assertTrue(data.getLaborAmount().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(data.getNonLaborAmount().compareTo(BigDecimal.ZERO) > 0);
    }
    
    private EsrdPaymentData create2021PaymentData() {
        EsrdPaymentData data = new EsrdPaymentData();
        data.setClaimId("CLAIM001");
        data.setServiceDate(LocalDate.of(2021, 6, 15));
        data.setPatientAge(25);
        data.setBodySurfaceArea(new BigDecimal("1.75"));
        data.setBodyMassIndex(new BigDecimal("25.0"));
        data.setHasComorbidConditions(false);
        data.setCbsaCode("12345");
        data.setCbsaWageIndex(new BigDecimal("1.0"));
        return data;
    }
}
