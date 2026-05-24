package com.example.wenxin;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import javax.net.ssl.SSLHandshakeException;

import okhttp3.ResponseBody;
import retrofit2.Response;

public final class ApiDiagnostics {

    private ApiDiagnostics() {
    }

    static String responseFailure(String step, Response<?> response) {
        String body = readErrorBody(response == null ? null : response.errorBody());
        int code = response == null ? -1 : response.code();
        String reason = classifyHttpCode(code, body);
        return step + "失败，HTTP " + code + "，" + reason + (body.isEmpty() ? "" : "，响应：" + body);
    }

    static String networkFailure(String step, Throwable throwable) {
        String message = throwable == null || throwable.getMessage() == null ? "未知网络错误" : throwable.getMessage();
        String lowerMessage = message.toLowerCase(java.util.Locale.ROOT);
        String reason;
        if (throwable instanceof SSLHandshakeException) {
            reason = "TLS/SSL 握手被服务端关闭，通常不是余额问题，可能是服务端网关、证书链、TLS 协议协商或当前网络环境不兼容";
        } else if (throwable instanceof SocketTimeoutException || lowerMessage.contains("timeout")) {
            reason = "请求超时，可能是生成服务处理过慢或网络不稳定";
        } else if (throwable instanceof UnknownHostException) {
            reason = "无法解析服务域名，请检查网络或 DNS";
        } else if (lowerMessage.contains("connection") && lowerMessage.contains("closed")) {
            reason = "连接被服务端关闭，可能是网关断连、HTTP/2 兼容问题、接口路径或请求字段不匹配";
        } else if (lowerMessage.contains("failed to connect")) {
            reason = "无法连接服务，请检查网络和 Base URL";
        } else {
            reason = "网络请求异常";
        }
        return step + "失败：" + reason + "（" + message + "）";
    }

    static boolean isTlsHandshakeClosed(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            String message = current.getMessage() == null ? "" : current.getMessage().toLowerCase(java.util.Locale.ROOT);
            if (current instanceof SSLHandshakeException && message.contains("connection") && message.contains("closed")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private static String classifyHttpCode(int code, String body) {
        String lowerBody = body == null ? "" : body.toLowerCase(java.util.Locale.ROOT);
        if (code == 401 || code == 403) {
            return "鉴权失败或 API Key 无权限";
        }
        if (code == 402 || lowerBody.contains("credit") || lowerBody.contains("balance") || lowerBody.contains("quota")) {
            return "可能是余额不足、额度不足或套餐限制";
        }
        if (code == 404) {
            return "接口路径可能不正确";
        }
        if (code == 429) {
            return "请求过于频繁或触发限流";
        }
        if (code >= 500) {
            return "服务端异常或上游生成服务不可用";
        }
        return "请检查请求字段和服务端返回";
    }

    private static String readErrorBody(ResponseBody errorBody) {
        if (errorBody == null) {
            return "";
        }
        try {
            return errorBody.string();
        } catch (IOException exception) {
            return "errorBody 读取失败：" + exception.getMessage();
        }
    }
}
