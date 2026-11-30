package io.github.natanimn.telebof.requests;

import io.github.natanimn.telebof.async.AsyncCallback;
import io.github.natanimn.telebof.requests.service.MediaContentType;

import java.io.File;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

/**
 * Request builder class for Telegram methods
 * @author Natanim
 * @since 3 March 2025
 * @version 2.0.0
 */
@SuppressWarnings("unchecked")
abstract public class AbstractBaseRequest<T, R>{
    protected Map<String, Object> parameters = new TreeMap<>();
    private boolean hasMultipart;
    T type = (T) this;
    protected String methodName ;
    protected Api api;
    private final Type responseType;

    public AbstractBaseRequest(Object chatId, Api api, String methodName, Type responseType) {
        add("chat_id", chatId);
        this.api = api;
        this.methodName = methodName;
        this.responseType = responseType;
    }

    public AbstractBaseRequest(Object chatId, Api api, String methodName) {
        add("chat_id", chatId);
        this.api = api;
        this.methodName = methodName;
        this.responseType = Boolean.class;
    }

    public AbstractBaseRequest(Api api, String methodName, Type responseType) {
        this.methodName = methodName;
        this.api = api;
        this.responseType = responseType;
    }

    public AbstractBaseRequest(Api api, String methodName) {
        this.methodName = methodName;
        this.api = api;
        this.responseType = Boolean.class;
    }

    protected Type getResponseType(){
        return responseType;
    }

    final protected synchronized T add(String key, Object values) {
        parameters.put(key, values);
        if (!hasMultipart)
            this.setHasMultipart(values instanceof File);
        return type;
    }

    protected synchronized void setHasMultipart(boolean hasMultipart) {
        this.hasMultipart = hasMultipart;
    }

    protected Map<String, Object> getParameters() {
        return parameters;
    }

    protected String getMethodName() {
        return methodName;
    }

    protected boolean hasMultipart() {
        return hasMultipart;
    }

    protected String getContentType() {
        return MediaContentType.DEFAULT;
    }

    /**
     * Executes the request to Telegram synchronously.
     * @return {@link R}
     */
    public final R exec(){
        return api.makeRequest(this);
    }

    /**
     * Executes the request to Telegram asynchronously.
     */
    public final void await(){
        api.makeAsyncRequest(this, r -> {});
    }

    /**
     * Executes the request to Telegram asynchronously.
     */
    public void await(AsyncCallback<R> callback){
        api.makeAsyncRequest(this, callback);
    }

    /**
     * Executes asynchronously. Cancelling the future cancels the HTTP call.
     * The server may already have received the request when cancellation occurs.
     */
    public final CompletableFuture<R> submit() {
        return api.submit(this);
    }
}
