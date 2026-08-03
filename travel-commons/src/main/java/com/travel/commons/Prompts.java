package com.travel.commons;

public final class Prompts {

    private static final String PROMPT_ROOT = "META-INF/travel/prompts/";
    private static final String SKILL_ROOT = "META-INF/travel/skills/";

    private Prompts() {}

    public static String agent(String agentName) {
        return ClasspathMarkdownLoader.load(PROMPT_ROOT + agentName + "/PROMPT.md");
    }

    public static SkillMarkdown skill(String skillId) {
        return SkillMarkdown.load(skillId, skillResourcePath(skillId));
    }

    public static String skillResourcePath(String skillId) {
        if (skillId == null || skillId.isBlank()) {
            throw new IllegalArgumentException("skillId 不能为空");
        }
        return SKILL_ROOT + skillId.trim() + "/SKILL.md";
    }
}
