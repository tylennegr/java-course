package web.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import web.security.Sessions;
import web.view.Views;
import java.io.IOException;

@WebFilter("/*")
public final class RequestFilter implements Filter {
    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        if (!request.getServletPath().startsWith("/assets/")) {
            response.setHeader("Cache-Control", "no-store");
            if (request.getServletPath().startsWith("/operations") && Sessions.userId(request) == null) {
                Views.redirect(request, response, "/login");
                return;
            }
            if ("POST".equals(request.getMethod()) && !Sessions.validCsrf(request)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                request.setAttribute("error", "Срок действия формы истёк. Обновите страницу и повторите действие.");
                Views.render(request, response, "error");
                return;
            }
            request.setAttribute("csrf", Sessions.csrfToken(request));
        }
        chain.doFilter(request, response);
    }
}
