package ru.yandex.practicum.filmorate.storage.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.model.Director;
import ru.yandex.practicum.filmorate.storage.DirectorStorage;

import java.util.Collection;
import java.util.Optional;

@Repository
public class DirectorDbStorage extends BaseRepository<Director> implements DirectorStorage {

    private final static String GET_ALL_QUERY = """
            SELECT * FROM directors
            """;
    private final static String GET_BY_ID_QUERY = """
            SELECT * FROM directors WHERE id = ?
            """;
    private final static String CREATE_QUERY = """
            INSERT INTO directors (name) VALUES (?);
            """;
    private final static String UPDATE_QUERY = """
            UPDATE directors SET name = ? WHERE id = ?
            """;
    private final static String DELETE_BY_ID_QUERY = """
            DELETE FROM directors WHERE id = ?
            """;

    public DirectorDbStorage(JdbcTemplate jdbc, RowMapper<Director> mapper) {
        super(jdbc, mapper);
    }

    @Override
    public Collection<Director> getAllDirectors() {
        return findMany(GET_ALL_QUERY);
    }

    @Override
    public Optional<Director> getDirectorById(long directorId) {
        return findOne(GET_BY_ID_QUERY, directorId);
    }

    @Override
    public Director createDirector(Director director) {
        long id = insert(
                CREATE_QUERY,
                director.getName());

        director.setId(id);
        return director;
    }

    @Override
    public Director updateDirector(Director director) {
        update(
                UPDATE_QUERY,
                director.getName(),
                director.getId()
        );

        return director;
    }

    @Override
    public boolean deleteDirector(long directorId) {
        return delete(DELETE_BY_ID_QUERY, directorId);
    }


}
