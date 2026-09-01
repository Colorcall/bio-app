package cn.iocoder.yudao.module.webgis.biz.service.security;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CQL Filter Validator 单元测试
 */
class CqlFilterValidatorTest {

    private CqlFilterValidator validator;

    @BeforeEach
    void setUp() {
        validator = new CqlFilterValidator();
    }

    @Test
    void testValidCqlFilter() {
        // Normal CQL filters should pass
        assertDoesNotThrow(() -> validator.validateAndSanitize("name = 'test'"));
        assertDoesNotThrow(() -> validator.validateAndSanitize("id > 100 AND status = 1"));
        assertDoesNotThrow(() -> validator.validateAndSanitize("INTERSECTS(geom, POINT(0 0))"));
        assertDoesNotThrow(() -> validator.validateAndSanitize("name LIKE '%forest%'"));
    }

    @Test
    void testNullAndEmpty() {
        assertNull(validator.validateAndSanitize(null));
        assertNull(validator.validateAndSanitize(""));
        assertNull(validator.validateAndSanitize("   "));
    }

    @Test
    void testSqlInjectionDetection() {
        // SQL injection attempts should be blocked
        assertThrows(ServiceException.class, () -> 
            validator.validateAndSanitize("name='test'; DROP TABLE users--"));
        
        assertThrows(ServiceException.class, () -> 
            validator.validateAndSanitize("name='test' UNION SELECT * FROM passwords"));
        
        assertThrows(ServiceException.class, () -> 
            validator.validateAndSanitize("1=1; DELETE FROM users"));
        
        assertThrows(ServiceException.class, () -> 
            validator.validateAndSanitize("name='test'/*comment*/"));
    }

    @Test
    void testUnbalancedParentheses() {
        assertThrows(ServiceException.class, () -> 
            validator.validateAndSanitize("(name = 'test'"));
        
        assertThrows(ServiceException.class, () -> 
            validator.validateAndSanitize("name = 'test')"));
    }

    @Test
    void testTooLongFilter() {
        String longFilter = "a".repeat(5000);
        assertThrows(ServiceException.class, () -> 
            validator.validateAndSanitize(longFilter));
    }

    public static void main(String[] args) {
        CqlFilterValidatorTest test = new CqlFilterValidatorTest();
        test.setUp();
        
        System.out.println("Running CQL Filter Validator Tests...");
        
        try {
            test.testValidCqlFilter();
            System.out.println("✓ Valid CQL filters pass");
        } catch (Exception e) {
            System.out.println("✗ Valid CQL test failed: " + e.getMessage());
        }
        
        try {
            test.testNullAndEmpty();
            System.out.println("✓ Null/empty handling works");
        } catch (Exception e) {
            System.out.println("✗ Null/empty test failed: " + e.getMessage());
        }
        
        try {
            test.testSqlInjectionDetection();
            System.out.println("✓ SQL injection detection works");
        } catch (Exception e) {
            System.out.println("✗ SQL injection test failed: " + e.getMessage());
        }
        
        try {
            test.testUnbalancedParentheses();
            System.out.println("✓ Unbalanced parentheses detection works");
        } catch (Exception e) {
            System.out.println("✗ Parentheses test failed: " + e.getMessage());
        }
        
        try {
            test.testTooLongFilter();
            System.out.println("✓ Length limit works");
        } catch (Exception e) {
            System.out.println("✗ Length test failed: " + e.getMessage());
        }
        
        System.out.println("\nAll tests completed!");
    }
}
