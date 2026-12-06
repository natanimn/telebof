package io.github.natanimn.telebof.requests;

import com.google.gson.Gson;
import io.github.natanimn.telebof.ApiResponse;
import io.github.natanimn.telebof.Util;
import io.github.natanimn.telebof.async.AsyncCallback;
import io.github.natanimn.telebof.enums.ParseMode;
import io.github.natanimn.telebof.exceptions.ConnectionError;
import io.github.natanimn.telebof.exceptions.TelegramApiException;
import io.github.natanimn.telebof.exceptions.TelegramError;
import io.github.natanimn.telebof.exceptions.TimeoutException;
import io.github.natanimn.telebof.log.BotLog;
import io.github.natanimn.telebof.types.input.InputMedia;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.net.Proxy;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * A class to interact with telegram server
 * @author Natanim
 * @since 0.1
 */
public class Api {

    protected int TIMEOUT = 120;
    private final String URL;
    private final HttpUrl fileBaseUrl;
    private final boolean fileTestServer;
    private final OkHttpClient client;
    private final Gson gson = new Gson();
    private final String botToken;
    private final Request.Builder builder;
    private final int MAX_RETRY = 5;

    public Api(String botToken, boolean useTestServer, Proxy proxy, @Nullable String localBotAPiUrl){
        this.botToken = botToken;

        this.client = new OkHttpClient.Builder()
                .readTimeout(TIMEOUT, TimeUnit.SECONDS)
                .connectTimeout(TIMEOUT, TimeUnit.SECONDS)
                .writeTimeout(TIMEOUT, TimeUnit.SECONDS)
                .proxy(proxy)
                .retryOnConnectionFailure(true)
                .build();

        this.builder = new Request.Builder();
        FileEndpoint fileEndpoint = resolveFileEndpoint(localBotAPiUrl, useTestServer);
        this.fileBaseUrl = fileEndpoint.baseUrl();
        this.fileTestServer = fileEndpoint.testServer();

        if (localBotAPiUrl != null && !localBotAPiUrl.isEmpty())
            this.URL = localBotAPiUrl;
        else
            this.URL = "https://api.telegram.org/bot%s" + (useTestServer ? "/test/%s" : "/%s");
    }

    private record FileEndpoint(HttpUrl baseUrl, boolean testServer) {}

    /**
     * Resolves the base URL used to download files. The configured Bot API URL may be
     * either a base URL or a legacy template containing {@code %s} placeholders.
     * Template URLs are parsed without using {@link String#format(String, Object...)},
     * because the configured URL may contain percent-encoded characters.
     */
    private static FileEndpoint resolveFileEndpoint(@Nullable String localBotApiUrl, boolean useTestServer) {
        try {
            if (localBotApiUrl == null || localBotApiUrl.isEmpty()) {
                return new FileEndpoint(HttpUrl.get("https://api.telegram.org"), useTestServer);
            }

            String root = localBotApiUrl.replaceFirst("/+$", "");
            int placeholder = root.indexOf("%s");
            if (placeholder < 0) {
                return new FileEndpoint(HttpUrl.get(root), useTestServer);
            }

            String marker = "__TELEBOF_PLACEHOLDER__";
            HttpUrl parsed = HttpUrl.get(root.replace("%s", marker));
            List<String> segments = parsed.pathSegments();
            int baseSegmentCount = segments.size();
            boolean testServer = false;

            for (int i = 0; i < segments.size(); i++) {
                if (segments.get(i).contains(marker)) {
                    baseSegmentCount = i;
                    testServer = i + 1 < segments.size() && segments.get(i + 1).equals("test");
                    break;
                }
            }

            HttpUrl.Builder base = new HttpUrl.Builder()
                    .scheme(parsed.scheme())
                    .encodedUsername(parsed.encodedUsername())
                    .encodedPassword(parsed.encodedPassword())
                    .host(parsed.host())
                    .port(parsed.port());
            for (int i = 0; i < baseSegmentCount; i++) {
                base.addPathSegment(segments.get(i));
            }

            return new FileEndpoint(base.build(), testServer);
        } catch (IllegalArgumentException e) {
            throw new TelegramError("Invalid local Bot API URL: " + e.getMessage());
        }
    }

    HttpUrl buildFileUrl(String filePath) {
        if (botToken == null || botToken.isEmpty()) {
            throw new TelegramError("Undefined botToken");
        }

        if (filePath == null || filePath.isEmpty()) {
            throw new TelegramError("File path is undefined");
        }

        HttpUrl.Builder url = fileBaseUrl.newBuilder()
                .addPathSegment("file")
                .addPathSegment("bot" + botToken);
        if (fileTestServer) {
            url.addPathSegment("test");
        }

        boolean hasPath = false;
        for (String segment : filePath.split("/", -1)) {
            if (segment.isEmpty()) {
                continue;
            }

            if (segment.equals(".") || segment.equals("..")) {
                throw new TelegramError("Invalid file path");
            }

            url.addPathSegment(segment);
            hasPath = true;
        }

        if (!hasPath) {
            throw new TelegramError("Invalid file path");
        }

        return url.build();
    }

