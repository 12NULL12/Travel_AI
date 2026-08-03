package com.travel.commons;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ClasspathMarkdownLoader {

    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();

    private ClasspathMarkdownLoader() {}

    public static String load(String resourcePath) {
        String path = normalize(resourcePath);
        return CACHE.computeIfAbsent(path, ClasspathMarkdownLoader::read);
    }

    private static String read(String path) {
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        if (classLoader == null) {
            classLoader = ClasspathMarkdownLoader.class.getClassLoader();
        }
        try (InputStream stream = classLoader.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Classpath Markdown 资源不存在: " + path);
            }
            String content = new String(stream.readAllBytes(), StandardCharsets.UTF_8).strip();
            if (content.isEmpty()) {
                throw new IllegalStateException("Classpath Markdown 资源为空: " + path);
            }
            return content;
        } catch (IOException e) {
            throw new IllegalStateException("读取 Classpath Markdown 资源失败: " + path, e);
        }
    }

    private static String normalize(String resourcePath) {
        if (resourcePath == null || resourcePath.isBlank()) {
            throw new IllegalArgumentException("resourcePath 不能为空");
        }
        String path = resourcePath.trim();
        return path.startsWith("/") ? path.substring(1) : path;
    }
}
