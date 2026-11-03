package web.http;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@FunctionalInterface
public interface Controller {
    void handle(HttpServletRequest request, HttpServletResponse response) throws Exception;
}
