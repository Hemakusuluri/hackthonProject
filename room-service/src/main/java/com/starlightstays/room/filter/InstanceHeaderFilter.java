package com.starlightstays.room.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.InetAddress;

@Component
public class InstanceHeaderFilter extends OncePerRequestFilter {

    @Value("${server.port:8082}")
    private String serverPort;

    @Value("${HOSTNAME:}")
    private String envHostname;

    private String cachedHostPort;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        if (cachedHostPort == null) {
            String host = (!envHostname.isBlank()) ? envHostname : getLocalHostname();
            cachedHostPort = host + ":" + serverPort;
        }

        response.setHeader("X-Served-By", cachedHostPort);
        filterChain.doFilter(request, response);
    }

    private String getLocalHostname() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "localhost";
        }
    }
}
