package ru.yandex.practicum.filmorate.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import ru.yandex.practicum.filmorate.dto.FilmDto;
import ru.yandex.practicum.filmorate.storage.dao.mappers.FilmMapper;
import ru.yandex.practicum.filmorate.model.Film;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.filmorate.service.FilmService;

import java.util.Collection;

@RestController
@RequiredArgsConstructor
@RequestMapping("/films")
public class FilmController {
    private final FilmService filmService;

    @GetMapping
    public Collection<Film> getAllFilms() {
        return filmService.getAllFilms();
    }

    @GetMapping("/{id}")
    public Film getFilmById(@PathVariable("id") long id) {
        return filmService.getFilmById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Film createFilm(@Valid @RequestBody FilmDto filmDto) {
        Film film = FilmMapper.mapToFilm(filmDto);
        return filmService.createFilm(film);
    }

    @PutMapping
    public Film updateFilm(@Valid @RequestBody FilmDto filmDto) {
        Film film = FilmMapper.mapToFilm(filmDto);
        return filmService.updateFilm(film);
    }

    @PutMapping("/{id}/like/{userId}")
    public Film userLikesFilm(@PathVariable("id") Long id, @PathVariable("userId") Long userId) {
        return filmService.userLikesFilm(id, userId);
    }

    @DeleteMapping("/{id}/like/{userId}")
    public Film deleteLikesFilm(@PathVariable("id") Long id, @PathVariable("userId") Long userId) {
        return filmService.deleteLikesFilm(id, userId);
    }

    @GetMapping("/popular")
    public Collection<Film> listFirstCountFilm(@RequestParam(defaultValue = "10") int count) {
        return filmService.listFirstCountFilm(count);
    }

    @GetMapping("/director/{directorId}")
    public Collection<Film> getFilmsByDirector(
            @PathVariable long directorId,
            @RequestParam(required = false) String sortBy
    ) {
        return filmService.getSortFilmsByDirector(directorId, sortBy);
    }

    @GetMapping("/search")
    public Collection<Film> getSortedFilmsByDirectorOrTitleOrBoth(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String by
    ) {
        return filmService.getSortedFilmsQueryBy(query, by);
    }

    @GetMapping("/common")
    public Collection<Film> getCommonFilms(
            @RequestParam("userId") Long userId,
            @RequestParam("friendId") Long friendId
    ) {
        return filmService.getCommonFilms(userId, friendId);
    }

}