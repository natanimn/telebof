package io.github.natanimn.telebof.requests;

import io.github.natanimn.telebof.LocalBotApi;
import io.github.natanimn.telebof.exceptions.HttpError;
import io.github.natanimn.telebof.exceptions.InvalidResponseException;
import io.github.natanimn.telebof.exceptions.TelegramApiException;
import io.github.natanimn.telebof.exceptions.TelegramError;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static io.github.natanimn.telebof.LocalBotApi.*;
import static org.junit.jupiter.api.Assertions.*;

class TransportEdgeCasesTest {
    private static class Probe extends AbstractBaseRequest<Probe, Boolean> {
        Probe(Api api) { super(api, "probe"); }
    }

    @TestFactory
    Stream<DynamicTest> rejectsInvalidEnvelopesInSyncAndAsyncRequests() {
        return Stream.of("", "null", "[]", "{}", "{\"ok\":1}", "{\"ok\":\"true\"}",
                        "{\"ok\":true}", "{\"ok\":true,\"result\":null}",
                        "{\"ok\":true,\"result\":\"true\"}", "{\"ok\":true,\"result\":0}",
                        "{\"ok\":true,\"result\":true} []", "{'ok':true,'result':true}",
                        "{\"ok\":false,\"error_code\":429.5}",
                        "{\"ok\":false,\"error_code\":\"429\"}")
                .map(body -> DynamicTest.dynamicTest("Invalid envelope: " + body, () -> {
                    try (var server = new LocalBotApi(exchange -> reply(exchange, 200, body));
                         var api = new Api(TOKEN, false, null, server.url())) {
                        assertThrows(InvalidResponseException.class, () -> new Probe(api).exec());
                        var error = assertThrows(java.util.concurrent.ExecutionException.class,
                                () -> new Probe(api).submit().get(3, TimeUnit.SECONDS));
                        assertInstanceOf(InvalidResponseException.class, error.getCause());
                    }
                }));
    }

    @Test
    void extractsTelegramErrorEvenWithAnIrrelevantResultField() throws Exception {
        try (var server = new LocalBotApi(exchange ->
                reply(exchange, 403, "{\"ok\":false,\"error_code\":403,\"result\":[1,2]}"));
             var api = new Api(TOKEN, false, null, server.url())) {
            assertEquals(403, assertThrows(TelegramApiException.class, () -> new Probe(api).exec()).getErrorCode());
        }
    }

    @Test
    void rejectsRelativeTraversalAndDoesNotFollowFileRedirects() throws Exception {
        var calls = new AtomicInteger();
        try (var server = new LocalBotApi(exchange -> {
            calls.incrementAndGet();
            exchange.getResponseHeaders().add("Location", "/other");
            reply(exchange, 302, "redirect");
        }); var api = new Api(TOKEN, false, null, server.url())) {
            assertThrows(TelegramError.class, () -> api.downloadFile("docs/../../other"));
            assertEquals(0, calls.get());
            assertEquals(302, assertThrows(HttpError.class, () -> api.downloadFile("docs/test")).getStatusCode());
            assertEquals(1, calls.get());
        }
    }

    @Test
    void concurrentVirtualDownloadsAndAsyncPostsCompleteAcrossRepeatedBursts() throws Exception {
        try (var server = new LocalBotApi(exchange -> {
            if (exchange.getRequestMethod().equals("GET")) reply(exchange, 200, method(exchange));
            else ok(exchange, "true");
        }); var api = new Api(TOKEN, false, null, server.url());
             var clients = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int round = 0; round < 5; round++) {
                var start = new CountDownLatch(1);
                List<Future<Boolean>> results = new ArrayList<>();
                for (int i = 0; i < 64; i++) {
                    String file = "f" + i;
                    boolean download = i % 2 == 0;
                    results.add(clients.submit(() -> {
                        start.await();
                        if (download) return file.equals(new String(api.downloadFile("docs/" + file),
                                java.nio.charset.StandardCharsets.UTF_8));
                        return new Probe(api).submit().get(10, TimeUnit.SECONDS);
                    }));
                }
                start.countDown();
                for (var result : results) assertTrue(result.get(15, TimeUnit.SECONDS));
            }
        }
    }
    @Test
    void isolatesDeeplyNestedRichTextWithoutLosingTheNextUpdate() throws Exception {
        String text = "[".repeat(8000) + "\"deep\"" + "]".repeat(8000);
        String batch = """
                [{"update_id":11,"message":{"rich_message":{"blocks":[{"summary":%s}]}}},
                 {"update_id":12,"message":{"text":"next"}}]
                """.formatted(text);
        try (var server = new LocalBotApi(exchange -> ok(exchange, batch));
             var api = new Api(TOKEN, false, null, server.url())) {
            var updates = new io.github.natanimn.telebof.requests.get.GetUpdates(api)
                    .submit().get(5, TimeUnit.SECONDS);
            assertEquals(2, updates.size());
            assertEquals(11, updates.getFirst().getUpdateId());
            assertNull(updates.getFirst().getMessage());
            assertEquals("next", updates.get(1).getMessage().getText());
        }
    }

}
