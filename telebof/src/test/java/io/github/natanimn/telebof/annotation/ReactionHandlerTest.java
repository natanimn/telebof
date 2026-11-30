package io.github.natanimn.telebof.annotation;

import io.github.natanimn.telebof.LocalBotApi;

import io.github.natanimn.telebof.BotClient;
import io.github.natanimn.telebof.BotContext;
import io.github.natanimn.telebof.annotations.MessageHandler;
import io.github.natanimn.telebof.annotations.ReactionHandler;

import io.github.natanimn.telebof.types.updates.Message;
import io.github.natanimn.telebof.types.updates.MessageReactionUpdated;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ReactionHandlerTest extends LocalBotApi.Fixture {
    BotClient client;

    @BeforeEach
    void setUp(){
        this.client = localBot();
        client.addHandler(this);
    }

    @Test
    public void start(){
        client.startPolling();
    }

    @MessageHandler(commands = "start")
    void start(BotContext context, Message message){
        context.sendMessage(message.getChat().getId(), "React to this message").exec();
    }

    @ReactionHandler
    void reaction(BotContext context, MessageReactionUpdated reactionUpdated){
        context.sendMessage(reactionUpdated.getChat().getId(), "Reacted " + reactionUpdated.getNewReaction().get(0).getEmoji()).exec();
    }
}
