package io.github.natanimn.telebof;

import com.google.gson.JsonParser;
import io.github.natanimn.telebof.exceptions.TelegramApiException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static io.github.natanimn.telebof.LocalBotApi.*;
import static org.junit.jupiter.api.Assertions.*;

class PollingTest {
    private static final String BATCH = """
            [{"update_id":10,"message":{"text":"first"}},
             {"update_id":11,"message":[]},
             {"update_id":12,"message":{"text":"last"}},
             {"update_id":13,"new_update_kind":{}}]
            """;

    @Test
    void retriesQueueClearBeforePollingAndSkipsRepeatedAndMalformedUpdates() throws Exception {
        var events = new LinkedBlockingQueue<String>();
        var handled = new LinkedBlockingQueue<String>();
        var clears = new AtomicInteger();
        var polls = new AtomicInteger();
        try (var stub = new LocalBotApi(exchange -> {
            if (method(exchange).equals("getMe")) {
                standardReply(exchange);
                return;
            }
            var body = JsonParser.parseString(new String(exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8)).getAsJsonObject();
            if (body.has("offset") && body.get("offset").getAsInt() == -1) {
                events.add("clear=" + body.get("offset"));
                if (clears.incrementAndGet() == 1) reply(exchange, 500, "{\"ok\":false,\"error_code\":500}");
                else ok(exchange, "[{\"update_id\":9,\"message\":{\"text\":\"stale\"}}]");
                return;
            }
            int poll = polls.incrementAndGet();
            if (poll <= 4) events.add("offset=" + body.get("offset"));
            if (poll == 2) reply(exchange, 200, "{\"ok\":true,\"result\":[");
            else if (poll <= 3) ok(exchange, BATCH);
            else ok(exchange, "[]");
        }); var bot = new BotClient.Builder(TOKEN).localBotApiUrl(stub.url()).skipOldUpdates(true)
                .numThreads(1).build()) {
            bot.onMessage(filter -> { throw new IllegalStateException("broken filter"); }, (context, message) -> fail());
            bot.onMessage(filter -> true, (context, message) -> {
                handled.add(message.getText());
                if (message.getText().equals("first")) throw new IllegalStateException("broken handler");
            });
            bot.startPolling();
            assertEquals("clear=-1", events.poll(4, TimeUnit.SECONDS));
            assertEquals("clear=-1", events.poll(4, TimeUnit.SECONDS));
            assertEquals("offset=10", events.poll(4, TimeUnit.SECONDS));
            assertEquals("offset=14", events.poll(4, TimeUnit.SECONDS));
            assertEquals("offset=14", events.poll(4, TimeUnit.SECONDS));
            assertEquals("offset=14", events.poll(4, TimeUnit.SECONDS));
            assertEquals("first", handled.poll(4, TimeUnit.SECONDS));
            assertEquals("last", handled.poll(4, TimeUnit.SECONDS));
            assertNull(handled.poll(200, TimeUnit.MILLISECONDS));
            bot.stop();
            bot.pollingCompletion().get(2, TimeUnit.SECONDS);
            bot.startPolling();
            bot.stop();
            bot.pollingCompletion().get(2, TimeUnit.SECONDS);
            assertEquals(2, clears.get());
        }
    }

    @Test
    void stopsNetworkRequestAndRejectsConcurrentStart() throws Exception {
        var started = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var stub = new LocalBotApi(exchange -> {
            if (method(exchange).equals("getMe")) {
                standardReply(exchange);
                return;
            }
            started.countDown();
            try {
                release.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            ok(exchange, "[]");
        }); var bot = new BotClient.Builder(TOKEN).localBotApiUrl(stub.url()).skipOldUpdates(false).build()) {
            bot.startPolling();
            assertTrue(started.await(5, TimeUnit.SECONDS));
            assertThrows(IllegalStateException.class, bot::startPolling);
            bot.stop();
            bot.pollingCompletion().get(2, TimeUnit.SECONDS);
        } finally {
            release.countDown();
        }
    }

    @Test
    void waitsForRetryAfterAndStopsDuringWait() throws Exception {
        var calls = new LinkedBlockingQueue<String>();
        try (var stub = new LocalBotApi(exchange -> {
            if (method(exchange).equals("getMe")) {
                standardReply(exchange);
                return;
            }
            calls.add(method(exchange));
            reply(exchange, 429, """
                    {"ok":false,"error_code":429,"parameters":{"retry_after":30}}
                    """);
        }); var bot = new BotClient.Builder(TOKEN).localBotApiUrl(stub.url()).skipOldUpdates(false).build()) {
            bot.startPolling();
            assertEquals("getUpdates", calls.poll(5, TimeUnit.SECONDS));
            assertNull(calls.poll(1200, TimeUnit.MILLISECONDS));
            bot.stop();
            bot.pollingCompletion().get(2, TimeUnit.SECONDS);
        }
    }

