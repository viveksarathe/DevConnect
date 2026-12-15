package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import com.devconnect.DevConnect.service.SkillResolver;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillResolver skillResolver) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ProjectResponseDTO getProjectById(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));
        return ProjectResponseDTO.from(project);
    }

    @Override
    @Transactional
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return projectRepository.findProjectsBySkill(skill.trim())
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId);
        }
        return projectRepository.findProjectsByDeveloperId(developerId)
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO requestDTO) {
        Developer owner = resolveDeveloper(requestDTO.getOwnerId());

        Project project = new Project();
        project.setTitle(requestDTO.getTitle());
        project.setDescription(requestDTO.getDescription());
        project.setStatus(requestDTO.getStatus() != null ? requestDTO.getStatus() : ProjectStatus.OPEN);
        project.setOwner(owner);
        project.setRequiredSkills(skillResolver.resolveSkills(requestDTO.getRequiredSkills()));

        if (requestDTO.getMemberIds() != null) {
            syncMembers(project, owner, requestDTO.getMemberIds());
        }

        Project saved = projectRepository.save(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO requestDTO) {
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));

        Developer owner = resolveDeveloper(requestDTO.getOwnerId());

        existing.setTitle(requestDTO.getTitle());
        existing.setDescription(requestDTO.getDescription());
        existing.setStatus(requestDTO.getStatus());
        existing.setOwner(owner);
        existing.setRequiredSkills(skillResolver.resolveSkills(requestDTO.getRequiredSkills()));
        syncMembers(existing, owner, requestDTO.getMemberIds() != null ? requestDTO.getMemberIds() : List.of());

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO requestDTO) {
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));

        if (requestDTO.getTitle() != null) {
            existing.setTitle(requestDTO.getTitle());
        }
        if (requestDTO.getDescription() != null) {
            existing.setDescription(requestDTO.getDescription());
        }
        if (requestDTO.getStatus() != null) {
            existing.setStatus(requestDTO.getStatus());
        }
        if (requestDTO.getOwnerId() != null) {
            existing.setOwner(resolveDeveloper(requestDTO.getOwnerId()));
        }
        if (requestDTO.getRequiredSkills() != null) {
            existing.setRequiredSkills(skillResolver.resolveSkills(requestDTO.getRequiredSkills()));
        }
        if (requestDTO.getMemberIds() != null) {
            syncMembers(existing, existing.getOwner(), requestDTO.getMemberIds());
        }

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    private Developer resolveDeveloper(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId));
    }

    private void syncMembers(Project project, Developer owner, List<Long> requestedMemberIds) {
        Set<Long> seen = new HashSet<>();
        for (Long memberId : requestedMemberIds) {
            if (memberId == null) {
                continue;
            }
            if (!seen.add(memberId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Duplicate member developer ID: " + memberId);
            }
        }

        Map<Long, ProjectMember> existingByDevId = new HashMap<>();
        for (ProjectMember member : project.getMembers()) {
            existingByDevId.put(member.getDeveloper().getDeveloperId(), member);
        }

        // Remove members no longer in the target set
        project.getMembers().removeIf(pm -> !seen.contains(pm.getDeveloper().getDeveloperId()));

        // Update existing or add new members
        for (Long memberId : seen) {
            MemberRole role = memberId.equals(owner.getDeveloperId())
                    ? MemberRole.OWNER
                    : MemberRole.CONTRIBUTOR;

            ProjectMember existingMember = existingByDevId.get(memberId);
            if (existingMember != null) {
                existingMember.setMemberRole(role);
            } else {
                Developer dev = resolveDeveloper(memberId);
                ProjectMember newMember = new ProjectMember();
                newMember.setProject(project);
                newMember.setDeveloper(dev);
                newMember.setMemberRole(role);
                project.getMembers().add(newMember);
            }
        }
    }
}
