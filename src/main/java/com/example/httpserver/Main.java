package com.example.httpserver;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        final var server = new Server();

        // Обработчик для корня
        server.addHandler("GET", "/", (request, out) -> {
            String response = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: text/html\r\n" +
                    "Content-Length: 38\r\n" +
                    "Connection: close\r\n" +
                    "\r\n" +
                    "<html><body><h1>Hello World!</h1></body></html>";
            out.write(response.getBytes());
            out.flush();
            logger.info("Handled GET /");
        });

        // Обработчик для /messages с поддержкой параметров
        server.addHandler("GET", "/messages", (request, out) -> {
            // Получаем параметры запроса
            int limit = request.getQueryParamAsInt("limit").orElse(10);
            int offset = request.getQueryParamAsInt("offset").orElse(0);
            String filter = request.getQueryParam("filter").orElse("all");

            // Строим ответ с учетом параметров
            String messages = String.format(
                    "Messages (limit=%d, offset=%d, filter=%s): [Hello, World, Test, Java]",
                    limit, offset, filter
            );

            String response = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: application/json\r\n" +
                    "Content-Length: " + messages.length() + "\r\n" +
                    "Connection: close\r\n" +
                    "\r\n" +
                    messages;
            out.write(response.getBytes());
            out.flush();
            logger.info("Handled GET /messages with params: limit={}, offset={}, filter={}",
                    limit, offset, filter);
        });

        // Обработчик для POST /messages
        server.addHandler("POST", "/messages", (request, out) -> {
            String body = request.getBody();
            String response = "HTTP/1.1 201 Created\r\n" +
                    "Content-Type: application/json\r\n" +
                    "Content-Length: 26\r\n" +
                    "Connection: close\r\n" +
                    "\r\n" +
                    "{\"status\": \"created\"}";
            out.write(response.getBytes());
            out.flush();
            logger.info("Handled POST /messages with body: {}", body);
        });

        // Обработчик для поиска с параметрами
        server.addHandler("GET", "/search", (request, out) -> {
            // Получаем все параметры поиска
            String query = request.getQueryParam("q").orElse("");
            List<String> categories = request.getQueryParams("category");
            int page = request.getQueryParamAsInt("page").orElse(1);
            int size = request.getQueryParamAsInt("size").orElse(10);

            // Формируем результат
            String result = String.format(
                    "Search results for '%s' (page=%d, size=%d, categories=%s)",
                    query, page, size, categories.isEmpty() ? "all" : String.join(", ", categories)
            );

            String response = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: text/plain\r\n" +
                    "Content-Length: " + result.length() + "\r\n" +
                    "Connection: close\r\n" +
                    "\r\n" +
                    result;
            out.write(response.getBytes());
            out.flush();
            logger.info("Handled GET /search with params: q={}, page={}, size={}, categories={}",
                    query, page, size, categories);
        });

        // Обработчик для эхо с параметрами
        server.addHandler("GET", "/echo", (request, out) -> {
            String message = request.getQueryParam("message").orElse("No message provided");
            int repeat = request.getQueryParamAsInt("repeat").orElse(1);
            boolean uppercase = request.hasQueryParam("uppercase");

            String result = message;
            if (uppercase) {
                result = result.toUpperCase();
            }
            result = (result + " ").repeat(repeat).trim();

            String response = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: text/plain\r\n" +
                    "Content-Length: " + result.length() + "\r\n" +
                    "Connection: close\r\n" +
                    "\r\n" +
                    result;
            out.write(response.getBytes());
            out.flush();
            logger.info("Handled GET /echo with params: message={}, repeat={}, uppercase={}",
                    message, repeat, uppercase);
        });

        // Обработчик для отображения всех параметров
        server.addHandler("GET", "/params", (request, out) -> {
            StringBuilder sb = new StringBuilder("All query parameters:\n");
            for (var entry : request.getQueryParams().entrySet()) {
                sb.append(String.format("  %s: %s\n",
                        entry.getKey(),
                        String.join(", ", entry.getValue()))
                );
            }

            String response = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: text/plain\r\n" +
                    "Content-Length: " + sb.length() + "\r\n" +
                    "Connection: close\r\n" +
                    "\r\n" +
                    sb.toString();
            out.write(response.getBytes());
            out.flush();
            logger.info("Handled GET /params");
        });

        try {
            server.listen(9999);
        } catch (IOException e) {
            logger.error("Failed to start server", e);
        }
    }
}