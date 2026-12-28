package org.pahappa.kimwanyi.web.filter;

import org.pahappa.kimwanyi.application.AuthResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Prevents unauthenticated access to member and admin pages.
 * Also enforces role-based routing: members cannot access /admin/* and vice versa.
 */
@WebFilter(urlPatterns = {"/member/*", "/admin/*"})
public class AuthFilter implements Filter {

    private static final Logger logger = LoggerFactory.getLogger(AuthFilter.class);

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        HttpSession session = req.getSession(false);
        AuthResult currentUser = null;
        if (session != null) {
            // LoginBean is @SessionScoped; retrieve the stored user from the session map
            Object loginBean = session.getAttribute("loginBean");
            if (loginBean instanceof org.pahappa.kimwanyi.web.bean.LoginBean) {
                currentUser = ((org.pahappa.kimwanyi.web.bean.LoginBean) loginBean).getCurrentUser();
            }
        }

        String requestURI = req.getRequestURI();
        String contextPath = req.getContextPath();

        if (currentUser == null) {
            logger.warn("Unauthorized access attempt to {}. Redirecting to login.", requestURI);
            // Not logged in - redirect to login
            res.sendRedirect(contextPath + "/login.xhtml");
            return;
        }

        boolean isAdminPage = requestURI.startsWith(contextPath + "/admin/");
        boolean isMemberPage = requestURI.startsWith(contextPath + "/member/");

        if (isAdminPage && currentUser.getRole() != AuthResult.Role.ADMIN) {
            logger.warn("Forbidden access attempt. User {} (Role: {}) tried to access admin page {}.", 
                    currentUser.getDisplayName(), currentUser.getRole(), requestURI);
            res.sendRedirect(contextPath + "/member/dashboard.xhtml");
            return;
        }
        if (isMemberPage && currentUser.getRole() != AuthResult.Role.MEMBER) {
            logger.warn("Forbidden access attempt. User {} (Role: {}) tried to access member page {}.", 
                    currentUser.getDisplayName(), currentUser.getRole(), requestURI);
            res.sendRedirect(contextPath + "/admin/dashboard.xhtml");
            return;
        }

        // Disable browser caching for protected pages
        res.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        res.setHeader("Pragma", "no-cache");
        res.setDateHeader("Expires", 0);

        chain.doFilter(request, response);
    }
}
