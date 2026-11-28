package io.github.natanimn.telebof;

import io.github.natanimn.telebof.enums.Updates;
import io.github.natanimn.telebof.filters.Filter;
import io.github.natanimn.telebof.filters.FilterExecutor;
import io.github.natanimn.telebof.states.StateMemoryStorage;
import io.github.natanimn.telebof.types.updates.Message;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class DispatcherRegressionTest {
    @Test
    void concurrentRegistrationsAreRetainedAndDuplicatesAreRejected() throws Exception {
        var dispatcher = new Dispatcher<Message>();
        var start = new CountDownLatch(1);
        var registrations = new ArrayList<Future<?>>();
        try (var threads = Executors.newFixedThreadPool(12)) {
            for (int i = 0; i < 200; i++) {
                int id = i;
                registrations.add(threads.submit(() -> {
                    start.await();
                    var map = new ConcurrentHashMap<FilterExecutor, UpdateHandler<Message>>();
                    map.put(filter -> filter.fromIds((long) id), (context, message) -> {});
                    assertTrue(dispatcher.add(Updates.MESSAGE, map));
                    assertFalse(dispatcher.add(Updates.MESSAGE, map));
                    return null;
                }));
            }
            start.countDown();
            for (var result : registrations) result.get(5, TimeUnit.SECONDS);
        }
        assertEquals(200, dispatcher.get(Updates.MESSAGE).size());
    }

    @Test
    void missingChannelSenderAndInlineCallbackWithoutMessageAreSupported() {
        var updates = Util.parseUpdates("""
                [{"update_id":1,"channel_post":{"text":"hello"}},
                 {"update_id":2,"callback_query":{"from":{"id":7,"username":"sender"},"inline_message_id":"abc"}}]
                """);
        var storage = new StateMemoryStorage();
        var channel = new Filter(updates.getFirst(), storage);
        assertFalse(channel.fromIds(7L));
        assertFalse(channel.usernames("sender"));
        assertFalse(channel.bot());
        var callback = new Filter(updates.get(1), storage);
        assertTrue(callback.fromIds(7L));
        assertTrue(callback.usernames("sender"));
        assertFalse(callback.state("*"));
    }
}
