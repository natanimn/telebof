package io.github.natanimn;

import io.github.natanimn.telebof.BotClient;
import io.github.natanimn.telebof.enums.ParseMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.concurrent.TimeUnit;
import io.github.natanimn.telebof.LocalBotApi;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.concurrent.CountDownLatch;

public class AsyncRequestTest extends LocalBotApi.Fixture {
    private BotClient client;
    private final long CHAT_ID = 42L;

    @BeforeEach
    public void setUp(){
        this.client = localBot();
    }

    @Test
    public void testSendMessage() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(2);

        File file = new File("src/test/resources/telegram.png");

        client.context.sendPhoto(CHAT_ID, file).await(message -> latch.countDown());

        client.context.sendMessage(CHAT_ID, "<b>Hello this is async request</b>")
                .parseMode(ParseMode.HTML)
                .await(message -> latch.countDown());
        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }
}
