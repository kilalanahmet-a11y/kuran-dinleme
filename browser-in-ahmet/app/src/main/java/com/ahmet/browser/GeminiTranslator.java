package com.ahmet.browser;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GeminiTranslator {

    public static final String AUTO_MODE = "auto";

    public static final String[] AUTO_MODELS = {
        "gemini-4-hydrogen",
        "gemini-3.8-flash",
        "gemini-4-neon",
        "gemini-3.6-flash",
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite",
        "gemini-4-carbon",
        "gemini-3-flash-preview"
    };

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    public interface TranslationCallback {
        void onSuccess(List<String> translatedTexts, String usedModel);
        void onError(String errorMessage);
    }

    public static class Result {
        public final List<String> translatedTexts;
        public final String usedModel;

        public Result(List<String> translatedTexts, String usedModel) {
            this.translatedTexts = translatedTexts;
            this.usedModel = usedModel;
        }
    }

    public static List<String> getAvailableOptions() {
        List<String> options = new ArrayList<>();
        options.add(AUTO_MODE);
        options.addAll(Arrays.asList(AUTO_MODELS));
        return options;
    }

    public static void translateNodesAsync(
            final String apiKey,
            final String selectedModel,
            final String pageTitle,
            final String pageUrl,
            final List<String> texts,
            final TranslationCallback callback) {

        EXECUTOR.execute(() -> {
            try {
                Result result = translateNodes(apiKey, selectedModel, pageTitle, pageUrl, texts);
                MAIN_HANDLER.post(() -> callback.onSuccess(result.translatedTexts, result.usedModel));
            } catch (Exception e) {
                final String msg = e.getMessage() != null ? e.getMessage() : "Bilinmeyen çeviri hatası";
                MAIN_HANDLER.post(() -> callback.onError(msg));
            }
        });
    }

    public static Result translateNodes(
            String apiKey,
            String selectedModel,
            String pageTitle,
            String pageUrl,
            List<String> texts) throws Exception {

        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalArgumentException("GMNI_API_KEY tanımlı değil.");
        }
        if (texts == null || texts.isEmpty()) {
            return new Result(new ArrayList<>(), selectedModel);
        }

        List<String> modelsToTry = new ArrayList<>();
        if (selectedModel == null || selectedModel.trim().isEmpty() || AUTO_MODE.equalsIgnoreCase(selectedModel.trim())) {
            modelsToTry.addAll(Arrays.asList(AUTO_MODELS));
        } else {
            modelsToTry.add(selectedModel.trim());
        }

        Exception lastError = null;
        for (String model : modelsToTry) {
            try {
                List<String> translated = callGeminiForDomNodes(apiKey.trim(), model, pageTitle, pageUrl, texts);
                return new Result(translated, model);
            } catch (Exception e) {
                lastError = e;
            }
        }

        throw lastError != null ? lastError : new RuntimeException("Çeviri başarısız oldu.");
    }

    private static List<String> callGeminiForDomNodes(
            String apiKey,
            String model,
            String pageTitle,
            String pageUrl,
            List<String> texts) throws Exception {

        String endpoint = BASE_URL
                + URLEncoder.encode(model, "UTF-8")
                + ":generateContent?key="
                + URLEncoder.encode(apiKey, "UTF-8");

        JSONArray inputArray = new JSONArray();
        for (String item : texts) {
            inputArray.put(item != null ? item : "");
        }

        String safeTitle = pageTitle != null ? pageTitle : "";
        String safeUrl = pageUrl != null ? pageUrl : "";

        String prompt = "Sen bir web sayfası DOM metin düğümü çevirmenisin. "
                + "Aşağıdaki JSON dizisindeki her bir metin düğümünü, sayfanın genel bağlamını ve komşu metin düğümlerini dikkate alarak "
                + "doğal, akıcı ve doğru Türkçeye çevir.\n"
                + "Kurallar:\n"
                + "1) Çıktı YALNIZCA geçerli bir JSON string dizisi (array) olmalıdır.\n"
                + "2) Çıktı dizisinin eleman sayısı giriş dizisiyle birebir aynı olmalıdır (" + texts.size() + " eleman).\n"
                + "3) Sayılar, URL'ler, e-posta adresleri, kod parçaları ve özel marka adları bozulmadan korunmalıdır.\n"
                + "4) Zaten Türkçe olan kısa ifadeleri veya sembolleri aynen koru.\n"
                + "5) Ekstra açıklama veya markdown kod bloğu ekleme.\n\n"
                + "Sayfa Başlığı: " + safeTitle + "\n"
                + "Sayfa URL: " + safeUrl + "\n"
                + "DOM Metin Düğümleri (JSON Array):\n"
                + inputArray.toString();

        JSONObject textPart = new JSONObject();
        textPart.put("text", prompt);

        JSONArray parts = new JSONArray();
        parts.put(textPart);

        JSONObject content = new JSONObject();
        content.put("role", "user");
        content.put("parts", parts);

        JSONArray contents = new JSONArray();
        contents.put(content);

        JSONObject generationConfig = new JSONObject();
        generationConfig.put("temperature", 0.2);
        generationConfig.put("responseMimeType", "application/json");

        JSONObject requestBody = new JSONObject();
        requestBody.put("contents", contents);
        requestBody.put("generationConfig", generationConfig);

        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(45000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

        byte[] payload = requestBody.toString().getBytes(StandardCharsets.UTF_8);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(payload);
        }

        int statusCode = conn.getResponseCode();
        InputStream stream = (statusCode >= 200 && statusCode < 300)
                ? conn.getInputStream()
                : conn.getErrorStream();

        String responseText = readStream(stream);
        conn.disconnect();

        if (statusCode < 200 || statusCode >= 300) {
            throw new RuntimeException("Model " + model + " HTTP " + statusCode + ": " + responseText);
        }

        JSONObject root = new JSONObject(responseText);
        JSONArray candidates = root.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            throw new RuntimeException("Model " + model + " boş yanıt döndürdü.");
        }

        JSONObject firstCandidate = candidates.getJSONObject(0);
        JSONObject contentObj = firstCandidate.optJSONObject("content");
        if (contentObj == null) {
            throw new RuntimeException("Model " + model + " content alanı döndürmedi.");
        }

        JSONArray respParts = contentObj.optJSONArray("parts");
        if (respParts == null || respParts.length() == 0) {
            throw new RuntimeException("Model " + model + " parts alanı döndürmedi.");
        }

        String rawModelOutput = respParts.getJSONObject(0).optString("text", "").trim();
        rawModelOutput = stripMarkdownFence(rawModelOutput);

        JSONArray translatedArray = new JSONArray(rawModelOutput);
        List<String> result = new ArrayList<>(texts.size());
        for (int i = 0; i < texts.size(); i++) {
            if (i < translatedArray.length()) {
                result.add(translatedArray.optString(i, texts.get(i)));
            } else {
                result.add(texts.get(i));
            }
        }
        return result;
    }

    private static String stripMarkdownFence(String text) {
        if (text == null) {
            return "[]";
        }
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline != -1) {
                trimmed = trimmed.substring(firstNewline + 1);
            }
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }

    private static String readStream(InputStream stream) throws Exception {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }
}
