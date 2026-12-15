package com.devconnect.DevConnect;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class DevConnectApiIntegrationTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    private Long createDeveloper(String name, String email, String phone, String skillsJson) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "Backend engineer building APIs",
                  "city": "Bengaluru",
                  "yearsOfExperience": 3.5,
                  "githubUrl": "https://github.com/%s",
                  "linkedinUrl": "https://linkedin.com/in/%s",
                  "skills": %s
                }
                """.formatted(name, email, phone, name.toLowerCase().replace(" ", ""),
                name.toLowerCase().replace(" ", ""), skillsJson);

        MvcResult result = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn();

        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    @Test
    void developerCrudSearchAndConflictFlow() throws Exception {
        Long devId = createDeveloper("Alice Dev", "alice@devconnect.io", "9876543210", "[\"Java\", \"Spring Boot\"]");

        // Retrieve by ID
        mockMvc.perform(get("/api/v1/developers/{id}", devId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Dev"))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "Spring Boot")));

        // List all
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        // Full update (PUT)
        String putBody = """
                {
                  "name": "Alice Updated",
                  "email": "alice@devconnect.io",
                  "phoneNumber": "9876543210",
                  "bio": "Senior Java Architect",
                  "city": "Pune",
                  "yearsOfExperience": 5.0,
                  "githubUrl": "https://github.com/alicedev",
                  "linkedinUrl": "https://linkedin.com/in/alicedev",
                  "skills": ["Java", "PostgreSQL"]
                }
                """;
        mockMvc.perform(put("/api/v1/developers/{id}", devId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Updated"))
                .andExpect(jsonPath("$.city").value("Pune"))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "PostgreSQL")));

        // Partial update (PATCH) — untouched fields must remain unchanged
        String patchBody = """
                {
                  "city": "Hyderabad"
                }
                """;
        mockMvc.perform(patch("/api/v1/developers/{id}", devId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Hyderabad"))
                .andExpect(jsonPath("$.name").value("Alice Updated"))
                .andExpect(jsonPath("$.bio").value("Senior Java Architect"));

        // Skill search (matching & nonmatching)
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "postgresql"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(devId));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Unknown ID -> 404
        mockMvc.perform(get("/api/v1/developers/{id}", 999999L))
                .andExpect(status().isNotFound());

        // Duplicate email -> 409 Conflict
        String duplicateBody = """
                {
                  "name": "Duplicate Alice",
                  "email": "alice@devconnect.io",
                  "phoneNumber": "9999999999",
                  "bio": "Duplicate email test",
                  "yearsOfExperience": 1.0
                }
                """;
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateBody))
                .andExpect(status().isConflict());
    }

    @Test
    void projectCrudSearchAndByDeveloperFlow() throws Exception {
        Long ownerId = createDeveloper("Bob Owner", "bob@devconnect.io", "9111111111", "[\"Java\"]");
        Long memberId = createDeveloper("Carol Member", "carol@devconnect.io", "9222222222", "[\"React\"]");

        // Create project
        String createProjectBody = """
                {
                  "title": "DevConnect Platform",
                  "description": "Developer collaboration backend",
                  "status": "OPEN",
                  "ownerId": %d,
                  "requiredSkills": ["Java", "Spring Boot"],
                  "memberIds": [%d, %d]
                }
                """.formatted(ownerId, ownerId, memberId);

        MvcResult createResult = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.ownerId").value(ownerId))
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andReturn();

        Number projectIdNum = JsonPath.read(createResult.getResponse().getContentAsString(), "$.id");
        Long projectId = projectIdNum.longValue();

        // Retrieve by ID
        mockMvc.perform(get("/api/v1/projects/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("DevConnect Platform"))
                .andExpect(jsonPath("$.requiredSkills", containsInAnyOrder("Java", "Spring Boot")));

        // List all
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        // Full update (PUT)
        String putBody = """
                {
                  "title": "DevConnect v2",
                  "description": "Updated description",
                  "status": "IN_PROGRESS",
                  "ownerId": %d,
                  "requiredSkills": ["Java", "PostgreSQL"],
                  "memberIds": [%d]
                }
                """.formatted(ownerId, memberId);
        mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("DevConnect v2"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.members", hasSize(1)));

        // Partial update (PATCH) — untouched fields remain unchanged
        String patchBody = """
                {
                  "status": "COMPLETED"
                }
                """;
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.title").value("DevConnect v2"));

        // Skill search (matching & nonmatching)
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "postgresql"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Go"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Projects by developer ID (both owner and member)
        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(projectId));

        // Unknown project ID -> 404
        mockMvc.perform(get("/api/v1/projects/{id}", 999999L))
                .andExpect(status().isNotFound());

        // Unknown developer ID for projects-by-developer -> 404
        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", 999999L))
                .andExpect(status().isNotFound());

        // Duplicate member IDs -> 409 Conflict
        String duplicateMemberBody = """
                {
                  "title": "Conflict Project",
                  "description": "Duplicate member test",
                  "ownerId": %d,
                  "memberIds": [%d, %d]
                }
                """.formatted(ownerId, memberId, memberId);
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateMemberBody))
                .andExpect(status().isConflict());
    }
}
