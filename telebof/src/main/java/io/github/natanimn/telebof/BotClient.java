package io.github.natanimn.telebof;

import io.github.natanimn.telebof.annotations.AnnotatedHandler;
import io.github.natanimn.telebof.annotations.BotSubscriptionHandler;
import io.github.natanimn.telebof.annotations.BusinessConnectionHandler;
import io.github.natanimn.telebof.annotations.BusinessMessageHandler;
import io.github.natanimn.telebof.annotations.CallbackHandler;
import io.github.natanimn.telebof.annotations.ChannelPostHandler;
import io.github.natanimn.telebof.annotations.ChatBoostHandler;
import io.github.natanimn.telebof.annotations.ChatJoinRequestHandler;
import io.github.natanimn.telebof.annotations.ChatMemberHandler;
import io.github.natanimn.telebof.annotations.ChosenInlineHandler;
import io.github.natanimn.telebof.annotations.DeletedBusinessMessageHandler;
import io.github.natanimn.telebof.annotations.EditedBusinessMessageHandler;
import io.github.natanimn.telebof.annotations.EditedChannelPostHandler;
import io.github.natanimn.telebof.annotations.EditedMessageHandler;
import io.github.natanimn.telebof.annotations.GuestHandler;
import io.github.natanimn.telebof.annotations.InlineHandler;
import io.github.natanimn.telebof.annotations.ManagedBotHandler;
import io.github.natanimn.telebof.annotations.MessageHandler;
import io.github.natanimn.telebof.annotations.MyChatMemberHandler;
import io.github.natanimn.telebof.annotations.PollAnswerHandler;
import io.github.natanimn.telebof.annotations.PollHandler;
import io.github.natanimn.telebof.annotations.PreCheckoutHandler;
import io.github.natanimn.telebof.annotations.PurchasedPaidMediaHandler;
import io.github.natanimn.telebof.annotations.ReactionCountHandler;
import io.github.natanimn.telebof.annotations.ReactionHandler;
import io.github.natanimn.telebof.annotations.RemovedChatBoostHandler;
import io.github.natanimn.telebof.annotations.ShippingHandler;
import io.github.natanimn.telebof.annotations.StoppedMessageGenerationHandler;
import io.github.natanimn.telebof.annotations.meta.BotSubscriptionHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.BusinessConnectionHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.BusinessMessageHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.CallbackHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.ChannelPostHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.ChatBoostHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.ChatJoinRequestHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.ChatMemberHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.ChosenInlineHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.DeletedBusinessMessageHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.EditedBusinessMessageHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.EditedChannelPostHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.EditedMessageHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.GuestHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.InlineHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.ManagedBotHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.MessageHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.MyChatMemberHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.PollAnswerHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.PollHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.PreCheckoutHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.PurchasedPaidMediaHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.ReactionCountHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.ReactionHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.RemovedChatBoostHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.ShippingHandlerMeta;
import io.github.natanimn.telebof.annotations.meta.StoppedMessageGenerationHandlerMeta;
import io.github.natanimn.telebof.enums.Updates;
import io.github.natanimn.telebof.exceptions.HttpError;
import io.github.natanimn.telebof.exceptions.IndeterminateRequestException;
import io.github.natanimn.telebof.exceptions.InvalidResponseException;
import io.github.natanimn.telebof.requests.AbstractBaseRequest;
import io.github.natanimn.telebof.exceptions.FloodError;
import io.github.natanimn.telebof.exceptions.TelegramApiException;
import io.github.natanimn.telebof.exceptions.TelegramError;
import io.github.natanimn.telebof.filters.Filter;
import io.github.natanimn.telebof.filters.FilterExecutor;
import io.github.natanimn.telebof.log.BotLog;
import io.github.natanimn.telebof.requests.Api;
import io.github.natanimn.telebof.requests.get.GetUpdates;
import io.github.natanimn.telebof.states.StateMemoryStorage;
import io.github.natanimn.telebof.types.chat_and_user.User;
import io.github.natanimn.telebof.types.updates.BotSubscriptionUpdated;
import io.github.natanimn.telebof.types.updates.BusinessConnection;
import io.github.natanimn.telebof.types.updates.BusinessMessagesDeleted;
import io.github.natanimn.telebof.types.updates.CallbackQuery;
import io.github.natanimn.telebof.types.updates.ChatBoostRemoved;
import io.github.natanimn.telebof.types.updates.ChatBoostUpdated;
import io.github.natanimn.telebof.types.updates.ChatJoinRequest;
import io.github.natanimn.telebof.types.updates.ChatMemberUpdated;
import io.github.natanimn.telebof.types.updates.ChosenInlineResult;
import io.github.natanimn.telebof.types.updates.InlineQuery;
import io.github.natanimn.telebof.types.updates.ManagedBotUpdated;
import io.github.natanimn.telebof.types.updates.Message;
import io.github.natanimn.telebof.types.updates.MessageGenerationStopped;
import io.github.natanimn.telebof.types.updates.MessageReactionCountUpdated;
import io.github.natanimn.telebof.types.updates.MessageReactionUpdated;
import io.github.natanimn.telebof.types.updates.PaidMediaPurchased;
import io.github.natanimn.telebof.types.updates.Poll;
import io.github.natanimn.telebof.types.updates.PollAnswer;
import io.github.natanimn.telebof.types.updates.PreCheckoutQuery;
import io.github.natanimn.telebof.types.updates.ShippingQuery;
import io.github.natanimn.telebof.types.updates.TelegramUpdate;
import io.github.natanimn.telebof.types.updates.Update;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.Proxy;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * Main class of Telebof library
 * @author Natanim
 * @since 0.1
 */
