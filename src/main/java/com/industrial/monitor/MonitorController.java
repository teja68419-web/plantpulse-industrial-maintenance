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

    @Value("${DEMO_ALLOW_FAULTS:false}")
    private boolean allowFaults;

    private long lastFaultAt = 0;

    private synchronized boolean permitFault() {
        long now = System.currentTimeMillis();

        if (now - lastFaultAt < 30000L) {
            return false;
        }

        lastFaultAt = now;
        return true;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String method = request.getMethod();
        String path = request.getRequestURI();

        if (readOnly
                && !method.equals("GET")
                && !method.equals("HEAD")
                && !method.equals("OPTIONS")) {

            boolean faultRequest =
                    method.equals("POST")
                    && path.matches(
                        "/api/equipment/[A-Z0-9-]{1,32}/fault");

            if (allowFaults && faultRequest) {
                if (!permitFault()) {
                    response.setHeader("Retry-After", "30");
                    response.sendError(429, "Wait 30 seconds");
                    return;
                }

                filterChain.doFilter(request, response);
                return;
            }

            response.sendError(403, "Read-only demo");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
