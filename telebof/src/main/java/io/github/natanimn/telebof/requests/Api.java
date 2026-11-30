package io.github.natanimn.telebof.requests;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import io.github.natanimn.telebof.ApiResponse;
import io.github.natanimn.telebof.async.AsyncCallback;
import io.github.natanimn.telebof.exceptions.ConnectionError;
import io.github.natanimn.telebof.exceptions.HttpError;
import io.github.natanimn.telebof.exceptions.IndeterminateRequestException;
import io.github.natanimn.telebof.exceptions.InvalidResponseException;
import io.github.natanimn.telebof.exceptions.TelegramApiException;
import io.github.natanimn.telebof.exceptions.TelegramError;
import io.github.natanimn.telebof.log.BotLog;
import io.github.natanimn.telebof.types.input.InputMedia;
import io.github.natanimn.telebof.types.input.InputPollOption;
import io.github.natanimn.telebof.Util;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okio.BufferedSink;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Type;
import java.net.ConnectException;
import java.net.Proxy;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.Arrays;
import java.util.HashMap;
import java.util.function.Supplier;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * A class to interact with telegram server
 * @author Natanim
 * @since 0.1
 */
public class Api implements AutoCloseable {

    protected int TIMEOUT = 120;
    private final String URL;
    private final String FILE_URL;
    private final OkHttpClient client;
    private final Gson gson = new Gson();
    private final String botToken;
    private final Semaphore asyncSlots = new Semaphore(256);
    private static final int MAX_API_RESPONSE_BYTES = 32 * 1024 * 1024;
    private static final int MAX_FILE_BYTES = 20 * 1024 * 1024;
    private static final int MAX_LOCAL_FILE_BYTES = 128 * 1024 * 1024;
    private final boolean local;
    private final Set<Call> calls = new HashSet<>();
    private boolean closed;

    public Api(String botToken, boolean useTestServer, Proxy proxy, @Nullable String localBotAPiUrl){
        this(botToken, useTestServer, proxy, localBotAPiUrl, 120_000);
    }

    Api(String botToken, boolean useTestServer, Proxy proxy, String localBotApiUrl, long timeoutMillis) {
        this.botToken = botToken;
        this.client = new OkHttpClient.Builder()
                .readTimeout(timeoutMillis, TimeUnit.MILLISECONDS)
                .connectTimeout(timeoutMillis, TimeUnit.MILLISECONDS)
                .writeTimeout(timeoutMillis, TimeUnit.MILLISECONDS)
                .callTimeout(timeoutMillis, TimeUnit.MILLISECONDS)
                .proxy(proxy)
                .retryOnConnectionFailure(false)
                .followRedirects(false)
                .followSslRedirects(false)
                .build();

        local = localBotApiUrl != null && !localBotApiUrl.isEmpty();
        String root = local ? localBotApiUrl.replaceFirst("/+$", "") : "https://api.telegram.org";
        boolean template = local && root.contains("%s");
        URL = template ? root : root + "/bot%s" + (useTestServer ? "/test/%s" : "/%s");
        String fileRoot = template ? HttpUrl.get(root.replace("%s", "placeholder")).newBuilder().encodedPath("/").query(null).build().toString().replaceFirst("/$", "") : root;
        FILE_URL = fileRoot + "/file/bot%s" + (useTestServer ? "/test" : "");
    }

    private RequestBody prepareRequest(AbstractBaseRequest<?, ?> request) {
        synchronized (request) {
            if (request.hasMultipart() || request.getParameters().values().stream().anyMatch(Api::needsAttachment))
                return buildMultipartBody(request);
            return buildJsonBody(request);
        }
    }

    private static boolean needsAttachment(Object value) {
        if (value instanceof InputMedia media) return media.hasFile();
        if (value instanceof InputMedia[] media)
            return Arrays.stream(media).anyMatch(Api::needsAttachment);
        if (value instanceof InputPollOption[] options)
            return Arrays.stream(options).anyMatch(option -> option != null && needsAttachment(option.getMedia()));
        return false;
    }
    private RequestBody buildMultipartBody(AbstractBaseRequest<?, ?> request) {
        MultipartBody.Builder builder = new MultipartBody.Builder()
                .setType(MultipartBody.FORM);

        MediaType contentType = MediaType.parse(request.getContentType());

        request.getParameters().entrySet().stream()
                .filter(entry -> entry.getValue() != null)
                .forEach(entry -> addMultipartPart(builder, entry, contentType));

        return builder.build();
    }

