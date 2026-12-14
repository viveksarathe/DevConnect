package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import com.devconnect.DevConnect.service.SkillResolver;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillResolver skillResolver) {
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DeveloperResponseDTO getDeveloperByID(Long developerId) {
        Developer developer = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId));
        return DeveloperResponseDTO.from(developer);
    }

    @Override
    @Transactional
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return developerRepository.findDevelopersBySkill(skill.trim())
                .stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO requestDTO) {
        validateUniqueForCreate(requestDTO);

        Developer newDeveloper = new Developer();
        newDeveloper.setName(requestDTO.getName());
        newDeveloper.setEmail(requestDTO.getEmail());
        newDeveloper.setPhoneNumber(requestDTO.getPhoneNumber());
        newDeveloper.setBio(requestDTO.getBio());
        newDeveloper.setCity(requestDTO.getCity());
        newDeveloper.setYearsOfExperience(requestDTO.getYearsOfExperience());
        newDeveloper.setGithubInURL(normalizeOptional(requestDTO.getGithubUrl()));
        newDeveloper.setLinkedInURL(normalizeOptional(requestDTO.getLinkedinUrl()));
        newDeveloper.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));

        Developer savedDeveloper = developerRepository.save(newDeveloper);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO requestDTO) {
        Developer existing = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId));

        String githubUrl = normalizeOptional(requestDTO.getGithubUrl());
        String linkedinUrl = normalizeOptional(requestDTO.getLinkedinUrl());
        validateUniqueForUpdate(developerId, requestDTO.getEmail(), requestDTO.getPhoneNumber(), githubUrl, linkedinUrl);

        existing.setName(requestDTO.getName());
        existing.setEmail(requestDTO.getEmail());
        existing.setPhoneNumber(requestDTO.getPhoneNumber());
        existing.setBio(requestDTO.getBio());
        existing.setCity(requestDTO.getCity());
        existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        existing.setGithubInURL(githubUrl);
        existing.setLinkedInURL(linkedinUrl);
        existing.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));

        Developer saved = developerRepository.save(existing);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO requestDTO) {
        Developer existing = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId));

        String candidateEmail = requestDTO.getEmail() != null ? requestDTO.getEmail() : existing.getEmail();
        String candidatePhone = requestDTO.getPhoneNumber() != null ? requestDTO.getPhoneNumber() : existing.getPhoneNumber();
        String candidateGithub = requestDTO.getGithubUrl() != null
                ? normalizeOptional(requestDTO.getGithubUrl())
                : existing.getGithubInURL();
        String candidateLinkedin = requestDTO.getLinkedinUrl() != null
                ? normalizeOptional(requestDTO.getLinkedinUrl())
                : existing.getLinkedInURL();

        validateUniqueForUpdate(developerId, candidateEmail, candidatePhone, candidateGithub, candidateLinkedin);

        if (requestDTO.getName() != null) {
            existing.setName(requestDTO.getName());
        }
        if (requestDTO.getEmail() != null) {
            existing.setEmail(requestDTO.getEmail());
        }
        if (requestDTO.getPhoneNumber() != null) {
            existing.setPhoneNumber(requestDTO.getPhoneNumber());
        }
        if (requestDTO.getBio() != null) {
            existing.setBio(requestDTO.getBio());
        }
        if (requestDTO.getCity() != null) {
            existing.setCity(requestDTO.getCity());
        }
        if (requestDTO.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        }
        if (requestDTO.getGithubUrl() != null) {
            existing.setGithubInURL(candidateGithub);
        }
        if (requestDTO.getLinkedinUrl() != null) {
            existing.setLinkedInURL(candidateLinkedin);
        }
        if (requestDTO.getSkills() != null) {
            existing.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));
        }

        Developer saved = developerRepository.save(existing);
        return DeveloperResponseDTO.from(saved);
    }

    private void validateUniqueForCreate(CreateDeveloperRequestDTO dto) {
        if (developerRepository.existsByEmail(dto.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered: " + dto.getEmail());
        }
        if (developerRepository.existsByPhoneNumber(dto.getPhoneNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone number already registered: " + dto.getPhoneNumber());
        }
        String github = normalizeOptional(dto.getGithubUrl());
        if (github != null && developerRepository.existsByGithubInURL(github)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "GitHub URL already registered: " + github);
        }
        String linkedin = normalizeOptional(dto.getLinkedinUrl());
        if (linkedin != null && developerRepository.existsByLinkedInURL(linkedin)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "LinkedIn URL already registered: " + linkedin);
        }
    }

    private void validateUniqueForUpdate(Long developerId, String email, String phone, String github, String linkedin) {
        if (email != null && developerRepository.existsByEmailAndDeveloperIdNot(email, developerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered: " + email);
        }
        if (phone != null && developerRepository.existsByPhoneNumberAndDeveloperIdNot(phone, developerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone number already registered: " + phone);
        }
        if (github != null && developerRepository.existsByGithubInURLAndDeveloperIdNot(github, developerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "GitHub URL already registered: " + github);
        }
        if (linkedin != null && developerRepository.existsByLinkedInURLAndDeveloperIdNot(linkedin, developerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "LinkedIn URL already registered: " + linkedin);
        }
    }

    private String normalizeOptional(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
