package io.github.natanimn.telebof.exceptions;

import io.github.natanimn.telebof.ApiResponse;
import io.github.natanimn.telebof.types.media_and_service.ResponseParameters;

/**
 * Describes Telegram error
 * @author Natanim
 * @since 3 March 2025
 * @version 1.3.0
 */
public class TelegramApiException extends RuntimeException {
    private boolean ok;
    private final String description;
    private final Integer errorCode;
    private ResponseParameters parameters;
    private String name;

    public TelegramApiException(ApiResponse<?> response) {
        super(String.format("Error code: %d. %s", response.getErrorCode(), response.getDescription()));
        this.ok = response.isOk();
        this.description = response.getDescription();
        this.errorCode = response.getErrorCode();
        this.parameters = response.getParameters();
    }

    public TelegramApiException(int errorCode, String description, String name){
        super(String.format("[%s] - %s", name, description));
        this.errorCode  = errorCode;
        this.description = description;
        this.name = name;
    }

    public TelegramApiException(int errorCode, String description, ResponseParameters parameters, String name){
        super(String.format("[%s] - %s", name, description));
        this.errorCode  = errorCode;
        this.description = description;
        this.parameters  = parameters;
        this.name        = name;
    }

    protected String getName(){
        return name;
    }

    public static <T> TelegramApiException throwIt(ApiResponse<T> response){

        String description = response.getDescription();
        return switch (response.getErrorCode()) {
            case 400 -> new BadRequest(description);
            case 403 -> new Forbidden(description);
            case 429 -> new FloodError(description, response.getParameters());
            default -> new TelegramApiException(response);
        };
    }
    public boolean isOk() {
        return ok;
    }

    public String getDescription() {
        return description;
    }

    public Integer getErrorCode() {
        return errorCode;
    }

    public ResponseParameters getParameters() {
        return parameters;
    }
}