    private void addMultipartPart(MultipartBody.Builder builder,
                                  Map.Entry<String, Object> entry,
                                  MediaType contentType) {
        String name = entry.getKey();
        Object value = entry.getValue();
        if (value instanceof File file) {
            builder.addFormDataPart(name, file.getName(), RequestBody.create(file, contentType));
        } else if (value instanceof InputMedia media) {
            builder.addFormDataPart(name, encodeMedia(builder, media, contentType).toString());
        } else if (value instanceof InputMedia[] media) {
            JsonArray array = new JsonArray();
            for (InputMedia item : media) array.add(encodeMedia(builder, item, contentType));
            builder.addFormDataPart(name, array.toString());
        } else if (value instanceof InputPollOption[] options) {
            JsonArray array = new JsonArray();
            for (InputPollOption option : options) {
                JsonElement json = gson.toJsonTree(option);
                if (option != null && needsAttachment(option.getMedia()))
                    json.getAsJsonObject().add("media", encodeMedia(builder, option.getMedia(), contentType));
                array.add(json);
            }
            builder.addFormDataPart(name, array.toString());
        } else {
            builder.addFormDataPart(name, convertToString(value));
        }
    }

    private JsonElement encodeMedia(MultipartBody.Builder builder, InputMedia media, MediaType contentType) {
        JsonElement json = gson.toJsonTree(media);
        if (media == null || !media.hasFile()) return json;

        Map<String, File> files = new HashMap<>();
        Map<String, String> attachments = new HashMap<>();
        for (File file : media.getFiles()) {
            String name = file.getName();
            File previous = files.putIfAbsent(name, file);
            if (previous != null) {
                if (!previous.equals(file))
                    throw new IllegalArgumentException("Distinct files in one media object share an attachment name");
                continue;
            }
            String part = "file_" + UUID.randomUUID();
            attachments.put("attach://" + name, "attach://" + part);
            builder.addFormDataPart(part, name, RequestBody.create(file, contentType));
        }
        for (var entry : json.getAsJsonObject().entrySet()) {
            JsonElement field = entry.getValue();
            if (!field.isJsonPrimitive() || !field.getAsJsonPrimitive().isString()) continue;
            String attachment = attachments.get(field.getAsString());
            if (attachment != null) entry.setValue(new JsonPrimitive(attachment));
        }
        return json;
    }
    private String convertToString(Object value) {
        if (value.getClass().isPrimitive() || value instanceof Number ||
                value instanceof Boolean || value instanceof Character ||
                value instanceof String) {
            return String.valueOf(value);
        }
        if (value instanceof Enum<?>) return gson.toJsonTree(value).getAsString();
        return gson.toJson(value);
    }

    private RequestBody buildJsonBody(AbstractBaseRequest<?, ?> request) {
        return RequestBody.create(
                gson.toJson(request.getParameters()),
                MediaType.get("application/json; charset=utf-8")
        );
    }

    private Call newPostCall(AbstractBaseRequest<?, ?> baseRequest) {
        if (botToken == null || botToken.isEmpty()) throw new TelegramError("Undefined botToken");
        RequestBody body = prepareRequest(baseRequest);
        RequestBody singleUseBody = new RequestBody() {
            @Override public MediaType contentType() { return body.contentType(); }
            @Override public long contentLength() throws IOException { return body.contentLength(); }
            @Override public void writeTo(@NotNull BufferedSink sink) throws IOException { body.writeTo(sink); }
            @Override public boolean isOneShot() { return true; }
        };
        Request request;
        try {
            request = new Request.Builder()
                    .url(String.format(URL, botToken, baseRequest.getMethodName()))
                    .post(singleUseBody)
                    .build();
        } catch (IllegalArgumentException e) {
            throw new TelegramError("Invalid Bot API endpoint");
        }
        return register(request);
    }

