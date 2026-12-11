package com.industrial.monitor;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component
public class DemoSecurityFilter extends OncePerRequestFilter {

    @Value("${DEMO_READ_ONLY:false}")
    private boolean readOnly;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String method = request.getMethod();

        if (readOnly && !method.equals("GET")
                && !method.equals("HEAD")
                && !method.equals("OPTIONS")) {

            response.sendError(403, "Read-only demo");
            return;
        }

        filterChain.doFilter(request, response);
    }
}