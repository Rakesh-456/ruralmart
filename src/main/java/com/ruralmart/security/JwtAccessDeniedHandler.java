package com.ruralmart.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;

// Fired when an authenticated user is missing the authority required for
// an endpoint (e.g. CUSTOMER hitting an ADMIN-only route). Returns a
// clean 403 JSON body. See JwtAuthenticationEntryPoint for why this is
// built manually instead of via an ObjectMapper.
@Component
public class JwtAccessDeniedHandler implements AccessDeniedHandler {

    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        String json = """
                {"timestamp":"%s","status":403,"error":"Forbidden","message":"You do not have permission to access this resource","path":"%s"}""".formatted(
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