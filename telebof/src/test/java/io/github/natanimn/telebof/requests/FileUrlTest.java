package io.github.natanimn.telebof.requests;

import com.sun.net.httpserver.HttpServer;
import io.github.natanimn.telebof.exceptions.TelegramError;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class FileUrlTest {
    private static final String TOKEN = "123456:AAbbCC";
    private static final String FILE_PATH = "photos/file_0.jpg";

    @Test
    void defaultUrlIsUsed() {
        Api api = new Api(TOKEN, false, null, null);

        assertEquals("https://api.telegram.org/file/bot" + TOKEN + "/" + FILE_PATH,
                api.buildFileUrl(FILE_PATH).toString());
    }

    @Test
    void customUrlWithPortIsUsed() {
        Api api = new Api(TOKEN, false, null, "http://localhost:8081");

        assertEquals("http://localhost:8081/file/bot" + TOKEN + "/" + FILE_PATH,
                api.buildFileUrl(FILE_PATH).toString());
    }

    @Test
    void customUrlWithPathPrefixIsUsed() {
        Api api = new Api(TOKEN, false, null, "http://localhost:8081/prefix");

        assertEquals("http://localhost:8081/prefix/file/bot" + TOKEN + "/" + FILE_PATH,
                api.buildFileUrl(FILE_PATH).toString());
    }

    @Test
    void customUrlWithTrailingSlashIsNormalized() {
        Api api = new Api(TOKEN, false, null, "http://localhost:8081/");

        assertEquals("http://localhost:8081/file/bot" + TOKEN + "/" + FILE_PATH,
                api.buildFileUrl(FILE_PATH).toString());
    }

    @Test
    void defaultPortIsOmitted() {
        Api api = new Api(TOKEN, false, null, "http://localhost:80");

        assertEquals("http://localhost/file/bot" + TOKEN + "/" + FILE_PATH,
                api.buildFileUrl(FILE_PATH).toString());
    }

    @Test
    void legacyTemplateUrlKeepsPathPrefix() {
        Api api = new Api(TOKEN, false, null, "http://localhost:8081/prefix/bot%s/%s");

        assertEquals("http://localhost:8081/prefix/file/bot" + TOKEN + "/" + FILE_PATH,
                api.buildFileUrl(FILE_PATH).toString());
    }

    @Test
    void testServerIsUsed() {
        Api api = new Api(TOKEN, true, null, null);

        assertEquals("https://api.telegram.org/file/bot" + TOKEN + "/test/" + FILE_PATH,
                api.buildFileUrl(FILE_PATH).toString());
    }

    @Test
    void testServerWithCustomUrlIsUsed() {
        Api api = new Api(TOKEN, true, null, "http://localhost:8081");

        assertEquals("http://localhost:8081/file/bot" + TOKEN + "/test/" + FILE_PATH,
                api.buildFileUrl(FILE_PATH).toString());
    }

    @Test
    void testSegmentInTemplateIsKept() {
        Api api = new Api(TOKEN, false, null, "http://localhost:8081/bot%s/test/%s");

        assertEquals("http://localhost:8081/file/bot" + TOKEN + "/test/" + FILE_PATH,
                api.buildFileUrl(FILE_PATH).toString());
    }

    @Test
    void leadingSlashIsRemoved() {
        Api api = new Api(TOKEN, false, null, "http://localhost:8081");

        assertEquals("http://localhost:8081/file/bot" + TOKEN + "/" + FILE_PATH,
                api.buildFileUrl("/" + FILE_PATH).toString());
    }

    @Test
    void filePathIsUrlEncoded() {
        Api api = new Api(TOKEN, false, null, "http://localhost:8081");

        assertEquals("http://localhost:8081/file/bot" + TOKEN + "/photos/name%20%3F%20%C3%BC.jpg",
                api.buildFileUrl("photos/name ? ü.jpg").toString());
    }

    @Test
    void percentEncodedCustomUrlIsNotTreatedAsAFormatString() {
        Api api = new Api(TOKEN, false, null, "http://localhost:8081/my%20bot/bot%s/%s");

        assertEquals("http://localhost:8081/my%20bot/file/bot" + TOKEN + "/" + FILE_PATH,
                api.buildFileUrl(FILE_PATH).toString());
    }

    @Test
    void emptyAndNullFilePathsAreRejected() {
        Api api = new Api(TOKEN, false, null, "http://localhost:8081");

        assertThrows(TelegramError.class, () -> api.buildFileUrl(""));
        assertThrows(TelegramError.class, () -> api.buildFileUrl(null));
        assertThrows(TelegramError.class, () -> api.buildFileUrl("/"));
        assertThrows(TelegramError.class, () -> api.downloadFile(""));
        assertThrows(TelegramError.class, () -> api.downloadFile(null));
    }

    @Test
    void pathTraversalIsRejected() {
        Api api = new Api(TOKEN, false, null, "http://localhost:8081");

        assertThrows(TelegramError.class, () -> api.buildFileUrl("photos/../../etc/passwd"));
        assertThrows(TelegramError.class, () -> api.buildFileUrl("photos/./file"));
    }

    @Test
    void emptyBotTokenIsRejected() {
        Api api = new Api("", false, null, "http://localhost:8081");

        assertThrows(TelegramError.class, () -> api.buildFileUrl(FILE_PATH));
    }

    @Test
    void downloadFileUsesConfiguredUrl() throws Exception {
        AtomicReference<String> requestedPath = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requestedPath.set(exchange.getRequestURI().getRawPath());
            byte[] body = "file content".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/prefix/bot%s/%s";
            Api api = new Api(TOKEN, false, null, url);

            assertArrayEquals("file content".getBytes(StandardCharsets.UTF_8),
                    api.downloadFile("docs/name ? ü"));
            assertEquals("/prefix/file/bot" + TOKEN + "/docs/name%20%3F%20%C3%BC",
                    requestedPath.get());
        } finally {
            server.stop(0);
        }
    }
}
