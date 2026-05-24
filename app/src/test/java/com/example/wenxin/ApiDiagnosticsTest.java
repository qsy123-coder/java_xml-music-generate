package com.example.wenxin;

import org.junit.Test;

import java.io.IOException;
import java.io.IOException;
import java.net.SocketTimeoutException;

import javax.net.ssl.SSLHandshakeException;

import okhttp3.MediaType;
import okhttp3.ResponseBody;
import retrofit2.Response;

import static org.junit.Assert.assertTrue;

public class ApiDiagnosticsTest {

    @Test
    public void responseFailure_identifiesInsufficientCredits() {
        ResponseBody body = ResponseBody.create("{\"error\":\"insufficient credits\"}", MediaType.get("application/json"));
        Response<Object> response = Response.error(402, body);

        String message = ApiDiagnostics.responseFailure("音乐生成任务创建", response);

        assertTrue(message.contains("余额不足"));
        assertTrue(message.contains("HTTP 402"));
        assertTrue(message.contains("insufficient credits"));
    }

    @Test
    public void networkFailure_identifiesConnectionClosed() {
        String message = ApiDiagnostics.networkFailure("音乐生成任务创建", new IOException("unexpected end of stream: connection closed"));

        assertTrue(message.contains("连接被服务端关闭"));
        assertTrue(message.contains("HTTP/2"));
    }

    @Test
    public void networkFailure_identifiesTlsHandshakeClosed() {
        String message = ApiDiagnostics.networkFailure("音乐生成任务创建", new SSLHandshakeException("connection closed"));

        assertTrue(message.contains("TLS/SSL"));
        assertTrue(message.contains("不是余额问题"));
    }

    @Test
    public void isTlsHandshakeClosed_detectsNestedSslHandshakeException() {
        IOException exception = new IOException("音乐生成任务创建失败", new SSLHandshakeException("connection closed"));

        assertTrue(ApiDiagnostics.isTlsHandshakeClosed(exception));
    }

    @Test
    public void networkFailure_identifiesTimeout() {
        String message = ApiDiagnostics.networkFailure("任务轮询", new SocketTimeoutException("timeout"));

        assertTrue(message.contains("请求超时"));
    }
}
