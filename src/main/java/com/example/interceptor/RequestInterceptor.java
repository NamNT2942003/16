package com.example.interceptor;

import com.example.filter.TraceIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.UUID;

@Component
public class RequestInterceptor implements HandlerInterceptor {

    private static final String CREATED_BY_INTERCEPTOR_ATTR = "MDC_CREATED_BY_INTERCEPTOR";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (MDC.get(TraceIdFilter.TRACE_ID_KEY) == null) {
            String uuid = UUID.randomUUID().toString();
            MDC.put(TraceIdFilter.TRACE_ID_KEY, uuid);
            response.setHeader(TraceIdFilter.TRACE_ID_HEADER, uuid);
            request.setAttribute(CREATED_BY_INTERCEPTOR_ATTR, Boolean.TRUE);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        if (Boolean.TRUE.equals(request.getAttribute(CREATED_BY_INTERCEPTOR_ATTR))) {
            MDC.remove(TraceIdFilter.TRACE_ID_KEY);
        }
    }
}
