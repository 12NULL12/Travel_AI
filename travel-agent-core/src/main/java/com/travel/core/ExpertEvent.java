package com.travel.core;

public record ExpertEvent(Type type, String text) {

    public enum Type {
        STATUS,
        CONTENT
    }

    public static ExpertEvent status(String text) {
        return new ExpertEvent(Type.STATUS, text);
    }

    public static ExpertEvent content(String text) {
        return new ExpertEvent(Type.CONTENT, text);
    }
}