    private RequestBody prepareRequest(AbstractBaseRequest<?, ?> baseRequest) {
        if (baseRequest.hasMultipart()) {
            return buildMultipartBody(baseRequest);
        }
        return buildJsonBody(baseRequest);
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


        if (value instanceof InputMedia v) {
            if (v.hasFile()) {
                for (File file: v.getFiles())
                    builder.addFormDataPart(
                            file.getName(),
                            file.getName(),
                            RequestBody.create(file, contentType)
                    );

            }

        } else if (value instanceof InputMedia[] v) {
            for (InputMedia media : v) {
                if (media.hasFile()) {
                    for (File file : media.getFiles())
                        builder.addFormDataPart(
                                file.getName(),
                                file.getName(),
                                RequestBody.create(file, contentType)
                        );
                }
            }
        }

        if (value instanceof File file) {
            builder.addFormDataPart(
                    name,
                    file.getName(),
                    RequestBody.create(file, contentType)
            );

        } else {
            if (name.equals("parse_mode"))
                value = ((ParseMode)value).name().toLowerCase();
            String stringValue = convertToString(value);
            builder.addFormDataPart(name, stringValue);
        }
    }

    private String convertToString(Object value) {
        if (value.getClass().isPrimitive() || value instanceof Number ||
                value instanceof Boolean || value instanceof Character ||
                value instanceof String) {
            return String.valueOf(value);
        }
        return gson.toJson(value);
    }

    private RequestBody buildJsonBody(AbstractBaseRequest<?, ?> request) {
        return RequestBody.create(
                gson.toJson(request.getParameters()),
                MediaType.get("application/json; charset=utf-8")
        );
    }

    private String getUrl(AbstractBaseRequest<?, ?> baseRequest) {
        return String.format(URL, botToken, baseRequest.getMethodName());
    }

    private void sleep(int ms){
        try{
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    public  <T> ApiResponse<T> postRequest(AbstractBaseRequest<?, ?> baseRequest) {
        RequestBody requestBody = prepareRequest(baseRequest);
        Request request = builder.url(getUrl(baseRequest))
                .post(requestBody).build();

        String jsonString = null;
        int retry = MAX_RETRY;

        while (retry > 0) {
            retry--;
            try (Response response = client.newCall(request).execute()) {
                ResponseBody responseBody = response.body();
                jsonString = responseBody.string();
                BotLog.info("Response body: {0}", jsonString);
                break;
            } catch (UnknownHostException e) {
                throw new ConnectionError(String.format("Unable to send request to %s", request.url().url().getHost()));
            } catch (SocketTimeoutException e) {
                if (retry == 0)
                    throw new TimeoutException(e.getMessage());
                sleep(1000);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        return Util.parseApiResponse(jsonString, baseRequest.getResponseType());

    }

    @SuppressWarnings("unchecked")
    public <T> void postAsyncRequest(AbstractBaseRequest<?, ?> baseRequest, AsyncCallback<T> callback) {
        RequestBody requestBody = prepareRequest(baseRequest);
        Request request = builder.url(getUrl(baseRequest)).post(requestBody).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NotNull Call call, @NotNull IOException e) {
                BotLog.error("Error: {0}", e.getMessage());
                callback.onFailure(e);
            }

            @Override
            public void onResponse(@NotNull Call call, @NotNull Response response) throws IOException {
                ResponseBody responseBody = response.body();
                String jsonString = responseBody.string();
                var result = Util.parseApiResponse(jsonString, baseRequest.getResponseType());
                if (!result.isOk()) {
                    callback.onFailure(TelegramApiException.throwIt(result));
                    return;
                }
                callback.onSuccess((T) result.getResult());
                BotLog.debug("The server returned: {0}", result.getResult());
            }
        });
    }

    public <T, R> R makeRequest(AbstractBaseRequest<T, R> abstractBase) {
        if (botToken == null || botToken.isEmpty()) throw new TelegramError("Undefined botToken");
        BotLog.debug("Request: method={0}, url={1}", abstractBase.methodName, getUrl(abstractBase));
        ApiResponse<R> response = postRequest(abstractBase);
        BotLog.debug("The server returned: {0}", response.getResult());
        if (!response.isOk()) {
            throw TelegramApiException.throwIt(response);
        }
        else return response.getResult();
    }

    public <T, R> void  makeAsyncRequest(AbstractBaseRequest<T, R> abstractBase, AsyncCallback<R> callback){
        if (botToken == null || botToken.isEmpty()) {
            System.err.println("Undefined botToken");
            System.exit(1);
        }
        BotLog.debug("AsyncRequest: method={0}, url={1}", abstractBase.methodName, getUrl(abstractBase));
        postAsyncRequest(abstractBase, callback);
    }

    public byte[] downloadFile(String filePath) {
        HttpUrl url = buildFileUrl(filePath);
        Request request = new Request.Builder().url(url).build();
        BotLog.debug("Request: file={0}", filePath);
        try (Response response = client.newCall(request).execute()){
            if (response.code() != 200)
                throw new IOException(String.format("Error %d! Unable to download file. %s", response.code(), response.body().string()));
            BotLog.debug("The server returned status code: {0}", response.code());
            return response.body().bytes();
        } catch (AssertionError e){
            throw new RuntimeException("Server send back empty response");
        } catch (UnknownHostException e){
            throw new ConnectionError(String.format("Unable to send request to %s", url.host()));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