    private synchronized Call register(Request request) {
        if (closed) throw new IllegalStateException("Bot API is closed");
        Call call = client.newCall(request);
        calls.add(call);
        return call;
    }

    private void finished(Call call) {
        boolean drained;
        synchronized (this) {
            calls.remove(call);
            drained = closed && calls.isEmpty();
        }
        if (drained) releaseTransport();
    }

    private RuntimeException transportFailure(IOException e) {
        if (e instanceof UnknownHostException || e instanceof ConnectException)
            return new ConnectionError("Unable to connect to the Bot API");
        return new IndeterminateRequestException("Bot API request ended without a complete response");
    }

    private byte[] readBody(Response response, int limit) throws IOException {
        if (response.body().contentLength() > limit)
            throw new InvalidResponseException("Bot API response exceeds the size limit");
        try (var stream = response.body().byteStream()) {
            byte[] bytes = stream.readNBytes(limit + 1);
            if (bytes.length > limit)
                throw new InvalidResponseException("Bot API response exceeds the size limit");
            return bytes;
        }
    }

    private <T> ApiResponse<T> decode(Response response, Type type) throws IOException {
        ApiResponse<T> result;
        try {
            byte[] bytes = readBody(response, MAX_API_RESPONSE_BYTES);
            String json = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            result = Util.parseApiResponse(json, type, botToken);
        } catch (CharacterCodingException e) {
            if (!response.isSuccessful()) throw new HttpError(response.code());
            throw new InvalidResponseException("Bot API response is not valid UTF-8");
        } catch (InvalidResponseException e) {
            if (!response.isSuccessful()) throw new HttpError(response.code());
            throw e;
        }
        if (!response.isSuccessful() && result.isOk()) throw new HttpError(response.code());
        return result;
    }

    public <T> ApiResponse<T> postRequest(AbstractBaseRequest<?, ?> baseRequest) {
        ResponseReader<ApiResponse<T>> reader = response -> decode(response, baseRequest.getResponseType());
        if (Thread.currentThread().isVirtual()) return awaitOnPlatform(() -> newPostCall(baseRequest), reader);
        Call call = newPostCall(baseRequest);
        try (Response response = call.execute()) {
            return reader.read(response);
        } catch (IOException e) {
            throw transportFailure(e);
        } finally {
            finished(call);
        }
    }

    private interface ResponseReader<T> {
        T read(Response response) throws IOException;
    }

