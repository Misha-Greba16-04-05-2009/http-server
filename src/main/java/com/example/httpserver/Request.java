package com.example.httpserver;

import org.apache.http.NameValuePair;
import org.apache.http.client.utils.URLEncodedUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class Request {
    private final String method;
    private final String path;
    private final String queryString;
    private final Map<String, String> headers;
    private final String body;
    private final Map<String, List<String>> queryParams;

    private Request(String method, String path, String queryString,
                    Map<String, String> headers, String body,
                    Map<String, List<String>> queryParams) {
        this.method = method;
        this.path = path;
        this.queryString = queryString;
        this.headers = headers;
        this.body = body;
        this.queryParams = queryParams;
    }

    public String getMethod() {
        return method;
    }

    public String getPath() {
        return path;
    }

    public String getQueryString() {
        return queryString;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public String getBody() {
        return body;
    }

    public Map<String, List<String>> getQueryParams() {
        return queryParams;
    }

    /**
     * Получить первый параметр по имени
     */
    public Optional<String> getQueryParam(String name) {
        List<String> values = queryParams.get(name);
        return values != null && !values.isEmpty()
                ? Optional.of(values.get(0))
                : Optional.empty();
    }

    /**
     * Получить все значения параметра по имени
     */
    public List<String> getQueryParams(String name) {
        return queryParams.getOrDefault(name, List.of());
    }

    /**
     * Проверить наличие параметра
     */
    public boolean hasQueryParam(String name) {
        return queryParams.containsKey(name);
    }

    /**
     * Получить параметр как Integer
     */
    public Optional<Integer> getQueryParamAsInt(String name) {
        return getQueryParam(name)
                .map(value -> {
                    try {
                        return Integer.parseInt(value);
                    } catch (NumberFormatException e) {
                        return null;
                    }
                });
    }

    /**
     * Получить параметр как Long
     */
    public Optional<Long> getQueryParamAsLong(String name) {
        return getQueryParam(name)
                .map(value -> {
                    try {
                        return Long.parseLong(value);
                    } catch (NumberFormatException e) {
                        return null;
                    }
                });
    }

    public static Request parse(InputStream inputStream) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));

        // Читаем первую строку запроса
        String requestLine = reader.readLine();
        if (requestLine == null || requestLine.isEmpty()) {
            throw new IOException("Empty request");
        }

        String[] parts = requestLine.split(" ");
        if (parts.length < 2) {
            throw new IOException("Invalid request line: " + requestLine);
        }

        String method = parts[0];
        String fullPath = parts[1];

        // Разделяем путь и query string
        String path;
        String queryString = "";
        int queryIndex = fullPath.indexOf('?');
        if (queryIndex != -1) {
            path = fullPath.substring(0, queryIndex);
            queryString = fullPath.substring(queryIndex + 1);
        } else {
            path = fullPath;
        }

        // Читаем заголовки
        Map<String, String> headers = new HashMap<>();
        String line;
        while (!(line = reader.readLine()).isEmpty()) {
            String[] headerParts = line.split(": ", 2);
            if (headerParts.length == 2) {
                headers.put(headerParts[0], headerParts[1]);
            }
        }

        // Читаем тело запроса, если есть Content-Length
        String body = "";
        if (headers.containsKey("Content-Length")) {
            int contentLength = Integer.parseInt(headers.get("Content-Length"));
            if (contentLength > 0) {
                char[] bodyChars = new char[contentLength];
                int read = reader.read(bodyChars, 0, contentLength);
                if (read > 0) {
                    body = new String(bodyChars, 0, read);
                }
            }
        }

        // Парсим query параметры с помощью URLEncodedUtils
        Map<String, List<String>> queryParams = parseQueryString(queryString);

        return new Request(method, path, queryString, headers, body, queryParams);
    }

    /**
     * Парсит query string в Map<String, List<String>>
     */
    private static Map<String, List<String>> parseQueryString(String queryString) {
        if (queryString == null || queryString.isEmpty()) {
            return new HashMap<>();
        }

        try {
            URI uri = new URI(null, null, null, -1, null, queryString, null);
            List<NameValuePair> params = URLEncodedUtils.parse(uri, StandardCharsets.UTF_8);

            return params.stream()
                    .collect(Collectors.groupingBy(
                            NameValuePair::getName,
                            Collectors.mapping(NameValuePair::getValue, Collectors.toList())
                    ));
        } catch (URISyntaxException e) {
            // Если не удалось распарсить, возвращаем пустую карту
            return new HashMap<>();
        }
    }

    @Override
    public String toString() {
        return "Request{" +
                "method='" + method + '\'' +
                ", path='" + path + '\'' +
                ", queryString='" + queryString + '\'' +
                ", headers=" + headers +
                ", body='" + body + '\'' +
                ", queryParams=" + queryParams +
                '}';
    }
}