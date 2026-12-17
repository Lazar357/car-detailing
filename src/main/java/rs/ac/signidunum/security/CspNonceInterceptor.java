package rs.ac.signidunum.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

/**
 * Generates a per-request CSP nonce, exposes it to Thymeleaf templates,
 * and sets the matching Content-Security-Policy response header.
 */
@Component
public class CspNonceInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String uri = request.getRequestURI();
        if (!isHtmlRoute(uri)) {
            return true;
        }

        String nonce = CspNonce.generate();
        request.setAttribute(CspNonce.REQUEST_ATTRIBUTE, nonce);
        response.setHeader(CspNonce.HEADER_NAME, CspNonce.policy(nonce));

        // HTML responses containing nonces must not be cached.
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);
        return true;
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
                           ModelAndView modelAndView) {
        if (modelAndView == null || modelAndView.getViewName() == null) {
            return;
        }
        if (modelAndView.getViewName().startsWith("redirect:")) {
            return;
        }
        Object nonce = request.getAttribute(CspNonce.REQUEST_ATTRIBUTE);
        if (nonce != null && !modelAndView.getModel().containsKey(CspNonce.REQUEST_ATTRIBUTE)) {
            modelAndView.addObject(CspNonce.REQUEST_ATTRIBUTE, nonce);
        }
    }

    private boolean isHtmlRoute(String uri) {
        if (uri == null) return false;
        if (uri.startsWith("/api/")) return false;
        if (uri.startsWith("/css/") || uri.startsWith("/js/") || uri.startsWith("/pictures/")
                || uri.startsWith("/fontawesome") || uri.startsWith("/bootstrap-5.3.9-dist/")
                || uri.startsWith("/webfonts/")) {
            return false;
        }
        // treat extension-less routes and .html routes as HTML
        return !uri.contains(".") || uri.endsWith(".html");
    }
}
