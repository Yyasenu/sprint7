package ru.yandex.practicum.filmorate.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.expection.ConditionsNotMetException;
import ru.yandex.practicum.filmorate.expection.DatabaseException;
import ru.yandex.practicum.filmorate.expection.NotFoundException;
import ru.yandex.practicum.filmorate.expection.ValidationException;
import ru.yandex.practicum.filmorate.model.Director;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.storage.DirectorStorage;
import ru.yandex.practicum.filmorate.storage.film.FilmStorage;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.time.LocalDate;
import java.util.*;

@Service
public class FilmService {
    private final FilmStorage filmStorage;
    private final UserStorage userStorage;
    private final DirectorStorage directorStorage;

    public FilmService(@Qualifier("filmDbStorage") FilmStorage filmStorage,
                       @Qualifier("userDbStorage") UserStorage userStorage,
                       @Qualifier("directorDbStorage") DirectorStorage directorStorage) {
        this.filmStorage = filmStorage;
        this.userStorage = userStorage;
        this.directorStorage = directorStorage;
    }

    public Film getFilmById(Long id) {
        try {
            return filmStorage.getFilmById(id);
        } catch (EmptyResultDataAccessException e) {
            throw new NotFoundException("Такого фильма нет в списке!");
        }
    }

    public Film userLikesFilm(Long id, Long userId) {
        Film film = getFilmById(id);
        if (userStorage.getUserById(userId) == null) {
            throw new NotFoundException("Такого юзера нет в списке!");
        }
        if (film == null) {
            throw new NotFoundException("Такого фильма нет в списке!");
        }

        return filmStorage.userLikesFilm(id, userId);
    }

    public Film deleteLikesFilm(Long id, Long userId) {
        if (userStorage.getUserById(userId) == null) {
            throw new NotFoundException("Такого юзера нет!");
        }
        Film film = getFilmById(id);
        if (film == null) {
            throw new NotFoundException("Такого фильма нет в списке!");
        }
        return filmStorage.deleteLikesFilm(id, userId);
    }

    public Collection<Film> listFirstCountFilm(int count) {
        Collection<Film> films;
        films = sortingToDown().stream()
                .limit(count)
                .toList();
        return films;
    }

    public List<Film> sortingToDown() {
        ArrayList<Film> listFilms = new ArrayList<>(filmStorage.getAllFilms());
        listFilms.sort((Film film1, Film film2) ->
                Integer.compare(film2.getLikes().size(), film1.getLikes().size())
        );
        return listFilms;
    }

    public Collection<Film> getAllFilms() {
        return filmStorage.getAllFilms();
    }

    public Film createFilm(Film film) {
        checkFilmData(film);
        return filmStorage.createFilm(film);
    }

    public Film updateFilm(Film film) {
        return filmStorage.updateFilm(film);
    }

    private void checkFilmData(Film film) {
        if (film.getName() == null || film.getName().isBlank()) {
            throw new ConditionsNotMetException("название не может быть пустым");
        }
        if (film.getDescription().length() > 200) {
            throw new ValidationException("Максимальная длина описания — 200 символов");
        }
        if (film.getReleaseDate().isBefore(LocalDate.of(1895, 12, 28))) {
            throw new ValidationException("Дата релиза — не раньше 28 декабря 1895 года");
        }
        if (film.getDuration() <= 0) {
            throw new ValidationException("Продолжительность фильма должна быть положительным числом.");
        }

//        if (film.getDirectors() == null || film.getDirectors().isEmpty()) {
//            throw new ValidationException("Фильм должен содержать режиссёра");
//        }
//
//        Director director = film.getDirectors().getFirst();

      /*  если делать проверку директора на null обязательной тесты постамана не проходят
        ни в какую при создании фильма и кидает постоянно ValidationException("Фильм должен содержать режиссёра"),
        а так проходят, мб как-то связано с маппингом,
        когда мы сериализуем и десериализуем обьект
        при такой проверке(которая ниже) все проходит и в конце, когда получаем списки по годам или по лайкам
        там режиссеры появляются
        может это еще связано с тем, что сначала создаются фильмы, а потом уже режиссеры,
        поэтому там null и в итоге кидает исключение которое представленно выше
        скорее всего из-за этого
        */
        if (film.getDirectors() != null && !film.getDirectors().isEmpty()) {

            Director director = film.getDirectors().getFirst();

            if (director.getId() == null || director.getId() <= 0) {
                throw new ValidationException("Некорректный id режиссёра");
            }

            if (!directorExists(director.getId())) {
                throw new DatabaseException("Такого режиссёра не существует!");
            }
        }
    }

    private boolean directorExists(long id) {
        return directorStorage.getDirectorById(id).isPresent();
    }

    public Collection<Film> getSortFilmsByDirector(long directorId, String sortBy) {
        directorStorage.getDirectorById(directorId)
                .orElseThrow(() -> new NotFoundException("Режиссер не найден"));

        if ("year".equals(sortBy)) {
            // сортировка по году
            return filmStorage.getSortFilmsByDirectorYear(directorId);
        } else if ("likes".equals(sortBy)) {
            // сортировка по лайкам
            return filmStorage.getSortFilmsByDirectorLikes(directorId);
        }
        throw new ConditionsNotMetException("Некорректный параметр sortBy");
    }

    public Collection<Film> getSortedFilmsQueryBy(String query, String by) {
        if (query == null || query.isBlank()) {
            throw new ConditionsNotMetException("Параметр поиска query не может быть пустым");
        }

        if (by == null || by.isBlank()) {
            throw new ConditionsNotMetException("Параметр поиска by не может быть пустым");
        }

        return switch (by) {
            case "director" -> filmStorage.searchByDirector(query);
            case "title" -> filmStorage.searchByTitle(query);
            case "director,title", "title,director" -> filmStorage.searchByDirectorAndTitle(query);
            default -> throw new ConditionsNotMetException("Некорректный параметр query или by");
        };
    }

    public Collection<Film> getMostPopularFilms(int limit, Long genreId, Integer year) {
        return filmStorage.getMostPopularFilms(limit, genreId, year);
    }

    public Collection<Film> getCommonFilms(Long userId, Long friendId) {
        return filmStorage.getCommonFilms(userId, friendId);
    }

    public void deleteFilm(Long id) {
        try {
            filmStorage.getFilmById(id);
        } catch (EmptyResultDataAccessException | ValidationException e) {
            throw new NotFoundException("Такого фильма нет в списке!");
        }
        filmStorage.deleteFilm(id);
    }
}