final public class BotClient implements AutoCloseable {
    record UpdateInfo(TelegramUpdate update, Updates uname){}
    private Integer offset;
    private Thread pollingThread;
    private volatile CompletableFuture<Void> pollingCompletion = CompletableFuture.completedFuture(null);
    private volatile boolean closed;
    private long lastUpdateAt;
    private final Semaphore handlerSlots;
    private boolean skipOldUpdates;
    private final ExecutorService executor;
    private volatile User bot;
    private final StateMemoryStorage storage;
    private final Dispatcher dispatcher;
    public final BotContext context;
    private final Api api;
    private final GetUpdates getUpdates;
    private final ConcurrentMap<Function<Update, TelegramUpdate>, Updates> updateMap = new ConcurrentHashMap<>();

    private void init() {
        updateMap.put(Update::getMessage, Updates.MESSAGE);
        updateMap.put(Update::getCallbackQuery, Updates.CALLBACK_QUERY);
        updateMap.put(Update::getInlineQuery, Updates.INLINE_QUERY);
        updateMap.put(Update::getChannelPost, Updates.CHANNEL_POST);
        updateMap.put(Update::getMyChatMember, Updates.MY_CHAT_MEMBER);
        updateMap.put(Update::getEditedMessage, Updates.EDITED_MESSAGE);
        updateMap.put(Update::getEditedChannelPost, Updates.EDITED_CHANNEL_POST);
        updateMap.put(Update::getPoll, Updates.POLL);
        updateMap.put(Update::getChatMember, Updates.CHAT_MEMBER);
        updateMap.put(Update::getMessageReaction, Updates.MESSAGE_REACTION);
        updateMap.put(Update::getMessageReactionCount, Updates.MESSAGE_REACTION_COUNT);
        updateMap.put(Update::getChatBoost, Updates.CHAT_BOOST);
        updateMap.put(Update::getRemovedChatBoost, Updates.REMOVED_CHAT_BOOST);
        updateMap.put(Update::getPreCheckoutQuery, Updates.PRE_CHECKOUT_QUERY);
        updateMap.put(Update::getShippingQuery, Updates.SHIPPING_QUERY);
        updateMap.put(Update::getChatJoinRequest, Updates.CHAT_JOIN_REQUEST);
        updateMap.put(Update::getChosenInlineResult, Updates.CHOSEN_INLINE_RESULT);
        updateMap.put(Update::getPollAnswer, Updates.POLL_ANSWER);
        updateMap.put(Update::getBusinessConnection, Updates.BUSINESS_CONNECTION);
        updateMap.put(Update::getBusinessMessage, Updates.BUSINESS_MESSAGE);
        updateMap.put(Update::getEditedBusinessMessage, Updates.EDITED_BUSINESS_MESSAGE);
        updateMap.put(Update::getDeletedBusinessMessages, Updates.DELETED_BUSINESS_MESSAGES);
        updateMap.put(Update::getPurchasedPaidMedia, Updates.PURCHASED_PAID_MEDIA);
        updateMap.put(Update::getManagedBot, Updates.MANAGED_BOT);
        updateMap.put(Update::getGuestMessage, Updates.GUEST_MESSAGE);
        updateMap.put(Update::getSubscription, Updates.SUBSCRIPTION);
        updateMap.put(Update::getStoppedMessageGeneration, Updates.STOPPED_MESSAGE_GENERATION);
    }

