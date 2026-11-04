package web.controller;

import auth.Passwords;
import auth.Users;
import db.Database;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import web.http.Parameters;
import web.view.Views;
import java.sql.SQLException;

public final class AuthController {
    private final Users users = new Users(new Database(), new Passwords());
    private final Parameters parameters = new Parameters();
    private final Views views = new Views();

    public void show(HttpServletRequest request, HttpServletResponse response) throws Exception {
        views.render(request, response, "login");
    }

    public void login(HttpServletRequest request, HttpServletResponse response) throws Exception {
        try {
            boolean register = "register".equals(parameters.text(request, "action"));
            String email = parameters.text(request, "email");
            String password = request.getParameter("password");
            long userId = register ? users.register(email, password) : users.authenticate(email, password);
            HttpSession previous = request.getSession(false);
            if (previous != null) {
                previous.invalidate();
            }
            HttpSession session = request.getSession(true);
            session.setAttribute("userId", userId);
            session.setAttribute("email", email);
            views.redirect(request, response, "/operations");
        } catch (IllegalArgumentException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("error", exception.getMessage());
            show(request, response);
        } catch (SQLException exception) {
            if (exception.getErrorCode() != 1062) {
                throw exception;
            }
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            request.setAttribute("error", "Пользователь с такой почтой уже существует");
            show(request, response);
        }
    }

    public void logout(HttpServletRequest request, HttpServletResponse response) throws Exception {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        views.redirect(request, response, "/login");
    }
}
