package com.carrental.system.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
	    String uri = request.getRequestURI();
	    
	    // Allow static resources AND auth pages AND root
	    if (uri.contains("/css/") || uri.contains("/js/") || uri.contains("/images/") ||
	        uri.equals("/login") || uri.equals("/signup") || uri.equals("/reset") || uri.equals("/") ||
	        uri.startsWith("/login") || uri.startsWith("/signup") || uri.startsWith("/reset")) {
	        return true;
	    }
	    
	    HttpSession session = request.getSession(false);
	    if (session != null && session.getAttribute("user") != null) {
	        return true;
	    }
	    
	    // Redirect to login (avoid redirecting if already on login page)
	    if (!uri.equals("/login")) {
	        response.sendRedirect("/login");
	        return false;
	    }
	    return true;
	}
}