    /**
     * @param botToken bot token obtained from @BotFather
     * @param skipOldUpdates skip last 24 hours update(supported on long polling)
     * @param limit number of updates to receive(supported on long polling)
     * @param offset offset (supported on long polling)
     * @param timeout timeout (supported on long polling)
     * @param allowedUpdates allowed updates to receive
     * @param proxy custom proxy
     * @param localBotApiUrl local bot api url
     * @param useTestServer test server
     * @param numThreads number of threads to run handlers parallel
     * @param useVirtualThread allow using virtual thread to process handlers
     */
    private BotClient(
            String botToken,
            boolean skipOldUpdates,
            int limit,
            Integer offset,
            int timeout,
            Updates[] allowedUpdates,
            Proxy proxy,
            String localBotApiUrl,
            boolean useTestServer,
            int numThreads,
            boolean useVirtualThread
    ) {
        init();
        this.skipOldUpdates = skipOldUpdates;
        this.offset = offset;
        this.storage = new StateMemoryStorage();
        if (useVirtualThread) {
            executor = Executors.newVirtualThreadPerTaskExecutor();
        } else {
            var pool = new ThreadPoolExecutor(numThreads, numThreads, 30, TimeUnit.SECONDS,
                    new LinkedBlockingQueue<>());
            pool.allowCoreThreadTimeOut(true);
            executor = pool;
        }
        handlerSlots = new Semaphore(useVirtualThread ? 256 : numThreads + 256);
        this.dispatcher = new Dispatcher<>();
        api = new Api(botToken, useTestServer, proxy, localBotApiUrl);
        getUpdates = new GetUpdates(api)
                .allowedUpdates(allowedUpdates)
                .limit(limit)
                .timeout(timeout);

        this.context = new BotContext(api, storage);
        BotLog.debug("BotClient initialized");
    }

    public BotClient(String botToken){
        this(
                botToken,
                true,
                100,
                null,
                20,
                null,
                null,
                null,
                false,
                2,
                false
        );
    }

    /**
     * A builder of <b>BotClient</b> class.
     * Through this class, you create a new object of <b>BotClient</b> class.
     */
    public static class Builder {
        private final String botToken;
        private String localBotApiUrl;
        private boolean skipOldUpdates;
        private Proxy proxy;
        private int limit;
        private Integer offset;
        private int timeout;
        private Updates[] allowedUpdates;
        private boolean useTestServer;
        private int numThreads;
        private boolean useVirtualThread;
        public Builder(String botToken){
            this.botToken = botToken;
            this.timeout = 20;
            this.localBotApiUrl = null;
            this.skipOldUpdates = true;
            this.limit = 100;
            this.allowedUpdates = null;
            this.offset = null;
            this.proxy = null;
            this.useTestServer = false;
            this.numThreads = 2;
            this.useVirtualThread = false;
        }

        /**
         * Optional. Default is 2
         * @param numThreads number of threads
         * @return {@link Builder}
         */
        public Builder numThreads(int numThreads){
            this.numThreads = numThreads;
            return this;
        }

        /**
         * Optional
         * @param localBotApiUrl local bot api url.
         * @return {@link Builder}
         * @see <a href="https://core.telegram.org/bots/api#using-a-local-bot-api-server">Using local bot api server</a>
         */
        public Builder localBotApiUrl(String localBotApiUrl){
            this.localBotApiUrl = localBotApiUrl;
            return this;
        }

        /**
         * Optional
         * @param skip skip last 24 hours update(supported on long polling)
         * @return {@link Builder}
         */
        public Builder skipOldUpdates(boolean skip){
            this.skipOldUpdates = skip;
            return this;
        }

        /**
         * Optional
         * @param proxy custom proxy server
         * @return {@link Builder}
         */
        public Builder proxy(Proxy proxy){
            this.proxy = proxy;
            return this;
        }

        /**
         * Optional
         * @param limit limit number of updates to receive(supported on long polling)
         * @return {@link Builder}
         */
        public Builder limit(int limit) {
            this.limit = limit;
            return this;
        }

        /**
         * Optional
         * @param timeout Timeout in seconds for long polling. Default is 20
         * @return {@link Builder}
         */
        public Builder timeout(int timeout) {
            this.timeout = timeout;
            return this;
        }

        /**
         * Optional
         * @param offset Identifier of the first update to be returned.
         * @return {@link Builder}
         */
        public Builder offset(int offset) {
            this.offset = offset;
            return this;
        }

        /**
         * Optional
         * @param allowedUpdates A JSON-serialized list of the update types you want your bot to receive.
         *                         Specify an empty list to receive all update types except {@link Update#getChatMember()}, {@link Update#getMessageReaction()},
         *                         and {@link Update#getMessageReactionCount()} (default). If not specified, the previous setting will be used.
         * @return {@link Builder}
         */
        public Builder allowedUpdates(Updates[] allowedUpdates) {
            this.allowedUpdates = allowedUpdates;
            return this;
        }

        /**
         * Optional
         * @param useTestServer Run the bot on test server
         * @return {@link Builder}
         */
        public Builder useTestServer(boolean useTestServer){
            this.useTestServer = useTestServer;
            return this;
        }

