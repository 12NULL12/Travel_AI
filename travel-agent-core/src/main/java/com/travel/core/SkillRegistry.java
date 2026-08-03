package com.travel.core;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class SkillRegistry {

    private final Map<String, SkillDescriptor> skills;

    public SkillRegistry(Collection<SkillDescriptor> skills) {
        this.skills = skills.stream().collect(Collectors.toUnmodifiableMap(
                SkillDescriptor::id, Function.identity()));
    }

    public SkillDescriptor get(String id) {
        SkillDescriptor skill = skills.get(id);
        if (skill == null) {
            throw new IllegalArgumentException("未注册 Skill: " + id);
        }
        return skill;
    }

    public List<SkillDescriptor> descriptors() {
        return skills.values().stream()
                .sorted(java.util.Comparator.comparing(SkillDescriptor::id))
                .toList();
    }

    public List<SkillDescriptor> availableDescriptors() {
        return descriptors().stream()
                .filter(skill -> skill.availability() == SkillDescriptor.Availability.AVAILABLE)
                .toList();
    }

    public void validateToolNames(Collection<String> actualToolNames) {
        validateToolNames(skills.keySet(), actualToolNames);
    }

    public void validateToolNames(Collection<String> selectedSkillIds, Collection<String> actualToolNames) {
        Set<String> expected = selectedSkillIds.stream()
                .map(this::get)
                .map(SkillDescriptor::toolName)
                .collect(Collectors.toUnmodifiableSet());
        Set<String> actual = Set.copyOf(actualToolNames);
        if (!expected.equals(actual)) {
            throw new IllegalStateException(
                    "Skill 注册与 Manager 工具不一致，skills=" + expected + ", tools=" + actual);
        }
    }
}
