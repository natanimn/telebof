package io.github.natanimn.telebof.annotation;

import io.github.natanimn.telebof.LocalBotApi;

import io.github.natanimn.telebof.BotClient;
import io.github.natanimn.telebof.BotContext;
import io.github.natanimn.telebof.annotations.EditedMessageHandler;
import io.github.natanimn.telebof.enums.MessageType;
import io.github.natanimn.telebof.types.ReplyParameters;
import io.github.natanimn.telebof.types.updates.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class EditedMessageHandlerTest extends LocalBotApi.Fixture {
    BotClient client;

    @BeforeEach
    void setUp() {
        this.client = localBot();
        client.addHandler(new EditedMessageHandlerTest());
    }

    @Test
    public void start(){
        System.out.println("Bot started...");
        client.startPolling();
    }

    @EditedMessageHandler(type = MessageType.TEXT, priority = 1)
    public void text(BotContext context, Message message){
        context.sendMessage(message.getChat().getId(), "Edited with text")
                .replyParameters(new ReplyParameters(message.getMessageId()))
                .exec();
    }

    @EditedMessageHandler(type = MessageType.PHOTO)
    public void photo(BotContext context, Message message){
        context.sendMessage(message.getChat().getId(), "Replaced with photo")
                .replyParameters(new ReplyParameters(message.getMessageId()))
                .exec();
    }


    @EditedMessageHandler(type = MessageType.ENTITIES)
    public void entity(BotContext context, Message message){
        context.sendMessage(message.getChat().getId(), "New edited message contained entity")
                .replyParameters(new ReplyParameters(message.getMessageId()))
                .exec();
    }

    @EditedMessageHandler(type = MessageType.QUOTE)
    public void quote(BotContext context, Message message){
        context.sendMessage(message.getChat().getId(), "New edited message contained a quote")
                .replyParameters(new ReplyParameters(message.getMessageId()))
                .exec();
    }

    @EditedMessageHandler(priority = 2)
    public void any(BotContext context, Message message){
        System.out.println("New edited message detected");
    }
}