        /**
         * Optional
         * @param useVirtualThread enable processing handlers on virtual thread
         * @return {@link Builder}
         */
        public Builder useVirtualThread(boolean useVirtualThread){
            this.useVirtualThread = useVirtualThread;
            return this;
        }

        public BotClient build(){
            return new BotClient(
                    botToken,
                    skipOldUpdates,
                    limit,
                    offset,
                    timeout,
                    allowedUpdates,
                    proxy,
                    localBotApiUrl,
                    useTestServer,
                    numThreads,
                    useVirtualThread
            );
        }

    }

    /**
     * Use this method to register new handler for incoming {@link Update#getMessage()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onMessage(FilterExecutor executor, UpdateHandler<Message> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<Message>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.MESSAGE, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getCallbackQuery()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onCallback(FilterExecutor executor, UpdateHandler<CallbackQuery> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<CallbackQuery>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.CALLBACK_QUERY, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getInlineQuery()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onInline(FilterExecutor executor, UpdateHandler<InlineQuery> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<InlineQuery>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.INLINE_QUERY, map);

    }


    /**
     * Use this method to register new handler for incoming {@link Update#getPoll()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onPoll(FilterExecutor executor, UpdateHandler<Poll> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<Poll>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.POLL, map);

    }


    /**
     * Use this method to register new handler for incoming {@link Update#getMyChatMember()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onMyChatMember(FilterExecutor executor, UpdateHandler<ChatMemberUpdated> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<ChatMemberUpdated>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.MY_CHAT_MEMBER, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getPollAnswer()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onPollAnswer(FilterExecutor executor, UpdateHandler<PollAnswer> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<PollAnswer>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.POLL_ANSWER, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getPreCheckoutQuery()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onPreCheckout(FilterExecutor executor, UpdateHandler<PreCheckoutQuery> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<PreCheckoutQuery>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.PRE_CHECKOUT_QUERY, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getChatMember()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onChatMember(FilterExecutor executor, UpdateHandler<ChatMemberUpdated> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<ChatMemberUpdated>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.CHAT_MEMBER, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getEditedMessage()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onEditedMessage(FilterExecutor executor, UpdateHandler<Message> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<Message>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.EDITED_MESSAGE, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getChannelPost()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onChannelPost(FilterExecutor executor, UpdateHandler<Message> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<Message>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.CHANNEL_POST, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getEditedChannelPost()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onEditedChannelPost(FilterExecutor executor, UpdateHandler<Message> handler) {
        ConcurrentHashMap<FilterExecutor, UpdateHandler<Message>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.EDITED_CHANNEL_POST, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getChatJoinRequest()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onChatJoinRequest(FilterExecutor executor, UpdateHandler<ChatJoinRequest> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<ChatJoinRequest>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.CHAT_JOIN_REQUEST, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getChosenInlineResult()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onChosenInlineResult(FilterExecutor executor, UpdateHandler<ChosenInlineResult> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<ChosenInlineResult>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.CHOSEN_INLINE_RESULT, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getShippingQuery()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onShipping(FilterExecutor executor, UpdateHandler<ShippingQuery> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<ShippingQuery>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.SHIPPING_QUERY, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getMessageReaction()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onReaction(FilterExecutor executor, UpdateHandler<MessageReactionUpdated> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<MessageReactionUpdated>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.MESSAGE_REACTION, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getMessageReactionCount()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onReactionCount(FilterExecutor executor, UpdateHandler<MessageReactionCountUpdated> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<MessageReactionCountUpdated>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.MESSAGE_REACTION_COUNT, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getChatBoost()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onChatBoost(FilterExecutor executor, UpdateHandler<ChatBoostUpdated> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<ChatBoostUpdated>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.CHAT_BOOST, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getRemovedChatBoost()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onRemovedChatBoost(FilterExecutor executor, UpdateHandler<ChatBoostRemoved> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<ChatBoostRemoved>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.REMOVED_CHAT_BOOST, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getBusinessConnection()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onBusinessConnection(FilterExecutor executor, UpdateHandler<BusinessConnection> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<BusinessConnection>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.BUSINESS_CONNECTION, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getBusinessMessage()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onBusinessMessage(FilterExecutor executor, UpdateHandler<Message> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<Message>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.BUSINESS_MESSAGE, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getEditedBusinessMessage()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onEditedBusinessMessage(FilterExecutor executor, UpdateHandler<Message> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<Message>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.EDITED_BUSINESS_MESSAGE, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getDeletedBusinessMessages()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onDeletedBusinessMessage(FilterExecutor executor, UpdateHandler<BusinessMessagesDeleted> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<BusinessMessagesDeleted>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.DELETED_BUSINESS_MESSAGES, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getPurchasedPaidMedia()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onPurchasedPaidMedia(FilterExecutor executor, UpdateHandler<PaidMediaPurchased> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<PaidMediaPurchased>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.PURCHASED_PAID_MEDIA, map);
    }

    /**
     * Use this method to register new handler for incoming {@link Update#getManagedBot()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onManagedBotUpdated(FilterExecutor executor, UpdateHandler<ManagedBotUpdated> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<ManagedBotUpdated>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.MANAGED_BOT, map);
    }

    /**
     * Use this method to register new handler for incoming {@link Update#getGuestMessage()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onGuest(FilterExecutor executor, UpdateHandler<Message> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<Message>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.GUEST_MESSAGE, map);
    }

    /**
     * Use this method to register new handler for incoming {@link Update#getSubscription()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onBotSubscription(FilterExecutor executor, UpdateHandler<BotSubscriptionUpdated> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<BotSubscriptionUpdated>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.SUBSCRIPTION, map);
    }


    /**
     * Use this method to register new handler for incoming {@link Update#getStoppedMessageGeneration()} update.
     * @param executor pre-defined or user-defined filter
     * @param handler a handler to be executed
     */
    @SuppressWarnings("unchecked")
    public void onStoppedMessageGeneration(FilterExecutor executor, UpdateHandler<MessageGenerationStopped> handler){
        ConcurrentHashMap<FilterExecutor, UpdateHandler<MessageGenerationStopped>> map = new ConcurrentHashMap<>();
        map.put(executor, handler);
        this.dispatcher.add(Updates.STOPPED_MESSAGE_GENERATION, map);
    }

