package com.gather.app.sync;

import android.content.Context;

import com.gather.app.data.Session;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Talks to the PHP server with HttpURLConnection and JSON, as in the course.
 * Always called from a background thread. The session token travels in a header, never in the address.
 */
public class ApiClient {
    private final String server;
    private final String token;

    public ApiClient(Context c) {
        Session s = new Session(c);
        server = s.server();
        token = s.token();
    }

    public JSONObject get(String script) throws IOException, ApiException {
        return readJson(open("GET", script));
    }

    public JSONObject post(String script, JSONObject body) throws IOException, ApiException {
        HttpURLConnection http = open("POST", script);
        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        http.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        http.setDoOutput(true);
        http.setFixedLengthStreamingMode(bytes.length);
        try (OutputStream out = http.getOutputStream()) {
            out.write(bytes);
        }
        return readJson(http);
    }

    public void upload(String script, File file) throws IOException, ApiException {
        HttpURLConnection http = open("POST", script);
        http.setRequestProperty("Content-Type", "application/octet-stream");
        http.setDoOutput(true);
        http.setFixedLengthStreamingMode(file.length());
        try (OutputStream out = http.getOutputStream(); InputStream in = new FileInputStream(file)) {
            copy(in, out);
        }
        readJson(http);
    }

    public void download(String script, File target) throws IOException, ApiException {
        HttpURLConnection http = open("GET", script);
        try {
            if (http.getResponseCode() != 200) {
                throw new ApiException("missing", "HTTP " + http.getResponseCode(), http.getResponseCode());
            }
            // Written under another name first: an interrupted download never looks complete.
            File part = new File(target.getPath() + ".part");
            try (InputStream in = http.getInputStream(); OutputStream out = new FileOutputStream(part)) {
                copy(in, out);
            }
            if (!part.renameTo(target)) {
                throw new IOException("Cannot save " + target);
            }
        } finally {
            http.disconnect();
        }
    }

    private HttpURLConnection open(String method, String script) throws IOException {
        HttpURLConnection http = (HttpURLConnection) new URL(server + script).openConnection();
        http.setRequestMethod(method);
        http.setConnectTimeout(8000);
        http.setReadTimeout(20000);
        http.setRequestProperty("Accept", "application/json");
        if (token != null) {
            http.setRequestProperty("Authorization", "Bearer " + token);
        }
        return http;
    }

    private static JSONObject readJson(HttpURLConnection http) throws IOException, ApiException {
        try {
            int status = http.getResponseCode();
            InputStream in = status < 400 ? http.getInputStream() : http.getErrorStream();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            if (in != null) {
                copy(in, bytes);
                in.close();
            }
            JSONObject json;
            try {
                json = new JSONObject(bytes.toString("UTF-8"));
            } catch (JSONException e) {
                throw new IOException("This address is not a GATHER server (HTTP " + status + ")");
            }
            if (status >= 500) {
                throw new IOException("Server error " + status); // temporary: the queue must be kept
            }
            if (json.optInt("success") != 1) {
                throw new ApiException(json.optString("code"), json.optString("message"), status);
            }
            return json;
        } finally {
            http.disconnect();
        }
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) > 0) {
            out.write(buffer, 0, n);
        }
    }
}
