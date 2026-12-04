package com.yourname.ledger.idempotency;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class IdempotencyKeyFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        boolean isTransferPost = "POST".equalsIgnoreCase(request.getMethod())
                && "/api/transfers".equals(request.getRequestURI());

        if (isTransferPost) {
            String key = request.getHeader("Idempotency-Key");
            if (key == null || key.isBlank() || key.length() > 128) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.setContentType("application/json");
                response.getWriter().write(
                        "{\"code\":\"MISSING_IDEMPOTENCY_KEY\",\"message\":\"Idempotency-Key header required\"}");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}