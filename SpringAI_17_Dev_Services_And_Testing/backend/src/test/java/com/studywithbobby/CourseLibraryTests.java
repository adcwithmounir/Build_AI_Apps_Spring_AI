package com.studywithbobby;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.FileSystemResource;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CourseLibraryTests {

    private static final String QUESTION = "What is the difference of two squares?";

    @TestConfiguration
    static class NoPaidCalls {

        @Bean
        @Primary
        EmbeddingModel wordEmbeddingModel() {
            return new WordEmbeddingModel();
        }
    }

    @Autowired
    private CourseLibrary library;

    @BeforeEach
    void loadTheCourse() {
        library.load("special-products", new FileSystemResource("../courses/special-products.md"));
    }

    @Test
    void findsThePartAboutTheQuestion() {
        List<CoursePart> parts = library.search("special-products", QUESTION);

        assertThat(parts.getFirst().text()).contains("a² − b²");
    }

    @Test
    void neverSearchesInAnotherCourse() {
        List<CoursePart> parts = library.search("linear-equations", QUESTION);

        assertThat(parts).isEmpty();
    }
}
