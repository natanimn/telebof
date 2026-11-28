package io.github.natanimn.telebof.types.rich;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.google.gson.TypeAdapter;
import com.google.gson.TypeAdapterFactory;
import com.google.gson.annotations.JsonAdapter;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import io.github.natanimn.telebof.enums.RichTextType;
import io.github.natanimn.telebof.types.JsonFormatter;
import io.github.natanimn.telebof.types.chat_and_user.User;
import lombok.Getter;

/**
 * This object represents a rich formatted text.
 * @author Natanim
 * @since 2.1
 */
@Getter
@JsonAdapter(RichText.AdapterFactory.class)
public class RichText implements JsonFormatter {
    /**
     * Type of the rich text
     */
    private RichTextType type;

    /**
     * The text
     */
    private RichText text;

    /**
     * The Unix time associated with the entity. Available for {@link RichTextType#DATE_TIME}
     */
    @SerializedName("unix_time")
    private Integer unixTime;

    /**
     * The string that defines the formatting of the date and time. Available for {@link RichTextType#DATE_TIME}
     */
    @SerializedName("date_time_format")
    private String dateTimeFormat;

    /**
     * The mentioned user. Available for {@link RichTextType#TEXT_MENTION}
     */
    private User user;

    /**
     * Unique identifier of the custom emoji. Available for {@link RichTextType#CUSTOM_EMOJI}
     */
    @SerializedName("custom_emoji_id")
    private String customEmojiId;

    /**
     * Alternative emoji for the custom emoji. Available for {@link RichTextType#CUSTOM_EMOJI}
     */
    @SerializedName("alternative_text")
    private String alternativeText;

    /**
     * The expression in LaTeX format. Available for {@link RichTextType#MATHEMATICAL_EXPRESSION}
     */
    private String expression;

    /**
     * A text with an email address. Available for {@link RichTextType#URL}
     */
    private String url;

    /**
     * Alternative emoji for the custom emoji. Available for {@link RichTextType#EMAIL_ADDRESS}
     */
    @SerializedName("email_address")
    private String emailAddress;

    /**
     * A text with a phone number. Available for {@link RichTextType#PHONE_NUMBER}
     */
    @SerializedName("phone_number")
    private String phoneNumber;

    /**
     * A text with a phone number. Available for {@link RichTextType#BANK_CARD_NUMBER}
     */
    @SerializedName("bank_card_number")
    private String bankCardNumber;

    /**
     * A mention by a username. Available for {@link RichTextType#MENTION}
     */
    private String username;

    /**
     * The hashtag. Available for {@link RichTextType#HASHTAG}
     */
    private String hashtag;

    /**
     * The cashtag. Available for {@link RichTextType#CASHTAG}
     */
    private String cashtag;

    /**
     * A bot command. Available for {@link RichTextType#BOT_COMMAND}
     */
    @SerializedName("bot_command")
    private String botCommand;

    /**
     * The name of the anchor. Available for {@link RichTextType#ANCHOR}
     */
    private String name;

    /**
     * The name of the anchor. If the name is empty, then the link brings back to the top of the message.
     * Available for {@link RichTextType#ANCHOR_LINK}
     */
    @SerializedName("anchor_name")
    private String anchorName;

    /**
     * A reference. Available for {@link RichTextType#REFERENCE}
     */
    private String reference;

    /**
     * A link to a reference. A bot command. Available for {@link RichTextType#REFERENCE_LINK}
     */
    @SerializedName("reference_name")
    private String referenceName;

    /** Plain text, when the wire value is a string. */
    private transient String plainText;

    /** Nested values, when the wire value is an array. */
    private transient List<RichText> elements;

    static final class AdapterFactory implements TypeAdapterFactory {
        @Override
        public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
            if (type.getRawType() != RichText.class) return null;
            TypeAdapter<RichText> object = gson.getDelegateAdapter(this, TypeToken.get(RichText.class));
            TypeAdapter<RichText> adapter = new TypeAdapter<>() {
                @Override
                public RichText read(JsonReader reader) throws IOException {
                    return switch (reader.peek()) {
                        case STRING -> {
                            var value = new RichText();
                            value.plainText = reader.nextString();
                            yield value;
                        }
                        case BEGIN_ARRAY -> {
                            var values = new ArrayList<RichText>();
                            reader.beginArray();
                            while (reader.hasNext()) values.add(read(reader));
                            reader.endArray();
                            var value = new RichText();
                            value.elements = List.copyOf(values);
                            yield value;
                        }
                        case BEGIN_OBJECT -> object.read(reader);
                        default -> throw new JsonSyntaxException("Invalid rich text");
                    };
                }

                @Override
                public void write(JsonWriter writer, RichText text) throws IOException {
                    if (text.plainText != null) {
                        writer.value(text.plainText);
                    } else if (text.elements != null) {
                        writer.beginArray();
                        for (RichText element : text.elements) write(writer, element);
                        writer.endArray();
                    } else {
                        object.write(writer, text);
                    }
                }
            };
            @SuppressWarnings("unchecked")
            TypeAdapter<T> result = (TypeAdapter<T>) adapter;
            return result;
        }
    }

}