    private void addMessageHandler(MessageHandler handler, MethodHandle method){
        MessageHandlerMeta meta = new MessageHandlerMeta(handler, method);
        onMessage(meta::matches, method::invoke);
    }

    private void addEditedMessageHandler(EditedMessageHandler handler, MethodHandle method) {
        var meta = new EditedMessageHandlerMeta(handler, method);
        onEditedMessage(meta::matches, method::invoke);
    }

    private void addCallbackHandler(CallbackHandler handler, MethodHandle method){
        var meta = new CallbackHandlerMeta(handler, method);
        onCallback(meta::matches, method::invoke);
    }

    private void addChannelPostHandler(ChannelPostHandler handler, MethodHandle method) {
        var meta = new ChannelPostHandlerMeta(handler, method);
        onChannelPost(meta::matches, method::invoke);
    }

    private void addEditedChannelPostHandler(EditedChannelPostHandler handler, MethodHandle method) {
        var meta = new EditedChannelPostHandlerMeta(handler, method);
        onEditedChannelPost(meta::matches, method::invoke);
    }

    private void addInlineHandler(InlineHandler handler, MethodHandle method) {
        var meta = new InlineHandlerMeta(handler, method);
        onInline(meta::matches, method::invoke);
    }

    private void addPollHandler(PollHandler handler, MethodHandle method) {
        var meta = new PollHandlerMeta(handler, method);
        onPoll(meta::matches, method::invoke);
    }

    private void addPollAnswerHandler(PollAnswerHandler handler, MethodHandle method) {
        var meta = new PollAnswerHandlerMeta(handler, method);
        onPollAnswer(meta::matches, method::invoke);
    }

    private void addReactionHandler(ReactionHandler handler, MethodHandle method) {
        var meta = new ReactionHandlerMeta(handler, method);
        onReaction(meta::matches, method::invoke);
    }

    private void addReactionCountHandler(ReactionCountHandler handler, MethodHandle method) {
        var meta = new ReactionCountHandlerMeta(handler, method);
        onReactionCount(meta::matches, method::invoke);
    }

    private void addChatJoinRequestHandler(ChatJoinRequestHandler handler, MethodHandle method) {
        var meta = new ChatJoinRequestHandlerMeta(handler, method);
        onChatJoinRequest(meta::matches, method::invoke);
    }

    private void addPurchasedPaidMediaHandler(PurchasedPaidMediaHandler handler, MethodHandle method) {
        var meta = new PurchasedPaidMediaHandlerMeta(handler, method);
        onPurchasedPaidMedia(meta::matches, method::invoke);
    }

    private void addPreCheckoutHandler(PreCheckoutHandler handler, MethodHandle method) {
        var meta = new PreCheckoutHandlerMeta(handler, method);
        onPreCheckout(meta::matches, method::invoke);
    }

    private void addShippingHandler(ShippingHandler handler, MethodHandle method) {
        var meta = new ShippingHandlerMeta(handler, method);
        onShipping(meta::matches, method::invoke);
    }

