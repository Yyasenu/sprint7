package ru.yandex.practicum.filmorate.storage.dao.mappers;

import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.dto.FilmDto;
import ru.yandex.practicum.filmorate.model.Director;
import ru.yandex.practicum.filmorate.model.Film;

import java.util.ArrayList;

@Service
public class FilmMapper {
    public static Film mapToFilm(FilmDto filmDto) {
        return Film.builder()
                .id(filmDto.getId())
                .name(filmDto.getName())
                .description(filmDto.getDescription())
                .releaseDate(filmDto.getReleaseDate())
                .duration(filmDto.getDuration())
                .genres(filmDto.getGenres())
                .mpa(filmDto.getMpa())
                .directors(
                        filmDto.getDirectors() == null
                                ? new ArrayList<>()
                                : filmDto.getDirectors().stream()
                                .map(d -> Director.builder()
                                        .id(d.getId())
                                        .build())
                                .toList()
                )
                .build();
    }
}
