package ru.yandex.practicum.filmorate.storage;

import ru.yandex.practicum.filmorate.model.Director;

import java.util.Collection;
import java.util.Optional;

public interface DirectorStorage {
    Collection<Director> getAllDirectors();

    Optional<Director> getDirectorById(long directorId);

    Director createDirector(Director director);

    Director updateDirector(Director director);

    boolean deleteDirector(long directorId);
}