    private <T> T awaitOnPlatform(Supplier<Call> factory, ResponseReader<T> reader) {
        // OkHttp can block while holding a connection monitor on Java 21.
        var future = new CompletableFuture<T>();
        var call = enqueue(factory, reader, completionCallback(future));
        try {
            return future.get();
        } catch (InterruptedException e) {
            if (call != null) call.cancel();
            Thread.currentThread().interrupt();
            throw new CancellationException("Interrupted while waiting for the Bot API");
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException failure) throw failure;
            throw new RuntimeException(e.getCause());
        }
    }

    private <T> Call enqueue(Supplier<Call> factory, ResponseReader<T> reader, AsyncCallback<T> callback) {
        Objects.requireNonNull(callback, "callback");
        if (!asyncSlots.tryAcquire()) {
            notifyCallback(callback, null, new RejectedExecutionException("Too many pending Bot API requests"));
            return null;
        }

        Call call;
        try {
            call = factory.get();
        } catch (RuntimeException e) {
            asyncSlots.release();
            notifyCallback(callback, null, e);
            return null;
        }

        call.enqueue(new Callback() {
            @Override
            public void onFailure(@NotNull Call call, @NotNull IOException e) {
                complete(null, transportFailure(e));
            }

            @Override
            public void onResponse(@NotNull Call call, @NotNull Response response) {
                T value = null;
                Exception error = null;
                try (response) {
                    value = reader.read(response);
                } catch (IOException e) {
                    error = transportFailure(e);
                } catch (RuntimeException e) {
                    error = e;
                }
                complete(value, error);
            }

            private void complete(T value, Exception error) {
                finished(call);
                asyncSlots.release();
                notifyCallback(callback, value, error);
            }
        });
        return call;
    }

    private static <T> void notifyCallback(AsyncCallback<T> callback, T value, Exception error) {
        try {
            if (error == null) callback.onSuccess(value);
            else callback.onFailure(error);
        } catch (RuntimeException e) {
            BotLog.error("Bot API callback failed: {0}", e.getClass().getSimpleName());
        }
    }
    public <T> void postAsyncRequest(AbstractBaseRequest<?, ?> baseRequest, AsyncCallback<T> callback) {
        enqueue(() -> newPostCall(baseRequest),
                response -> checkedResult(this.<T>decode(response, baseRequest.getResponseType())), callback);
    }

    private static <R> R checkedResult(ApiResponse<R> response) {
        if (!response.isOk()) throw TelegramApiException.throwIt(response);
        return response.getResult();
    }

    public <T, R> R makeRequest(AbstractBaseRequest<T, R> request) {
        return checkedResult(this.<R>postRequest(request));
    }

    public <T, R> void makeAsyncRequest(AbstractBaseRequest<T, R> request, AsyncCallback<R> callback) {
        postAsyncRequest(request, callback);
    }

    <R> CompletableFuture<R> submit(AbstractBaseRequest<?, R> request) {
        var future = new CompletableFuture<R>();
        Call call = enqueue(() -> newPostCall(request),
                response -> checkedResult(this.<R>decode(response, request.getResponseType())), completionCallback(future));
        if (call != null) future.whenComplete((value, error) -> {
            if (future.isCancelled()) call.cancel();
        });
        return future;
    }

    private static <T> AsyncCallback<T> completionCallback(CompletableFuture<T> future) {
        return new AsyncCallback<>() {
            @Override public void onSuccess(T value) { future.complete(value); }
            @Override public void onFailure(Exception e) { future.completeExceptionally(e); }
        };
    }
    public byte[] downloadFile(String filePath) {
        try {
            synchronized (this) {
                if (closed) throw new IllegalStateException("Bot API is closed");
            }
            if (local && new File(filePath).isAbsolute()) {
                try (var stream = Files.newInputStream(Path.of(filePath))) {
                    byte[] data = stream.readNBytes(MAX_LOCAL_FILE_BYTES + 1);
                    if (data.length > MAX_LOCAL_FILE_BYTES)
                        throw new InvalidResponseException("File exceeds the download size limit");
                    return data;
                }
            }
            var urlBuilder = HttpUrl.get(FILE_URL.formatted(botToken)).newBuilder();
            for (String segment : filePath.split("/", -1)) {
                if (segment.isEmpty() || segment.equals(".") || segment.equals(".."))
                    throw new IllegalArgumentException("Invalid file path segment");
                urlBuilder.addPathSegment(segment);
            }
            HttpUrl url = urlBuilder.build();
            Request request = new Request.Builder().url(url).build();
            if (Thread.currentThread().isVirtual()) return awaitOnPlatform(() -> register(request), this::readFile);
            Call call = register(request);
            try (Response response = call.execute()) {
                return readFile(response);
            } finally {
                finished(call);
            }
        } catch (IllegalArgumentException e) {
            throw new TelegramError("Invalid Bot API file path or endpoint");
        } catch (IOException | IndeterminateRequestException e) {
            throw new ConnectionError("Unable to read the Bot API file");
        }
    }
    private byte[] readFile(Response response) throws IOException {
        if (response.code() != 200) throw new HttpError(response.code());
        return readBody(response, local ? MAX_LOCAL_FILE_BYTES : MAX_FILE_BYTES);
    }

    @Override
    public void close() {
        Set<Call> pending;
        synchronized (this) {
            if (closed) return;
            closed = true;
            pending = Set.copyOf(calls);
        }
        pending.forEach(Call::cancel);
        if (pending.isEmpty()) releaseTransport();
    }

    private void releaseTransport() {
        client.dispatcher().executorService().shutdown();
        client.connectionPool().evictAll();
    }
}