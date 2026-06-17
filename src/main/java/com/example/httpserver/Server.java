package com.example.httpserver;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Server {
    private static final Logger logger = LoggerFactory.getLogger(Server.class);
    private static final int THREAD_POOL_SIZE = 64;

    private final Map<String, Map<String, Handler>> handlers = new ConcurrentHashMap<>();
    private final ExecutorService threadPool = Executors.newFixedThreadPool(THREAD_POOL_SIZE);

    private volatile boolean running = false;

    public Server() {
        // Инициализируем карту для каждого HTTP метода
        handlers.put("GET", new ConcurrentHashMap<>());
        handlers.put("POST", new ConcurrentHashMap<>());
        handlers.put("PUT", new ConcurrentHashMap<>());
        handlers.put("DELETE", new ConcurrentHashMap<>());
        handlers.put("HEAD", new ConcurrentHashMap<>());
        handlers.put("OPTIONS", new ConcurrentHashMap<>());
        handlers.put("PATCH", new ConcurrentHashMap<>());
    }

    /**
     * Добавляет обработчик для указанного метода и пути
     */
    public void addHandler(String method, String path, Handler handler) {
        String methodUpper = method.toUpperCase();
        Map<String, Handler> methodHandlers = handlers.get(methodUpper);
        if (methodHandlers == null) {
            throw new IllegalArgumentException("Unsupported HTTP method: " + method);
        }
        methodHandlers.put(path, handler);
        logger.info("Registered handler for {} {}", methodUpper, path);
    }

    /**
     * Находит обработчик для запроса
     * Поиск осуществляется по пути без параметров
     */
    private Handler findHandler(Request request) {
        Map<String, Handler> methodHandlers = handlers.get(request.getMethod());
        if (methodHandlers == null) {
            return null;
        }
        // Ищем обработчик по пути (без query параметров)
        return methodHandlers.get(request.getPath());
    }

    /**
     * Запускает сервер на указанном порту
     */
    public void listen(int port) throws IOException {
        running = true;
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            logger.info("Server started on port {}", port);

            while (running) {
                try {
                    Socket socket = serverSocket.accept();
                    threadPool.submit(() -> handleConnection(socket));
                } catch (IOException e) {
                    if (running) {
                        logger.error("Error accepting connection", e);
                    }
                }
            }
        } catch (IOException e) {
            logger.error("Error starting server", e);
            throw e;
        } finally {
            threadPool.shutdown();
            logger.info("Server stopped");
        }
    }

    /**
     * Останавливает сервер
     */
    public void stop() {
        running = false;
        threadPool.shutdown();
    }

    /**
     * Обрабатывает одно подключение
     */
    private void handleConnection(Socket socket) {
        logger.debug("Handling connection from {}", socket.getRemoteSocketAddress());

        try (socket;
             BufferedOutputStream out = new BufferedOutputStream(socket.getOutputStream())) {

            // Парсим запрос
            Request request = Request.parse(socket.getInputStream());
            logger.debug("Received request: {}", request);

            // Ищем обработчик
            Handler handler = findHandler(request);

            if (handler == null) {
                // Если обработчик не найден, возвращаем 404
                sendNotFound(out);
            } else {
                // Вызываем обработчик
                handler.handle(request, out);
                out.flush();
            }

        } catch (IOException e) {
            logger.error("Error handling connection from {}", socket.getRemoteSocketAddress(), e);
        } catch (Exception e) {
            logger.error("Unexpected error handling connection", e);
        }
    }

    /**
     * Отправляет ответ 404 Not Found
     */
    private void sendNotFound(BufferedOutputStream out) throws IOException {
        String response = "HTTP/1.1 404 Not Found\r\n" +
                "Content-Type: text/plain\r\n" +
                "Content-Length: 13\r\n" +
                "Connection: close\r\n" +
                "\r\n" +
                "404 Not Found";
        out.write(response.getBytes());
        out.flush();
    }
}