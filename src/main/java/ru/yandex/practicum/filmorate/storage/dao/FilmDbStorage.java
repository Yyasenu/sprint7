package ru.yandex.practicum.filmorate.storage.dao;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.expection.DatabaseException;
import ru.yandex.practicum.filmorate.expection.NotFoundException;
import ru.yandex.practicum.filmorate.expection.ValidationException;
import ru.yandex.practicum.filmorate.model.Director;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.storage.dao.mappers.FilmRowMapper;
import ru.yandex.practicum.filmorate.storage.film.FilmStorage;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class FilmDbStorage implements FilmStorage {
    private final JdbcTemplate jdbcTemplate;
    private final UserDbStorage userDbStorage;

    private static final String CREATE_QUERY = """
            INSERT INTO films (name,description,releaseDate,duration) VALUES (?,?,?,?)
            """;
    private static final String UPDATE_QUERY = """
            UPDATE films SET name = ?, description = ?, releaseDate = ?, duration = ? WHERE id = ?
            """;
    private static final String GET_ID_QUERY = """
            SELECT * FROM films WHERE id = ?
            """;
    private static final String GET_ALL_QUERY = """
            SELECT * FROM films
            """;
    private static final String GET_SORT_BY_YEARS_QUERY = """
            SELECT DISTINCT f.*
            FROM films f
            JOIN film_directors fd ON f.id = fd.film_id
            WHERE fd.director_id = ?
            ORDER BY f.releaseDate
            """;
    private static final String GET_SORT_BY_YEARS_LIKES = """
            SELECT f.*
            FROM films f
            JOIN film_directors fd ON f.id = fd.film_id
            LEFT JOIN films_likes fl ON f.id = fl.films_id
            WHERE fd.director_id = ?
            GROUP BY f.id
            ORDER BY COUNT(fl.users_id) DESC
            """;
    private static final String GET_SORT_BY_TITLE = """
            SELECT f.*
            FROM films f
            LEFT JOIN films_likes fl ON f.id = fl.films_id
            WHERE LOWER(f.name) LIKE CONCAT('%', LOWER(?), '%')
            GROUP BY f.id
            ORDER BY COUNT(fl.films_id) DESC
            """;
    private static final String GET_SORT_BY_DIRECTOR = """
            SELECT f.*
            FROM films f
            JOIN film_directors fd ON f.id = fd.film_id
            JOIN directors d ON d.id = fd.director_id
            LEFT JOIN films_likes fl ON f.id = fl.films_id
            WHERE LOWER(d.name) LIKE CONCAT('%', LOWER(?), '%')
            GROUP BY f.id
            ORDER BY COUNT(fl.films_id) DESC
            """;
    private static final String GET_SORT_BY_TITLE_AND_DIRECTOR = """
            SELECT f.*
            FROM films f
            LEFT JOIN film_directors fd ON f.id = fd.film_id
            LEFT JOIN directors d ON d.id = fd.director_id
            LEFT JOIN films_likes fl ON f.id = fl.films_id
            WHERE LOWER(f.name) LIKE CONCAT('%', LOWER(?), '%')
               OR LOWER(d.name) LIKE CONCAT('%', LOWER(?), '%')
            GROUP BY f.id
            ORDER BY COUNT(fl.films_id) DESC
            """;
    private static final String GET_COMMON_FILMS = """
            SELECT f.*
            FROM films f
            JOIN films_likes fl1 ON f.id = fl1.films_id AND fl1.users_id = ?
            JOIN films_likes fl2 ON f.id = fl2.films_id AND fl2.users_id = ?
            group by ID, NAME, DESCRIPTION, RELEASEDATE, DURATION
            ORDER BY count(fl2.FILMS_ID) desc;
            """;

    @Override
    public Film getFilmById(Long id) {
        try {
            return jdbcTemplate.queryForObject(GET_ID_QUERY, new FilmRowMapper(jdbcTemplate), id);
        } catch (DataAccessException e) {
            throw new ValidationException("Такого фильма не существует!");
        }
    }

    @Override
    public Collection<Film> getAllFilms() {
        return jdbcTemplate.query(GET_ALL_QUERY, new FilmRowMapper(jdbcTemplate));
    }

    @Override
    public Film createFilm(Film film) {
        if (film.getReleaseDate().isBefore(LocalDate.of(1895, 12, 28))) {
            throw new ValidationException("Дата релиза — не раньше 28 декабря 1895 года!");
        }
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement stmt = connection.prepareStatement(CREATE_QUERY, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, film.getName());
            stmt.setString(2, film.getDescription());
            stmt.setDate(3, Date.valueOf(film.getReleaseDate()));
            stmt.setInt(4, film.getDuration());
            return stmt;
        }, keyHolder);
        film.setId(Objects.requireNonNull(keyHolder.getKey()).longValue());
        if (film.getGenres() != null) {
            for (Genre genres : film.getGenres()) {
                try {
                    jdbcTemplate.update("INSERT INTO films_genre (films_id, genre_id) VALUES (?, ?)", film.getId(), genres.getId());
                    film.setGenres(new HashSet<>(film.getGenres()));
                } catch (DataAccessException e) {
                    throw new DatabaseException("Такого жанра не существует!");
                }
            }
        }
        if (film.getMpa() != null) {
            try {
                jdbcTemplate.update("INSERT INTO films_rating (films_id, rating_id) VALUES (?, ?)", film.getId(), film.getMpa().getId());
                film.setMpa(film.getMpa());
            } catch (DataAccessException e) {
                throw new DatabaseException("Такого рейтинга не существует!");
            }
        }
        if (film.getDirectors() != null && !film.getDirectors().isEmpty()) {
            for (Director director : film.getDirectors()) {
                jdbcTemplate.update(
                        "INSERT INTO film_directors (film_id, director_id) VALUES (?, ?)",
                        film.getId(),
                        director.getId()
                );
            }
        }
        return film;
    }

    @Override
    public Film updateFilm(Film film) {
        try {
            jdbcTemplate.queryForObject(GET_ID_QUERY, new FilmRowMapper(jdbcTemplate), film.getId());
        } catch (DataAccessException e) {
            throw new NotFoundException("Такого фильма нет в списке!");
        }
        jdbcTemplate.update(connection -> {
            PreparedStatement stmt = connection.prepareStatement(UPDATE_QUERY);
            stmt.setString(1, film.getName());
            stmt.setString(2, film.getDescription());
            stmt.setDate(3, Date.valueOf(film.getReleaseDate()));
            stmt.setInt(4, film.getDuration());
            stmt.setLong(5, film.getId());
            return stmt;
        });
        jdbcTemplate.update(
                "DELETE FROM film_directors WHERE film_id = ?",
                film.getId()
        );

        if (film.getDirectors() != null) {
            for (Director director : film.getDirectors()) {
                jdbcTemplate.update(
                        "INSERT INTO film_directors (film_id, director_id) VALUES (?, ?)",
                        film.getId(),
                        director.getId()
                );
            }
        }

        return film;

    }

    @Override
    public Film userLikesFilm(Long id, Long userId) {
        getFilmById(id);
        userDbStorage.getUserById(userId);
        jdbcTemplate.update("INSERT INTO films_likes (films_id, users_id) VALUES (?, ?)", id, userId);
        return getFilmById(id);
    }

    @Override
    public Film deleteLikesFilm(Long id, Long userId) {
        getFilmById(id);
        userDbStorage.getUserById(userId);
        jdbcTemplate.update("DELETE FROM films_likes WHERE films_id=? AND users_id=?", id, userId);
        return getFilmById(id);
    }

    @Override
    public Collection<Film> getSortFilmsByDirectorYear(long directorId) {
        return jdbcTemplate.query(
                GET_SORT_BY_YEARS_QUERY,
                new FilmRowMapper(jdbcTemplate),
                directorId
        );
    }

    @Override
    public Collection<Film> getSortFilmsByDirectorLikes(long directorId) {
        return jdbcTemplate.query(
                GET_SORT_BY_YEARS_LIKES,
                new FilmRowMapper(jdbcTemplate),
                directorId
        );
    }

    @Override
    public Collection<Film> searchByDirector(String query) {
        return jdbcTemplate.query(
                GET_SORT_BY_DIRECTOR,
                new FilmRowMapper(jdbcTemplate),
                query
        );
    }

    @Override
    public Collection<Film> searchByTitle(String query) {
        return jdbcTemplate.query(
                GET_SORT_BY_TITLE,
                new FilmRowMapper(jdbcTemplate),
                query
        );
    }

    @Override
    public Collection<Film> searchByDirectorAndTitle(String query) {
        return jdbcTemplate.query(
                GET_SORT_BY_TITLE_AND_DIRECTOR,
                new FilmRowMapper(jdbcTemplate),
                query,
                query
        );
    }

    @Override
    public Collection<Film> getMostPopularFilms(int limit, Long genreId, Integer year) {
        String baseQuery = """
                SELECT f.*
                FROM films f
                LEFT JOIN films_likes fl ON f.id = fl.films_id
                """;

        List<String> conditions = new ArrayList<>();
        List<Object> params = new ArrayList<>();

        if (genreId != null) {
            conditions.add("f.id IN (SELECT films_id FROM films_genre WHERE genre_id = ?)");
            params.add(genreId);
        }

        if (year != null) {
            conditions.add("EXTRACT(YEAR FROM f.releaseDate) = ?");
            params.add(year);
        }

        String whereClause = conditions.isEmpty() ? "" : "WHERE " + String.join(" AND ", conditions);
        String orderAndLimit = "GROUP BY f.id ORDER BY COUNT(fl.users_id) DESC, f.id LIMIT ?";
        params.add(limit);

        String finalQuery = baseQuery + whereClause + orderAndLimit;

        return jdbcTemplate.query(finalQuery, new FilmRowMapper(jdbcTemplate), params.toArray());
    }

    public Collection<Film> getCommonFilms(Long userId, Long friendId) {
        return jdbcTemplate.query(
                GET_COMMON_FILMS,
                new FilmRowMapper(jdbcTemplate),
                userId,
                friendId);
    }

    @Override
    public void deleteFilm(Long id) {
        jdbcTemplate.update("DELETE FROM films_likes WHERE films_id = ?", id);
        jdbcTemplate.update("DELETE FROM films_genre WHERE films_id = ?", id);
        jdbcTemplate.update("DELETE FROM films_rating WHERE films_id = ?", id);
        jdbcTemplate.update("DELETE FROM film_directors WHERE film_id = ?", id);
        jdbcTemplate.update("DELETE FROM films WHERE id = ?", id);
    }
}