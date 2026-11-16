package web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import web.http.Controller;
import web.routing.Routes;
import web.view.Views;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet(urlPatterns = {"/", "/calculator", "/login", "/logout", "/operations", "/operations/*",
        "/budgets", "/budgets/*", "/statistics", "/portfolio", "/portfolio/*"}, loadOnStartup = 1)
public final class FrontServlet extends HttpServlet {
    private Routes routes;
    private final Views views = new Views();

    @Override
    public void init() {
        routes = new Routes();
    }

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String path = request.getServletPath();
        if (request.getPathInfo() != null) {
            path += request.getPathInfo();
        }
        Controller controller = routes.find(request.getMethod(), path);
        if (controller == null) {
            if (routes.containsPath(path)) {
                response.setHeader("Allow", routes.find("POST", path) == null ? "GET" : routes.find("GET", path) == null ? "POST" : "GET, POST");
                error(request, response, 405, "Этот способ обращения к странице не поддерживается");
            } else {
                error(request, response, 404, "Страница не найдена");
            }
            return;
        }
        try {
            controller.handle(request, response);
        } catch (IllegalArgumentException exception) {
            error(request, response, 400, exception.getMessage());
        } catch (SQLException exception) {
            getServletContext().log("Database request failed", exception);
            error(request, response, 503, "Не удалось выполнить запрос к базе данных. Проверьте её доступность и настройки подключения.");
        } catch (Exception exception) {
            getServletContext().log("Request failed", exception);
            error(request, response, 500, "Не удалось обработать запрос. Попробуйте ещё раз.");
        }
    }

    private void error(HttpServletRequest request, HttpServletResponse response, int status, String message)
            throws ServletException, IOException {
        if (!response.isCommitted()) {
            response.setStatus(status);
            request.setAttribute("error", message);
            views.render(request, response, "error");
        }
    }
}
