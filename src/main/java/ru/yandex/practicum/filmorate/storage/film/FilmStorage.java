package ru.yandex.practicum.filmorate.storage.film;

import ru.yandex.practicum.filmorate.model.Film;

import java.util.Collection;

public interface FilmStorage {

    Film getFilmById(Long id);

    Collection<Film> getAllFilms();

    Film createFilm(Film film);

    Film updateFilm(Film film);

    Film userLikesFilm(Long id, Long userId);

    Film deleteLikesFilm(Long id, Long userId);

    Collection<Film> getSortFilmsByDirectorYear(long directorId);

    Collection<Film> getSortFilmsByDirectorLikes(long directorId);

    Collection<Film> searchByDirector(String query);

    Collection<Film> searchByTitle(String query);

    Collection<Film> searchByDirectorAndTitle(String query);

    Collection<Film> getMostPopularFilms(int limit, Long genreId, Integer year);

    Collection<Film> getCommonFilms(Long userId, Long friendId);

    void deleteFilm(Long id);
}