    private void addChatBoostHandler(ChatBoostHandler handler, MethodHandle method) {
        var meta = new ChatBoostHandlerMeta(handler, method);
        onChatBoost(meta::matches, method::invoke);
    }

    private void addChatMemberHandler(ChatMemberHandler handler, MethodHandle method) {
        var meta = new ChatMemberHandlerMeta(handler, method);
        onChatMember(meta::matches, method::invoke);
    }

    private void addMyChatMemberHandler(MyChatMemberHandler handler, MethodHandle method) {
        var meta = new MyChatMemberHandlerMeta(handler, method);
        onMyChatMember(meta::matches, method::invoke);
    }

    private void addRemovedChatBoostHandler(RemovedChatBoostHandler handler, MethodHandle method) {
        var meta = new RemovedChatBoostHandlerMeta(handler, method);
        onRemovedChatBoost(meta::matches, method::invoke);
    }

    private void addBusinessMessageHandler(BusinessMessageHandler handler, MethodHandle method) {
        var meta = new BusinessMessageHandlerMeta(handler, method);
        onBusinessMessage(meta::matches, method::invoke);
    }

    private void addBusinessConnectionHandler(BusinessConnectionHandler handler, MethodHandle method) {
        var meta = new BusinessConnectionHandlerMeta(handler, method);
        onBusinessConnection(meta::matches, method::invoke);
    }

    private void addDeletedBusinessMessageHandler(DeletedBusinessMessageHandler handler, MethodHandle method) {
        var meta = new DeletedBusinessMessageHandlerMeta(handler, method);
        onDeletedBusinessMessage(meta::matches, method::invoke);
    }

    private void addEditedBusinessMessageHandler(EditedBusinessMessageHandler handler, MethodHandle method) {
        var meta = new EditedBusinessMessageHandlerMeta(handler, method);
        onEditedBusinessMessage(meta::matches, method::invoke);
    }

    private void addChosenInlineHandler(ChosenInlineHandler handler, MethodHandle method) {
        var meta = new ChosenInlineHandlerMeta(handler, method);
        onChosenInlineResult(meta::matches, method::invoke);
    }

    private void addManagedBotHandler(ManagedBotHandler handler, MethodHandle method) {
        var meta = new ManagedBotHandlerMeta(handler, method);
        onManagedBotUpdated(meta::matches, method::invoke);
    }

    private void addGuestHandler(GuestHandler handler, MethodHandle method){
        var meta = new GuestHandlerMeta(handler, method);
        onGuest(meta::matches, method::invoke);
    }

    private void addBotSubscriptionHandler(BotSubscriptionHandler handler, MethodHandle method){
        var meta = new BotSubscriptionHandlerMeta(handler, method);
        onBotSubscription(meta::matches, method::invoke);
    }

    private void addStoppedMessageGenerationHandler(StoppedMessageGenerationHandler handler, MethodHandle method){
        var meta = new StoppedMessageGenerationHandlerMeta(handler, method);
        onStoppedMessageGeneration(meta::matches, method::invoke);
    }

