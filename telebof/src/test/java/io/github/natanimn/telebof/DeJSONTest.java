package io.github.natanimn.telebof;

import com.google.gson.Gson;

import io.github.natanimn.telebof.types.chat_and_user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class DeJSONTest {
    Gson gson;

    @BeforeEach
    public void setUp(){
        gson = new Gson();
    }

    @Test
    public void testUser(){
        var json = """
                {
                    "id": 8063030489,
                    "is_bot": true,
                    "first_name": "testBot",
                    "username": "test123Bot",
                    "can_join_groups": true,
                    "can_read_all_group_messages": false,
                    "supports_inline_queries": false,
                    "can_connect_to_business": false,
                    "has_main_web_app": false
                  }""";
        var user = gson.fromJson(json, User.class);
        assertEquals(8063030489L, user.getId());
        assertFalse(user.getHasMainWebApp());
        assertTrue(user.getIsBot());
        assertFalse(user.getCanReadAllGroupMessages());
        assertTrue(user.getCanJoinGroups());
        assertFalse(user.getSupportsInlineQueries());
        assertFalse(user.getCanConnectToBusiness());
        assertEquals("testBot", user.getFirstName());
    }

    @Test
    void decodesAndRoundTripsRichTextWireVariants() {
        var type = io.github.natanimn.telebof.types.rich.RichText.class;
        String json = """
                ["plain", {"type":"bold","text":["strong",{"type":"italic","text":"nested"}]}]
                """;
        var rich = gson.fromJson(json, type);
        assertEquals("plain", rich.getElements().getFirst().getPlainText());
        var bold = rich.getElements().get(1);
        assertEquals(io.github.natanimn.telebof.enums.RichTextType.BOLD, bold.getType());
        assertEquals("nested", bold.getText().getElements().get(1).getText().getPlainText());
        assertEquals(com.google.gson.JsonParser.parseString(json), gson.toJsonTree(rich));
    }
}
