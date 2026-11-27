package com.iqac.audit;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.DefaultCorsProcessor;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class CorsTest {
    @Test
    void testCors() throws Exception {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "HEAD", "PATCH"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        DefaultCorsProcessor processor = new DefaultCorsProcessor();
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/auth/login");
        request.addHeader("Origin", "https://audit-alpha-nine.vercel.app");
        request.addHeader("Access-Control-Request-Method", "POST");
        request.addHeader("Access-Control-Request-Headers", "content-type");

        MockHttpServletResponse response = new MockHttpServletResponse();
        boolean result = processor.processRequest(config, request, response);

        System.out.println("Processor result: " + result);
        System.out.println("Response Status: " + response.getStatus());
        System.out.println("Access-Control-Allow-Origin: " + response.getHeader("Access-Control-Allow-Origin"));
        System.out.println("Access-Control-Allow-Credentials: " + response.getHeader("Access-Control-Allow-Credentials"));

        assertTrue(result);
        assertEquals(200, response.getStatus());
        assertEquals("https://audit-alpha-nine.vercel.app", response.getHeader("Access-Control-Allow-Origin"));
        assertEquals("true", response.getHeader("Access-Control-Allow-Credentials"));
    }
}

