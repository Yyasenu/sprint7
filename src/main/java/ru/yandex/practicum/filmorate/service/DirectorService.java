package ru.yandex.practicum.filmorate.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.expection.ConditionsNotMetException;
import ru.yandex.practicum.filmorate.expection.DatabaseException;
import ru.yandex.practicum.filmorate.expection.NotFoundException;
import ru.yandex.practicum.filmorate.model.Director;
import ru.yandex.practicum.filmorate.storage.DirectorStorage;

import java.util.Collection;
import java.util.Objects;


@Service
public class DirectorService {
    private final DirectorStorage directorStorage;

    public DirectorService(@Qualifier("directorDbStorage") DirectorStorage directorStorage) {
        this.directorStorage = directorStorage;
    }

    public Collection<Director> getAllDirectors() {
        return directorStorage.getAllDirectors();
    }


    public Director getDirector(long directorId) {
        return directorStorage.getDirectorById(directorId)
                .orElseThrow(() ->
                        new NotFoundException("Режиссер с id = " + directorId + " не найден"));
    }

    public Director createDirector(Director director) {
        validateDirector(director);
        return directorStorage.createDirector(director);
    }

    public Director update(Director director) {
        if (director.getId() == null || director.getId() <= 0) {
            throw new ConditionsNotMetException("Передан некорректный director_id");
        }
        checkDirectorExists(director.getId());
        validateDirector(director);

        return directorStorage.updateDirector(director);
    }

    public void delete(long directorId) {
        checkDirectorExists(directorId);

        boolean deleted = directorStorage.deleteDirector(directorId);

        if (!deleted) {
            throw new DatabaseException("Не удалось удалить режиссёра");
        }
    }

    private void validateDirector(Director director) {
        if (director == null) {
            throw new ConditionsNotMetException("Режиссера не существует");
        }

        if (director.getName() == null || director.getName().isBlank()) {
            throw new ConditionsNotMetException("Имя режиссера не может быть пустым");
        }

        if (director.getName().length() > 100) {
            throw new ConditionsNotMetException("Имя режиссера не может быть больше 100");
        }

        if (nameDirectorExist(director.getName(), director.getId())) {
            throw new ConditionsNotMetException("Режиссер уже существует");
        }

    }

    private void checkDirectorExists(long id) {
        if (directorStorage.getDirectorById(id).isEmpty()) {
            throw new NotFoundException("Режиссер не найден");
        }
    }

    private boolean nameDirectorExist(String name, Long id) {
        return directorStorage.getAllDirectors().stream()
                .anyMatch(d ->
                        d.getName().equalsIgnoreCase(name)
                                && !Objects.equals(d.getId(), id)
                );
    }

}
