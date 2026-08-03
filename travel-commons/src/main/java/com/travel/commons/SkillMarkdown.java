package com.travel.commons;

import java.util.LinkedHashMap;
import java.util.Map;

public record SkillMarkdown(String name, String description, String body) {

    public static SkillMarkdown load(String expectedId, String resourcePath) {
        String markdown = ClasspathMarkdownLoader.load(resourcePath);
        if (!markdown.startsWith("---\n") && !markdown.startsWith("---\r\n")) {
            throw new IllegalStateException("SKILL.md 缺少 YAML frontmatter: " + resourcePath);
        }
        String normalized = markdown.replace("\r\n", "\n");
        int end = normalized.indexOf("\n---\n", 4);
        if (end < 0) {
            throw new IllegalStateException("SKILL.md frontmatter 未闭合: " + resourcePath);
        }
        Map<String, String> metadata = parseMetadata(normalized.substring(4, end), resourcePath);
        String name = require(metadata.get("name"), "name", resourcePath);
        String description = require(metadata.get("description"), "description", resourcePath);
        if (!name.equals(expectedId)) {
            throw new IllegalStateException(
                    "SKILL.md name 与注册 id 不一致: expected=" + expectedId + ", actual=" + name
                            + ", resource=" + resourcePath);
        }
        String body = normalized.substring(end + 5).strip();
        if (body.isEmpty()) {
            throw new IllegalStateException("SKILL.md 正文为空: " + resourcePath);
        }
        return new SkillMarkdown(name, description, body);
    }

    private static Map<String, String> parseMetadata(String frontmatter, String resourcePath) {
        Map<String, String> metadata = new LinkedHashMap<>();
        for (String line : frontmatter.split("\n")) {
            if (line.isBlank() || line.stripLeading().startsWith("#")) {
                continue;
            }
            int separator = line.indexOf(':');
            if (separator <= 0) {
                throw new IllegalStateException("SKILL.md frontmatter 格式无效: " + resourcePath);
            }
            String key = line.substring(0, separator).trim();
            String value = unquote(line.substring(separator + 1).trim());
            if (metadata.putIfAbsent(key, value) != null) {
                throw new IllegalStateException("SKILL.md frontmatter 字段重复: " + key + ", resource=" + resourcePath);
            }
        }
        return metadata;
    }

    private static String unquote(String value) {
        if (value.length() >= 2
                && ((value.startsWith("\"") && value.endsWith("\""))
                || (value.startsWith("'") && value.endsWith("'")))) {
            return value.substring(1, value.length() - 1).trim();
        }
        return value;
    }

    private static String require(String value, String field, String resourcePath) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("SKILL.md " + field + " 不能为空: " + resourcePath);
        }
        return value.trim();
    }
}
