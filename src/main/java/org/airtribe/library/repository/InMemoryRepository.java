package org.airtribe.library.repository;

import java.util.*;
import java.util.function.Function;

public class InMemoryRepository<T> implements Repository<T> {
    private final Map<String, T> items = new LinkedHashMap<>();
    private final Function<T, String> idOf;

    public InMemoryRepository(Function<T, String> idOf) { this.idOf = idOf; }

    @Override public void save(T item) { items.put(idOf.apply(item), item); }
    @Override public Optional<T> findById(String id) { return Optional.ofNullable(items.get(id)); }
    @Override public List<T> findAll() { return List.copyOf(items.values()); }
    @Override public void delete(String id) { items.remove(id); }
}
