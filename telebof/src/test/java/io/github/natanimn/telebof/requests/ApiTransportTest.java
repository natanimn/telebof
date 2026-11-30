package io.github.natanimn.telebof.requests;

import com.google.gson.JsonParser;
import io.github.natanimn.telebof.LocalBotApi;
import io.github.natanimn.telebof.async.AsyncCallback;
import io.github.natanimn.telebof.exceptions.FloodError;
import io.github.natanimn.telebof.exceptions.HttpError;
import io.github.natanimn.telebof.exceptions.IndeterminateRequestException;
import io.github.natanimn.telebof.exceptions.InvalidResponseException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.concurrent.*;

import static io.github.natanimn.telebof.LocalBotApi.*;
import static org.junit.jupiter.api.Assertions.*;

class ApiTransportTest {
    private static class Probe extends AbstractBaseRequest<Probe, Boolean> {
        Probe(Api api, String method, Object value) {
            super(api, method);
            add("value", value);
        }
    }

    @Test
    void concurrentCallsKeepMethodBodyAndContentTypeTogether(@TempDir Path temp) throws Exception {
        var file = Files.writeString(temp.resolve("sample ü.txt"), "multipart marker");
        try (var server = new LocalBotApi(exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String type = exchange.getRequestHeaders().getFirst("Content-Type");
            String method = method(exchange);
            boolean valid = exchange.getRequestURI().getPath().equals("/bot" + TOKEN + "/" + method)
                    && (method.equals("upload")
                    ? type.startsWith("multipart/form-data;") && body.contains("multipart marker")
                        && body.contains("filename=\"sample ü.txt\"")
                    : type.startsWith("application/json")
                        && JsonParser.parseString(body).getAsJsonObject().get("value").getAsString().equals(method));
            ok(exchange, String.valueOf(valid));
        }); var api = new Api(TOKEN, false, null, server.url());
             var callers = Executors.newVirtualThreadPerTaskExecutor()) {
            var start = new CountDownLatch(1);
            var results = new ArrayList<Future<Boolean>>();
            for (int i = 0; i < 80; i++) {
                int id = i;
                results.add(callers.submit(() -> {
                    start.await();
                    if (id % 2 == 0) return new Probe(api, "upload", file.toFile()).exec();
                    return new Probe(api, "method" + id, "method" + id).submit().get(5, TimeUnit.SECONDS);
                }));
            }
            start.countDown();
            for (var result : results) assertTrue(result.get(10, TimeUnit.SECONDS));
        }
    }

    @Test
    void timeoutAfterServerReadsBodyIsIndeterminateAndDoesNotRetry() throws Exception {
        var requests = new java.util.concurrent.atomic.AtomicInteger();
        var release = new CountDownLatch(1);
        try (var server = new LocalBotApi(exchange -> {
            exchange.getRequestBody().readAllBytes();
            requests.incrementAndGet();
            try {
                release.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            ok(exchange, "true");
        }); var api = new Api(TOKEN, false, null, server.url(), 800)) {
            assertThrows(IndeterminateRequestException.class, () -> new Probe(api, "write", 1).exec());
            assertEquals(1, requests.get());
        } finally {
            release.countDown();
        }
    }

    @Test
    void reportsFloodHttpAndMalformedResponsesWithoutLeakingSecrets() throws Exception {
        try (var server = new LocalBotApi(exchange -> {
            exchange.getRequestBody().readAllBytes();
            switch (method(exchange)) {
                case "limited" -> reply(exchange, 429, """
                        {"ok":false,"error_code":429,"description":"%s","parameters":{"retry_after":3}}
                        """.formatted(TOKEN));
                case "malformed" -> reply(exchange, 200, "{\"ok\":true");
                default -> {
                    exchange.getResponseHeaders().add("Location", "/unexpected");
                    reply(exchange, 307, "Moved");
                }
            }
        }); var api = new Api(TOKEN, false, null, server.url())) {
            var flood = assertThrows(FloodError.class, () -> new Probe(api, "limited", 1).exec());
            assertEquals(3, flood.getParameters().getRetryAfter());
            assertFalse(flood.toString().contains(TOKEN));
            assertEquals(307, assertThrows(HttpError.class, () -> new Probe(api, "redirect", 1).exec()).getStatusCode());

            var completion = new CompletableFuture<Exception>();
            var count = new java.util.concurrent.atomic.AtomicInteger();
            new Probe(api, "malformed", 1).await(new AsyncCallback<>() {
                @Override public void onSuccess(Boolean result) { completion.complete(null); }
                @Override public void onFailure(Exception exception) {
                    count.incrementAndGet();
                    completion.complete(exception);
                }
            });
            assertInstanceOf(InvalidResponseException.class, completion.get(5, TimeUnit.SECONDS));
            assertEquals(1, count.get());
        }
    }

    @Test
    void cancellationClosesResponseAndFutureRemainsCancelled() throws Exception {
        var reading = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var server = new LocalBotApi(exchange -> {
            exchange.getRequestBody().readAllBytes();
            if (method(exchange).equals("blocked")) {
                exchange.sendResponseHeaders(200, 100);
                exchange.getResponseBody().write('{');
                exchange.getResponseBody().flush();
                reading.countDown();
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return;
            }
            ok(exchange, "true");
        }); var api = new Api(TOKEN, false, null, server.url())) {
            var future = new Probe(api, "blocked", 1).submit();
            assertTrue(reading.await(5, TimeUnit.SECONDS));
            assertTrue(future.cancel(true));
            assertThrows(CancellationException.class, future::join);
            assertTrue(new Probe(api, "next", 1).submit().get(5, TimeUnit.SECONDS));
            api.close();
            assertThrows(IllegalStateException.class, () -> new Probe(api, "closed", 1).exec());
        } finally {
            release.countDown();
        }
    }

    @Test
    void downloadsLocalPathsAndEncodesHttpFilePaths(@TempDir Path temp) throws Exception {
        Path file = Files.writeString(temp.resolve("name ? ü".replace("?", "+")), "local");
        try (var server = new LocalBotApi(exchange -> {
            if (exchange.getRequestURI().getRawPath().equals("/file/bot" + TOKEN + "/docs/name%20%3F%20%C3%BC"))
                reply(exchange, 200, "remote");
            else
                reply(exchange, 404, "missing");
        }); var api = new Api(TOKEN, false, null, server.url())) {
            assertArrayEquals("local".getBytes(StandardCharsets.UTF_8), api.downloadFile(file.toString()));
            assertArrayEquals("remote".getBytes(StandardCharsets.UTF_8), api.downloadFile("docs/name ? ü"));
            Files.delete(file);
        }
    }
    @Test
    void multipartUsesDistinctPartNamesForSameBasename(@TempDir Path temp) throws Exception {
        Path first = Files.createDirectory(temp.resolve("first")).resolve("same.png");
        Path second = Files.createDirectory(temp.resolve("second")).resolve("same.png");
        Files.writeString(first, "first attachment");
        Files.writeString(second, "second attachment");
        var media = new io.github.natanimn.telebof.types.input.InputMedia[] {
                new io.github.natanimn.telebof.types.input.InputMediaPhoto(first.toFile()),
                new io.github.natanimn.telebof.types.input.InputMediaPhoto(second.toFile())
        };
        try (var server = new LocalBotApi(exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            var names = java.util.regex.Pattern.compile("attach://(file_[a-f0-9-]+)").matcher(body);
            var parts = names.results().map(match -> match.group(1)).toList();
            boolean valid = parts.size() == 2 && !parts.get(0).equals(parts.get(1))
                    && body.contains("name=\"" + parts.get(0) + "\"; filename=\"same.png\"")
                    && body.contains("name=\"" + parts.get(1) + "\"; filename=\"same.png\"")
                    && body.contains("first attachment") && body.contains("second attachment");
            ok(exchange, String.valueOf(valid));
        }); var api = new Api(TOKEN, false, null, server.url())) {
            var request = new Probe(api, "sendMediaGroup", media);

            assertTrue(request.exec());
        }
    }

    @Test
    void doesNotRepeatPostOn503WithRetryAfterZero() throws Exception {
        var calls = new java.util.concurrent.atomic.AtomicInteger();
        try (var server = new LocalBotApi(exchange -> {
            exchange.getRequestBody().readAllBytes();
            if (calls.incrementAndGet() == 1) {
                exchange.getResponseHeaders().add("Retry-After", "0");
                reply(exchange, 503, "upstream unavailable");
            } else {
                ok(exchange, "true");
            }
        }); var api = new Api(TOKEN, false, null, server.url())) {
            assertEquals(503, assertThrows(HttpError.class, () -> new Probe(api, "write", 1).exec()).getStatusCode());
            assertEquals(1, calls.get());
        }
    }

    @Test
    void boundsAsyncQueueAndRejectsExcessWork() throws Exception {
        var release = new CountDownLatch(1);
        try (var server = new LocalBotApi(exchange -> {
            try {
                release.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            ok(exchange, "true");
        }); var api = new Api(TOKEN, false, null, server.url())) {
            var pending = new ArrayList<CompletableFuture<Boolean>>();
            for (int i = 0; i < 256; i++) pending.add(new Probe(api, "wait", i).submit());
            var error = assertThrows(ExecutionException.class,
                    () -> new Probe(api, "wait", 257).submit().get(1, TimeUnit.SECONDS));
            assertInstanceOf(RejectedExecutionException.class, error.getCause());
            pending.getFirst().cancel(true);
            api.close();
            CompletableFuture.allOf(pending.stream().map(future -> future.handle((result, failure) -> {
                assertNotNull(failure);
                return null;
            })).toArray(CompletableFuture[]::new)).get(10, TimeUnit.SECONDS);
            release.countDown();
        } finally {
            release.countDown();
        }
    }

    @Test
    void uploadsFilesInProfilePhotosAndPollOptions(@TempDir Path temp) throws Exception {
        Path photo = Files.writeString(temp.resolve("photo.jpg"), "image bytes");
        try (var server = new LocalBotApi(exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            boolean valid = exchange.getRequestHeaders().getFirst("Content-Type").startsWith("multipart/form-data;")
                    && body.contains("filename=\"photo.jpg\"") && body.contains("image bytes")
                    && body.contains("attach://file_") && !body.contains("\"file\":");
            ok(exchange, valid ? (method(exchange).equals("sendPoll") ? "{\"message_id\":1}" : "true") : "null");
        }); var api = new Api(TOKEN, false, null, server.url())) {
            var profile = new io.github.natanimn.telebof.types.input.InputProfilePhotoStatic(photo.toFile());
            assertTrue(new io.github.natanimn.telebof.requests.set.SetMyProfilePhoto(profile, api).exec());
            var option = new io.github.natanimn.telebof.types.input.InputPollOption("option")
                    .setMedia(new io.github.natanimn.telebof.types.input.InputMediaPhoto(photo.toFile()));
            var options = new io.github.natanimn.telebof.types.input.InputPollOption[] {option};
            assertNotNull(new io.github.natanimn.telebof.requests.send.SendPoll(42L, "question", options, api).exec());
        }
    }

}
