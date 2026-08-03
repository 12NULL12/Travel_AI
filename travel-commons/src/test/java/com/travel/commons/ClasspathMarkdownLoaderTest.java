package com.travel.commons;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClasspathMarkdownLoaderTest {

    @Test
    void loadsUtf8MarkdownAndStripsSkillFrontmatter() {
        SkillMarkdown skill = SkillMarkdown.load("test", "markdown/valid-skill.md");

        assertThat(skill.name()).isEqualTo("test");
        assertThat(skill.description()).contains("用于测试加载", "调用");
        assertThat(skill.body()).isEqualTo("# 测试能力\n\n这是正文。");
        assertThat(skill.body()).doesNotContain("---", "description:");
    }

    @Test
    void failsFastForMissingAndEmptyResources() {
        assertThatThrownBy(() -> ClasspathMarkdownLoader.load("markdown/missing.md"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("资源不存在");
        assertThatThrownBy(() -> ClasspathMarkdownLoader.load("markdown/empty.md"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("资源为空");
    }

    @Test
    void validatesRegisteredSkillName() {
        assertThatThrownBy(() -> SkillMarkdown.load("other", "markdown/valid-skill.md"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("name 与注册 id 不一致");
    }
}
