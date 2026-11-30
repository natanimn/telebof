package io.github.natanimn.telebof;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LocalBotApi implements AutoCloseable {
    public static final String TOKEN = "123456:fake-telebof-token";
    private static final String USER = """
            {"id":1,"is_bot":true,"first_name":"Stub","username":"stub_bot"}
            """;
    private static final String MESSAGE = """
            {"message_id":1,"date":1,"chat":{"id":42,"type":"private"},"photo":[]}
            """;

    private final HttpServer server;
    private final ExecutorService workers = Executors.newVirtualThreadPerTaskExecutor();

    public LocalBotApi(HttpHandler handler) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(workers);
        server.createContext("/", exchange -> {
            try (exchange) {
                handler.handle(exchange);
            }
        });
        server.start();
    }

    public String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    public static String method(HttpExchange exchange) {
        return exchange.getRequestURI().getPath().substring(exchange.getRequestURI().getPath().lastIndexOf('/') + 1);
    }

    public static void reply(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    public static void ok(HttpExchange exchange, String result) throws IOException {
        reply(exchange, 200, "{\"ok\":true,\"result\":" + result + "}");
    }

    public static void standardReply(HttpExchange exchange) throws IOException {
        exchange.getRequestBody().transferTo(java.io.OutputStream.nullOutputStream());
        switch (method(exchange)) {
            case "getMe" -> ok(exchange, USER);
            case "getUpdates", "getMyCommands" -> ok(exchange, "[]");
            case "sendMessage", "sendPhoto", "sendVideo" -> ok(exchange, MESSAGE);
            case "sendMediaGroup" -> ok(exchange, "[" + MESSAGE + "]");
            case "deleteWebhook", "sendChatAction" -> ok(exchange, "true");
            default -> reply(exchange, 404, "{\"ok\":false,\"error_code\":404}");
        }
    }

    @Override
    public void close() {
        server.stop(0);
        workers.shutdownNow();
    }

    public static class Fixture {
        private LocalBotApi server;
        private final List<BotClient> bots = new ArrayList<>();

        @BeforeEach
        protected void startStub() throws IOException {
            server = new LocalBotApi(LocalBotApi::standardReply);
        }

        protected BotClient.Builder localBotBuilder() {
            return new BotClient.Builder(TOKEN).localBotApiUrl(server.url());
        }

        protected BotClient localBot(BotClient.Builder builder) {
            BotClient bot = builder.build();
            bots.add(bot);
            return bot;
        }

        protected BotClient localBot() {
            return localBot(localBotBuilder());
        }

        @AfterEach
        protected void stopStub() {
            bots.forEach(BotClient::close);
            if (server != null) server.close();
        }
    }
}
