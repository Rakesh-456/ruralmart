package com.ruralmart.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;

// Fired whenever an unauthenticated request hits a protected endpoint
// (missing/invalid/expired JWT, or disabled-account JWT rejected by
// JwtAuthenticationFilter). Returns a clean 401 JSON body instead of
// Spring Security/servlet-container default error pages.
//
// Builds the JSON body manually rather than via an ObjectMapper: Spring
// Boot 4 ships Jackson 3's databind under tools.jackson.databind (the old
// com.fasterxml.jackson.databind ObjectMapper isn't guaranteed on the
// classpath), and the response body here is a small fixed shape, so
// there's nothing to gain from a mapper dependency either way.
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        String json = """
                {"timestamp":"%s","status":401,"error":"Unauthorized","message":"Authentication is required to access this resource","path":"%s"}""".formatted(
                Instant.now().toString(),
                escape(request.getRequestURI())
        );

        response.getWriter().write(json);
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}