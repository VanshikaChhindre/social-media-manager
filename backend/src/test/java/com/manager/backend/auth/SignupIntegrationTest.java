package com.manager.backend.auth;

import com.manager.backend.auth.entity.User;
import com.manager.backend.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@Testcontainers
@AutoConfigureMockMvc
public class SignupIntegrationTest {
    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:17")
                    .withDatabaseName("testdb")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void clean() {
        userRepository.deleteAll();
    }

    @Test
    void signup_shouldCreateUser() throws Exception {

        String request = """
                {
                    "name": "test",
                    "email": "test@gmail.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/auth/signup")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(request)
                )
                .andExpect(status().isCreated());

        assertThat(userRepository.findByEmail("test@gmail.com")).isPresent();

    }

    @Test
    void signup_duplicateEmail_returns409() throws Exception {

        String request = """
                {
                    "name": "test",
                    "email": "test@gmail.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(
                post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request)
        ).andExpect(status().isCreated());

        mockMvc.perform(
                post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request)
        ).andExpect(status().isConflict());
    }

    @Test
    void signup_duplicateEmailDifferentCase_returns409() throws Exception {

        String firstRequest = """
                {
                    "name": "test",
                    "email": "test@gmail.com",
                    "password": "password123"
                }
                """;

        String secondRequest = """
                {
                    "name": "test2",
                    "email": "Test@Gmail.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(
                post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstRequest)
        ).andExpect(status().isCreated());

        mockMvc.perform(
                post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondRequest)
        ).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @MethodSource("invalidSignupRequests")
    void signup_invalidInput_returns400(
            String name,
            String email,
            String password
    ) throws Exception {

        String request = """
                {
                    "name": "%s",
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(name, email, password);

        mockMvc.perform(
                post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request)
        ).andExpect(status().isBadRequest());
    }

    static Stream<Arguments> invalidSignupRequests() {
        return Stream.of(
                Arguments.of("", "test@gmail.com", "password123"),
                Arguments.of("test", "not-an-email", "password123"),
                Arguments.of("test", "test@gmail.com", "123")
        );
    }

    @Test
    void signup_passwordIsHashedAndNotReturned() throws Exception {

        String request = """
                {
                    "name": "test",
                    "email": "test@gmail.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/auth/signup")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(request)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist());

        User user = userRepository.findByEmail("test@gmail.com")
                .orElseThrow();

        assertThat(user.getPassword())
                .startsWith("$2")
                .isNotEqualTo("password123");
    }

}
