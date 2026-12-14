package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Resolves skill names to persisted Skill entities, creating missing skills on demand.
 */
@Component
public class SkillResolver {

    private final SkillRepository skillRepository;

    public SkillResolver(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    public List<Skill> resolveSkills(List<String> skillNames) {
        if (skillNames == null || skillNames.isEmpty()) {
            return new ArrayList<>();
        }

        Set<String> normalizedNames = new LinkedHashSet<>();
        for (String rawName : skillNames) {
            if (rawName != null && !rawName.isBlank()) {
                normalizedNames.add(rawName.trim());
            }
        }

        List<Skill> resolved = new ArrayList<>();
        for (String name : normalizedNames) {
            Skill skill = skillRepository.findByNameIgnoreCase(name)
                    .orElseGet(() -> skillRepository.save(new Skill(name, "GENERAL")));
            resolved.add(skill);
        }
        return resolved;
    }
}
