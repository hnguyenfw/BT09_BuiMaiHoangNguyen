package com.restful.api.dto;

/**
 * Lớp Custom Response chuẩn hóa phản hồi JSON cho các RESTful API endpoint.
 */
public class ApiResponse<T> {

    private boolean status;
    private String message;
    private T body;

    public ApiResponse() {
    }

    public ApiResponse(boolean status, String message, T body) {
        this.status = status;
        this.message = message;
        this.body = body;
    }

    public static <T> ApiResponse<T> success(String message, T body) {
        return new ApiResponse<>(true, message, body);
    }

    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(false, message, null);
    }

    public boolean isStatus() {
        return status;
    }

    public void setStatus(boolean status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getBody() {
        return body;
    }

    public void setBody(T body) {
        this.body = body;
    }
}