    @Test
    void exposesAuthorizationErrorFromPollingLoop() throws Exception {
        try (var stub = new LocalBotApi(exchange -> {
            if (method(exchange).equals("getMe")) standardReply(exchange);
            else reply(exchange, 401, "{\"ok\":false,\"error_code\":401}");
        }); var bot = new BotClient.Builder(TOKEN).localBotApiUrl(stub.url()).skipOldUpdates(false).build()) {
            bot.startPolling();
            var error = assertThrows(ExecutionException.class, () -> bot.pollingCompletion().get(5, TimeUnit.SECONDS));
            assertEquals(401, assertInstanceOf(TelegramApiException.class, error.getCause()).getErrorCode());
        }
    }
    @Test
    void allowsLowerIdentifiersAfterExtendedIdleWithHandlersIntact() throws Exception {
        var handled = new LinkedBlockingQueue<String>();
        var offsets = new LinkedBlockingQueue<String>();
        var polls = new AtomicInteger();
        try (var stub = new LocalBotApi(exchange -> {
            if (method(exchange).equals("getMe")) {
                standardReply(exchange);
                return;
            }
            var body = JsonParser.parseString(new String(exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8)).getAsJsonObject();
            offsets.add(String.valueOf(body.get("offset")));
            if (polls.incrementAndGet() == 1) ok(exchange, "[{\"update_id\":900,\"message\":{\"text\":\"old\"}}]");
            else if (!body.has("offset")) ok(exchange, "[{\"update_id\":2,\"message\":{\"text\":\"new\"}}]");
            else ok(exchange, "[]");
        }); var bot = new BotClient.Builder(TOKEN).localBotApiUrl(stub.url()).skipOldUpdates(false).build()) {
            bot.onMessage(filter -> true, (context, message) -> handled.add(message.getText()));
            bot.startPolling();
            assertEquals("old", handled.poll(5, TimeUnit.SECONDS));
            assertEquals("null", offsets.poll(5, TimeUnit.SECONDS));
            assertEquals("901", offsets.poll(5, TimeUnit.SECONDS));
            bot.stop();
            bot.pollingCompletion().get(2, TimeUnit.SECONDS);
            var lastUpdateAt = BotClient.class.getDeclaredField("lastUpdateAt");
            lastUpdateAt.setAccessible(true);
            lastUpdateAt.setLong(bot, System.nanoTime() - TimeUnit.DAYS.toNanos(7));
            bot.startPolling();
            assertEquals("new", handled.poll(5, TimeUnit.SECONDS));
            bot.stop();
            bot.pollingCompletion().get(2, TimeUnit.SECONDS);
        }
    }

    @Test
    void switchesFromWebhookExplicitlyWithoutDroppingPendingUpdates() throws Exception {
        var webhook = new java.util.concurrent.atomic.AtomicBoolean(true);
        var handled = new LinkedBlockingQueue<String>();
        try (var stub = new LocalBotApi(exchange -> {
            if (method(exchange).equals("getMe")) {
                standardReply(exchange);
                return;
            }
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            if (method(exchange).equals("deleteWebhook")) {
                if (body.contains("drop_pending_updates")) {
                    reply(exchange, 400, "{\"ok\":false,\"error_code\":400}");
                    return;
                }
                webhook.set(false);
                ok(exchange, "true");
            } else if (webhook.get()) {
                reply(exchange, 409, "{\"ok\":false,\"error_code\":409}");
            } else {
                ok(exchange, "[{\"update_id\":5,\"message\":{\"text\":\"queued\"}}]");
            }
        }); var bot = new BotClient.Builder(TOKEN).localBotApiUrl(stub.url()).skipOldUpdates(false).build()) {
            bot.onMessage(filter -> true, (context, message) -> handled.add(message.getText()));
            bot.startPolling();
            var conflict = assertThrows(ExecutionException.class, () -> bot.pollingCompletion().get(5, TimeUnit.SECONDS));
            assertEquals(409, assertInstanceOf(TelegramApiException.class, conflict.getCause()).getErrorCode());
            bot.context.deleteWebhook();
            bot.startPolling();
            assertEquals("queued", handled.poll(5, TimeUnit.SECONDS));
            bot.stop();
            bot.pollingCompletion().get(2, TimeUnit.SECONDS);
        }
    }

    @Test
    void dispatchesOwnChatMembershipSeparatelyFromOtherMembers() throws Exception {
        var updates = new LinkedBlockingQueue<String>();
        try (var stub = new LocalBotApi(LocalBotApi::standardReply);
             var bot = new BotClient.Builder(TOKEN).localBotApiUrl(stub.url()).numThreads(1).build()) {
            bot.onMyChatMember(filter -> true, (context, event) -> updates.add("own"));
            bot.onChatMember(filter -> true, (context, event) -> updates.add("other"));
            bot.processUpdates(Util.parseUpdates("""
                    [{"update_id":1,"my_chat_member":{}},{"update_id":2,"chat_member":{}}]
                    """));
            assertEquals("own", updates.poll(2, TimeUnit.SECONDS));
            assertEquals("other", updates.poll(2, TimeUnit.SECONDS));
        }
    }

    @Test
    void ambiguousInitialDiscardStopsBeforeProcessingAndIsNotAutomaticallyRetried() throws Exception {
        var requests = new AtomicInteger();
        try (var stub = new LocalBotApi(exchange -> {
            if (method(exchange).equals("getMe")) {
                standardReply(exchange);
                return;
            }
            requests.incrementAndGet();
            exchange.getRequestBody().readAllBytes();
            exchange.sendResponseHeaders(200, 1024);
            exchange.getResponseBody().write('{');
        }); var bot = new BotClient.Builder(TOKEN).localBotApiUrl(stub.url()).skipOldUpdates(true).build()) {
            bot.startPolling();
            var failure = assertThrows(ExecutionException.class, () -> bot.pollingCompletion().get(5, TimeUnit.SECONDS));
            assertInstanceOf(io.github.natanimn.telebof.exceptions.IndeterminateRequestException.class, failure.getCause());
            assertEquals(1, requests.get());
        }
    }

}