    private void addToList(MethodHandle handle, Method method, List<AnnotatedHandler> annotatedMethods){
        for (var anno : method.getDeclaredAnnotationsByType(MessageHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(CallbackHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(EditedMessageHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(ChannelPostHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(ChannelPostHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(EditedChannelPostHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(InlineHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(PollHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(PollAnswerHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(ReactionHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(ReactionCountHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(ChatJoinRequestHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(PurchasedPaidMediaHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(PreCheckoutHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(ShippingHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(ChatBoostHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(ChatMemberHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(MyChatMemberHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(RemovedChatBoostHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(BusinessMessageHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(BusinessConnectionHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(DeletedBusinessMessageHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(EditedBusinessMessageHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(ChosenInlineHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(ManagedBotHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(GuestHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(BotSubscriptionHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
        for (var anno : method.getDeclaredAnnotationsByType(StoppedMessageGenerationHandler.class))
            annotatedMethods.add(new AnnotatedHandler(handle, anno, anno.priority()));
    }

    public void addHandlers(List<Handler> handlers){
        BotLog.debug("Adding {0} handlers class", handlers.size());
        List<Handler> newHandlers = new ArrayList<>(handlers.size());
        newHandlers.addAll(handlers);
        newHandlers.sort(Comparator.comparingInt(Handler::priority));
        newHandlers.forEach(handler -> addHandler(handler.clazz()));

    }

    public void addHandler(Object object) {
        try {
            var clazz = object.getClass();
            var lookup = MethodHandles.privateLookupIn(clazz, MethodHandles.lookup());
            List<AnnotatedHandler> annotatedMethods = new ArrayList<>();

            for (var method : clazz.getDeclaredMethods()) {
                var handle = lookup.unreflect(method);

                if (!Modifier.isStatic(method.getModifiers())) handle = handle.bindTo(object);
                addToList(handle, method, annotatedMethods);
            }

            annotatedMethods.sort(Comparator.comparingInt(AnnotatedHandler::getOrder));

            for (AnnotatedHandler handler : annotatedMethods) {
                if (handler.getAnnotation() instanceof MessageHandler mh)
                    addMessageHandler(mh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof EditedMessageHandler emh)
                    addEditedMessageHandler(emh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof CallbackHandler ch)
                    addCallbackHandler(ch, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof ChannelPostHandler cph)
                    addChannelPostHandler(cph, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof EditedChannelPostHandler ecph)
                    addEditedChannelPostHandler(ecph, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof InlineHandler ih)
                    addInlineHandler(ih, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof PollHandler ph)
                    addPollHandler(ph, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof PollAnswerHandler pah)
                    addPollAnswerHandler(pah, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof ReactionHandler rh)
                    addReactionHandler(rh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof ReactionCountHandler rch)
                    addReactionCountHandler(rch, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof ChatJoinRequestHandler cjrh)
                    addChatJoinRequestHandler(cjrh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof PurchasedPaidMediaHandler ppmh)
                    addPurchasedPaidMediaHandler(ppmh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof PreCheckoutHandler pch)
                    addPreCheckoutHandler(pch, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof ShippingHandler sh)
                    addShippingHandler(sh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof ChatBoostHandler cbh)
                    addChatBoostHandler(cbh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof ChatMemberHandler cmh)
                    addChatMemberHandler(cmh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof MyChatMemberHandler mcmh)
                    addMyChatMemberHandler(mcmh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof RemovedChatBoostHandler rcbh)
                    addRemovedChatBoostHandler(rcbh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof BusinessMessageHandler bmh)
                    addBusinessMessageHandler(bmh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof BusinessConnectionHandler bch)
                    addBusinessConnectionHandler(bch, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof DeletedBusinessMessageHandler dbmh)
                    addDeletedBusinessMessageHandler(dbmh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof EditedBusinessMessageHandler ebmh)
                    addEditedBusinessMessageHandler(ebmh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof ChosenInlineHandler cih)
                    addChosenInlineHandler(cih, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof ManagedBotHandler mbh)
                    addManagedBotHandler(mbh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof GuestHandler gh)
                    addGuestHandler(gh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof BotSubscriptionHandler bsh)
                    addBotSubscriptionHandler(bsh, handler.getMethodHandle());
                else if (handler.getAnnotation() instanceof StoppedMessageGenerationHandler stmh)
                    addStoppedMessageGenerationHandler(stmh, handler.getMethodHandle());
            }

        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private <T extends TelegramUpdate> void executeUpdate(
            Updates updateName,
            Filter filter,
            TelegramUpdate update
    ){
        List<ConcurrentHashMap<FilterExecutor, UpdateHandler<T>>> execs = dispatcher.get(updateName);
        if (execs != null) {
            for (var exec : execs) {
                for (var entry : exec.entrySet()) {
                    FilterExecutor filterExecutor = entry.getKey();
                    UpdateHandler<T> handler = entry.getValue();
                    boolean matches;
                    try {
                        matches = filterExecutor.execute(filter);
                    } catch (RuntimeException e) {
                        BotLog.error("Filter failed for {0}: {1}", updateName, e.getClass().getSimpleName());
                        continue;
                    }
                    if (!matches) continue;
                    Runnable task = () -> {
                        try {
                            handler.invoke(context, (T) update);
                        } catch (Throwable e) {
                            BotLog.error("Handler failed for {0}: {1}", updateName, e.getClass().getSimpleName());
                        }
                    };
                    if (!handlerSlots.tryAcquire()) {
                        if (!closed) task.run();
                        return;
                    }
                    try {
                        executor.execute(() -> {
                            try {
                                task.run();
                            } finally {
                                handlerSlots.release();
                            }
                        });
                    } catch (RuntimeException e) {
                        handlerSlots.release();
                        throw e;
                    }
                    return;
                }
            }
        }
    }

    /** Stops polling and cancels the active polling call. */
    public synchronized void stop() {
        if (pollingThread != null) pollingThread.interrupt();
    }

    public User me() {
        User current = bot;
        if (current == null) throw new TelegramError("The bot hasn't started yet");
        return current;
    }
    private UpdateInfo getInfoFromUpdate(Update update) {
        for (var entry : updateMap.entrySet()) {
            TelegramUpdate val = entry.getKey().apply(update);
            if (val != null) {
                return new UpdateInfo(val, entry.getValue());
            }
        }
        return null;
    }

    /**
     * Process updates retrieved from long polling or webhook
     * @param updates array of {@link Update}
     */
    public void processUpdates(List<Update> updates) {
        for (Update update : updates) {
            if (Thread.currentThread().isInterrupted() || closed) return;
            if (update == null) continue;
            try {
                UpdateInfo info = getInfoFromUpdate(update);
                if (info != null) executeUpdate(info.uname(), new Filter(update, storage), info.update());
            } catch (RuntimeException e) {
                BotLog.error("Dispatch failed for update {0}: {1}", update.getUpdateId(), e.getClass().getSimpleName());
            }
        }
    }

    private static <R> R awaitPollingRequest(AbstractBaseRequest<?, R> request) throws InterruptedException {
        var future = request.submit();
        try {
            return future.get();
        } catch (InterruptedException e) {
            future.cancel(true);
            throw e;
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException failure) throw failure;
            throw new RuntimeException(e.getCause());
        }
    }

    private void retrieveUpdates() throws InterruptedException {
        if (skipOldUpdates) {
            List<Update> tail = awaitPollingRequest(new GetUpdates(api).offset(-1).limit(1).timeout(0));
            int lastId = tail.stream().mapToInt(Update::getUpdateId).max().orElse(0);
            offset = lastId == 0 ? null : lastId + 1;
            skipOldUpdates = false;
        }
        // A new ID sequence can begin after a week without updates.
        if (lastUpdateAt != 0 && System.nanoTime() - lastUpdateAt >= TimeUnit.DAYS.toNanos(6))
            offset = null;
        List<Update> updates = awaitPollingRequest(getUpdates.offset(offset));
        updates.sort(Comparator.comparingInt(Update::getUpdateId));
        boolean advanced = false;
        for (Update update : updates) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            if (offset != null && update.getUpdateId() < offset) continue;
            processUpdates(List.of(update));
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            offset = update.getUpdateId() + 1;
            lastUpdateAt = System.nanoTime();
            advanced = true;
        }
        if (!advanced) Thread.sleep(100);
    }

    private void runPolling(CompletableFuture<Void> ready, CompletableFuture<Void> completion) {
        Throwable failure = null;
        try {
            bot = awaitPollingRequest(context.getMe());
            ready.complete(null);
            int failures = 0;
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    retrieveUpdates();
                    failures = 0;
                } catch (RuntimeException error) {
                    if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
                    int status = error instanceof TelegramApiException telegram ? telegram.getErrorCode()
                            : error instanceof HttpError http ? http.getStatusCode() : 0;
                    if (status == 400 || status == 401 || status == 403 || status == 409
                            || error instanceof TelegramError
                            || skipOldUpdates && (error instanceof IndeterminateRequestException
                                    || error instanceof InvalidResponseException || error instanceof HttpError))
                        throw error;
                    int delay = 1 << Math.min(failures++, 4);
                    if (error instanceof FloodError flood && flood.getParameters() != null
                            && flood.getParameters().getRetryAfter() != null)
                        delay = Math.max(delay, flood.getParameters().getRetryAfter());
                    BotLog.warn("Polling request failed ({0}), retry in {1} seconds",
                            error.getClass().getSimpleName(), delay);
                    Thread.sleep(TimeUnit.SECONDS.toMillis(delay));
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Throwable e) {
            failure = e;
        } finally {
            synchronized (this) {
                pollingThread = null;
            }
            if (failure == null) {
                ready.cancel(false);
                completion.complete(null);
            } else {
                ready.completeExceptionally(failure);
                completion.completeExceptionally(failure);
            }
        }
    }

    /** Starts long polling after authorizing the bot. */
    public void startPolling() {
        var ready = new CompletableFuture<Void>();
        Thread worker;
        synchronized (this) {
            if (closed) throw new IllegalStateException("Bot client is closed");
            if (pollingThread != null) throw new IllegalStateException("Polling is already running");
            var completion = new CompletableFuture<Void>();
            pollingCompletion = completion;
            worker = Thread.ofPlatform().name("telebof-polling").unstarted(() -> runPolling(ready, completion));
            pollingThread = worker;
            worker.start();
        }
        try {
            ready.get();
        } catch (InterruptedException e) {
            worker.interrupt();
            Thread.currentThread().interrupt();
            throw new CancellationException("Interrupted while starting polling");
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException failure) throw failure;
            if (e.getCause() instanceof Error failure) throw failure;
            throw new RuntimeException(e.getCause());
        }
    }

    /** Completes when the current polling run stops or fails. */
    public CompletableFuture<Void> pollingCompletion() {
        return pollingCompletion.copy();
    }

    /** Stops polling and releases the bot's executors and connections. */
    @Override
    public synchronized void close() {
        if (closed) return;
        closed = true;
        stop();
        handlerSlots.release(executor.shutdownNow().size());
        api.close();
    }
}
