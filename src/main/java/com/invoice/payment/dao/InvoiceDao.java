package com.invoice.payment.dao;

import com.invoice.payment.model.InvoiceRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class InvoiceDao {
    
    private static final Logger logger = LoggerFactory.getLogger(InvoiceDao.class);
    private static final int MAX_INVOICE_ARRAY_SIZE = 3000;
    
    private final JdbcTemplate jdbcTemplate;
    
    public InvoiceDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }
    
    public List<InvoiceRecord> loadInvoiceArray() {
        String sql = "SELECT CUSTOMER_NBR, INVOICE_NBR, INVOICE_DATE, " +
                    "INVOICE_AMT, INVOICE_DUE_AMT FROM INVOICE " +
                    "FETCH FIRST " + MAX_INVOICE_ARRAY_SIZE + " ROWS ONLY";
        
        logger.info("Loading invoice array from database");
        
        List<InvoiceRecord> invoices = jdbcTemplate.query(sql, new InvoiceRowMapper());
        
        logger.info("Loaded {} invoice records into array", invoices.size());
        return invoices;
    }
    
    public boolean invoiceExists(String customerNumber, String invoiceNumber) {
        String sql = "SELECT COUNT(*) FROM INVOICE " +
                    "WHERE CUSTOMER_NBR = ? AND INVOICE_NBR = ?";
        
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, 
            customerNumber, invoiceNumber);
        
        return count != null && count > 0;
    }
    
    private static class InvoiceRowMapper implements RowMapper<InvoiceRecord> {
        @Override
        public InvoiceRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
            InvoiceRecord invoice = new InvoiceRecord();
            invoice.setCustomerNumber(rs.getString("CUSTOMER_NBR"));
            invoice.setInvoiceNumber(rs.getString("INVOICE_NBR"));
            
            var invoiceDate = rs.getDate("INVOICE_DATE");
            invoice.setInvoiceDate(invoiceDate != null ? invoiceDate.toLocalDate() : null);
            
            invoice.setInvoiceAmount(rs.getBigDecimal("INVOICE_AMT"));
            invoice.setInvoiceDueAmount(rs.getBigDecimal("INVOICE_DUE_AMT"));
            
            return invoice;
        }
    }
}
