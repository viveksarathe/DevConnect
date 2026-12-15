package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.model.Skill;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class ProjectResponseDTO {

    private Long id;
    private String title;
    private String description;
    private ProjectStatus status;
    private Long ownerId;
    private String ownerName;
    private List<String> requiredSkills;
    private List<ProjectMemberSummaryDTO> members;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ProjectResponseDTO() {
    }

    public static ProjectResponseDTO from(Project project) {
        ProjectResponseDTO dto = new ProjectResponseDTO();
        dto.id = project.getProjectId();
        dto.title = project.getTitle();
        dto.description = project.getDescription();
        dto.status = project.getStatus();
        if (project.getOwner() != null) {
            dto.ownerId = project.getOwner().getDeveloperId();
            dto.ownerName = project.getOwner().getName();
        }

        if (project.getRequiredSkills() != null) {
            dto.requiredSkills = project.getRequiredSkills()
                    .stream()
                    .map(Skill::getName)
                    .sorted()
                    .collect(Collectors.toList());
        } else {
            dto.requiredSkills = List.of();
        }

        if (project.getMembers() != null) {
            dto.members = project.getMembers()
                    .stream()
                    .map(ProjectMemberSummaryDTO::from)
                    .collect(Collectors.toList());
        } else {
            dto.members = List.of();
        }

        dto.createdAt = project.getCreatedAt();
        dto.updatedAt = project.getUpdatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public List<String> getRequiredSkills() {
        return requiredSkills;
    }

    public List<ProjectMemberSummaryDTO> getMembers() {
        return members;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
