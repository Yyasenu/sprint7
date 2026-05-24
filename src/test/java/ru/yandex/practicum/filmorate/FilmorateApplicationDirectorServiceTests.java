package ru.yandex.practicum.filmorate;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import ru.yandex.practicum.filmorate.expection.ConditionsNotMetException;
import ru.yandex.practicum.filmorate.expection.NotFoundException;
import ru.yandex.practicum.filmorate.model.Director;
import ru.yandex.practicum.filmorate.service.DirectorService;

import java.util.Collection;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

@SpringBootTest
@AutoConfigureTestDatabase
@RequiredArgsConstructor(onConstructor_ = @Autowired)
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
public class FilmorateApplicationDirectorServiceTests {

    private final DirectorService directorService;

    @Test
    void getAllDirectors_shouldReturnEmptyList() {
        Collection<Director> result = directorService.getAllDirectors();

        assertThat(result).isEmpty();
    }

    @Test
    void getAllDirectors_shouldReturnAllDirectors() {
        directorService.createDirector(
                Director.builder().name("Director 1").build()
        );

        directorService.createDirector(
                Director.builder().name("Director 2").build()
        );

        Collection<Director> result = directorService.getAllDirectors();

        assertThat(result).hasSize(2);
    }

    @Test
    void getDirector_shouldReturnDirector() {
        Director created = directorService.createDirector(
                Director.builder()
                        .name("Nolan")
                        .build()
        );

        Director result = directorService.getDirector(created.getId());

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(created.getId());
        assertThat(result.getName()).isEqualTo("Nolan");
    }

    @Test
    void getDirector_shouldThrowNotFoundException() {
        assertThatThrownBy(() -> directorService.getDirector(999L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Режиссер с id = 999 не найден");
    }

    @Test
    void getDirector_shouldThrowException_whenIdIsZero() {
        assertThatThrownBy(() -> directorService.getDirector(0L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getDirector_shouldThrowException_whenIdIsNegative() {
        assertThatThrownBy(() -> directorService.getDirector(-5L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void createDirector_shouldCreateDirector() {
        Director director = Director.builder()
                .name("Christopher Nolan")
                .build();

        Director result = directorService.createDirector(director);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isNotNull();
        assertThat(result.getName()).isEqualTo("Christopher Nolan");
    }

    @Test
    void createDirector_shouldThrowException_whenNameIsEmpty() {
        Director director = Director.builder()
                .name("")
                .build();

        assertThatThrownBy(() -> directorService.createDirector(director))
                .isInstanceOf(ConditionsNotMetException.class);
    }

    @Test
    void createDirector_shouldThrowException_whenNameIsNull() {
        Director director = Director.builder()
                .name(null)
                .build();

        assertThatThrownBy(() -> directorService.createDirector(director))
                .isInstanceOf(ConditionsNotMetException.class);
    }

    @Test
    void createDirector_shouldThrowException_whenNameBlank() {
        Director director = Director.builder()
                .name("   ")
                .build();

        assertThatThrownBy(() -> directorService.createDirector(director))
                .isInstanceOf(ConditionsNotMetException.class);
    }

}
