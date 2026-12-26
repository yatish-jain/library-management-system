package org.airtribe.library.repository;

import java.util.List;
import java.util.Optional;

/** Storage abstraction: services depend on this, so persistence can be added without touching them. */
public interface Repository<T> {
    void save(T item);
    Optional<T> findById(String id);
    List<T> findAll();
    void delete(String id);
}
