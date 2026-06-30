package com.repair.util;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class JwtUtilTest {

    @Autowired
    private JwtUtil jwtUtil;

    @Test
    void testGenerateAndParseToken() {
        String token = jwtUtil.generateToken(1, "admin", "OWNER", 1);
        assertNotNull(token);
        System.out.println("生成的Token: " + token);

        Claims claims = jwtUtil.parseToken(token);
        assertEquals("1", claims.getSubject());
        assertEquals("admin", claims.get("username"));
        assertEquals("OWNER", claims.get("role"));
        assertEquals(1, claims.get("storeId"));
    }

    @Test
    void testValidateToken() {
        String token = jwtUtil.generateToken(2, "TECH", "TECH", 1);
        assertTrue(jwtUtil.validateToken(token));
    }

    @Test
    void testInvalidToken() {
        assertFalse(jwtUtil.validateToken("invalid-token-string"));
        assertFalse(jwtUtil.validateToken(""));
        assertFalse(jwtUtil.validateToken(null));
    }

    @Test
    void testGetUserId() {
        String token = jwtUtil.generateToken(100, "test", "TECH", 2);
        assertEquals(100, jwtUtil.getUserId(token));
    }

    @Test
    void testGetRole() {
        String token = jwtUtil.generateToken(3, "FINANCE", "FINANCE", 1);
        assertEquals("FINANCE", jwtUtil.getRole(token));
    }
}
