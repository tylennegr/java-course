package api;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public abstract class ApiClient {
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3)).build();

    protected HttpResponse<String> get(URI uri, Duration timeout, Map<String, String> headers)
            throws IOException, InterruptedException {
        return send("GET", uri, timeout, headers, HttpRequest.BodyPublishers.noBody());
    }

    protected CompletableFuture<HttpResponse<String>> getAsync(URI uri, Duration timeout,
                                                               Map<String, String> headers) {
        return sendAsync("GET", uri, timeout, headers, HttpRequest.BodyPublishers.noBody());
    }

    protected HttpResponse<String> post(URI uri, Duration timeout, Map<String, String> headers, String body)
            throws IOException, InterruptedException {
        return send("POST", uri, timeout, headers, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
    }

    protected HttpResponse<String> put(URI uri, Duration timeout, Map<String, String> headers, String body)
            throws IOException, InterruptedException {
        return send("PUT", uri, timeout, headers, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
    }

    protected HttpResponse<String> patch(URI uri, Duration timeout, Map<String, String> headers, String body)
            throws IOException, InterruptedException {
        return send("PATCH", uri, timeout, headers, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
    }

    protected HttpResponse<String> delete(URI uri, Duration timeout, Map<String, String> headers)
            throws IOException, InterruptedException {
        return send("DELETE", uri, timeout, headers, HttpRequest.BodyPublishers.noBody());
    }

    protected HttpResponse<String> head(URI uri, Duration timeout, Map<String, String> headers)
            throws IOException, InterruptedException {
        return send("HEAD", uri, timeout, headers, HttpRequest.BodyPublishers.noBody());
    }

    protected HttpResponse<String> options(URI uri, Duration timeout, Map<String, String> headers)
            throws IOException, InterruptedException {
        return send("OPTIONS", uri, timeout, headers, HttpRequest.BodyPublishers.noBody());
    }

    protected HttpResponse<String> send(String method, URI uri, Duration timeout,
                                        Map<String, String> headers, HttpRequest.BodyPublisher body)
            throws IOException, InterruptedException {
        return client.send(buildRequest(method, uri, timeout, headers, body),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    protected CompletableFuture<HttpResponse<String>> sendAsync(String method, URI uri, Duration timeout,
                                                                Map<String, String> headers,
                                                                HttpRequest.BodyPublisher body) {
        return client.sendAsync(buildRequest(method, uri, timeout, headers, body),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpRequest buildRequest(String method, URI uri, Duration timeout,
                                     Map<String, String> headers, HttpRequest.BodyPublisher body) {
        var builder = HttpRequest.newBuilder(uri).timeout(timeout).method(method, body);
        headers.forEach((name, value) -> builder.header(name, value));
        return builder.build();
    }
}
