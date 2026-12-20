package com.gather.app.sync;

/** The server answered, and the answer is "no". (No answer at all is an IOException.) */
public class ApiException extends Exception {
    public final String code;
    public final int http;

    public ApiException(String code, String message, int http) {
        super(message);
        this.code = code;
        this.http = http;
    }
}
