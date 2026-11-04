package web.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.UUID;

public final class Sessions {
    public Long userId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (Long) session.getAttribute("userId");
    }

    public String csrfToken(HttpServletRequest request) {
        HttpSession session = request.getSession();
        synchronized (session) {
            String token = (String) session.getAttribute("csrf");
            if (token == null) {
                token = UUID.randomUUID().toString();
                session.setAttribute("csrf", token);
            }
            return token;
        }
    }

    public boolean validCsrf(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute("csrf") != null
                && session.getAttribute("csrf").equals(request.getParameter("csrf"));
    }
}
