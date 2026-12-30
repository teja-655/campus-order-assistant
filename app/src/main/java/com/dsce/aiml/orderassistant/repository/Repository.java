package com.dsce.aiml.orderassistant.repository;

import java.util.List;
import java.util.Optional;

/**
 * Generic CRUD repository interface demonstrating Java Generics.
 */
public interface Repository<T, ID> {
    Optional<T> findById(ID id);

    List<T> findAll();

    void save(T entity);
}
