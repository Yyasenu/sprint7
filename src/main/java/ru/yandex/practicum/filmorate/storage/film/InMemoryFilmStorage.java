package ru.yandex.practicum.filmorate.storage.film;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.expection.NotFoundException;
import ru.yandex.practicum.filmorate.expection.ValidationException;
import ru.yandex.practicum.filmorate.model.Film;

import java.time.LocalDate;
import java.util.*;

@Slf4j
@Component
public class InMemoryFilmStorage implements FilmStorage {

    private final Map<Long, Film> films = new HashMap<>();

    @Override
    public Film getFilmById(Long id) {
        return films.get(id);
    }

    @Override
    public Collection<Film> getAllFilms() {
        return films.values();
    }

    @Override
    public Film userLikesFilm(Long id, Long userId) {
        Film film = getFilmById(id);
        film.getLikes().add(userId);
        return film;
    }

    @Override
    public Film deleteLikesFilm(Long id, Long userId) {
        Film film = getFilmById(id);
        film.getLikes().remove(userId);
        return film;
    }

    @Override
    public Collection<Film> getSortFilmsByDirectorYear(long directorId) {
        return films.values().stream()
                .sorted(Comparator.comparing(Film::getReleaseDate))
                .toList();
    }

    @Override
    public Collection<Film> getSortFilmsByDirectorLikes(long directorId) {
        return films.values().stream()
                .sorted(Comparator.comparing((Film f) -> f.getLikes().size()).reversed())
                .toList();
    }

    @Override
    public Collection<Film> searchByDirector(String query) {
        return films.values().stream()
                .filter(film -> film.getDirectors() != null &&
                        film.getDirectors().stream()
                                .anyMatch(d -> d.getName().toLowerCase().contains(query.toLowerCase())))
                .toList(); // не использовал equalsIgnoreCase() т.к. там требуется точное совпадение
    }

    @Override
    public Collection<Film> searchByTitle(String query) {
        return films.values().stream()
                .filter(film -> film.getName() != null &&
                        film.getName().toLowerCase().contains(query.toLowerCase()))
                .toList();
    }

    @Override
    public Collection<Film> searchByDirectorAndTitle(String query) {
        return films.values().stream()
                .filter(film -> film.getDirectors() != null &&
                        film.getDirectors().stream()
                                .anyMatch(d -> d.getName().toLowerCase().contains(query.toLowerCase())) &&
                        film.getName() != null &&
                        film.getName().toLowerCase().contains(query.toLowerCase()))
                .toList();
    }

    @Override
    public Film createFilm(Film film) {
        if (film.getReleaseDate().isBefore(LocalDate.of(1895, 12, 28))) {
            throw new ValidationException("Дата релиза — не раньше 28 декабря 1895 года!");
        }
        film.setId(getNextId());
        log.debug("Валидация пройдена.");
        films.put(film.getId(), film);
        log.debug("Фильм добавлен в список.");
        return film;
    }

    @Override
    public Film updateFilm(Film film) {
        if (film.getId() == null) {
            throw new ValidationException("Id должен быть указан!");
        }
        if (films.containsKey(film.getId())) {
            if (film.getReleaseDate().isBefore(LocalDate.of(1895, 12, 28))) {
                throw new ValidationException("Дата релиза — не раньше 28 декабря 1895 года!");
            }
            films.put(film.getId(), film);
            return film;
        } else throw new NotFoundException("Такого фильма нет в списке!");
    }

    @Override
    public Collection<Film> getCommonFilms(Long userId, Long friendId) {
        return films.values()
                .stream()
                .filter(f -> f.getLikes().contains(userId) && f.getLikes().contains(friendId))
                .sorted((f1, f2) -> Integer.compare(f2.getLikes().size(), f1.getLikes().size()))
                .toList();
    }

    private Long getNextId() {
        long currentMaxId = films.keySet()
                .stream()
                .mapToLong(id -> id)
                .max()
                .orElse(0);
        return ++currentMaxId;
    }

    @Override
    public Collection<Film> getMostPopularFilms(int limit, Long genreId, Integer year) {
        return films.values().stream()
                .filter(film -> genreId == null || film.getGenres().stream()
                        .anyMatch(genre -> genre.getId().equals(genreId)))
                .filter(film -> year == null || film.getReleaseDate().getYear() == year)
                .sorted(Comparator.comparing((Film f) -> f.getLikes().size()).reversed())
                .limit(limit)
                .toList();
    }

    @Override
    public void deleteFilm(Long id) {
        if (!films.containsKey(id)) {
            throw new NotFoundException("Такого фильма нет в списке!");
        }
        films.remove(id);
    }
}