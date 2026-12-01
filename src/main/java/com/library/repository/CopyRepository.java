package com.library.repository;

import com.library.model.BookCopy;

import java.util.List;
import java.util.Optional;

/**
 * Storage for book copies. Contains no business rules.
 */
public interface CopyRepository {

    /** Stores the copy. Does not check for duplicates (the service does). Save the copy with same id overwrite old copy. */
    void save(BookCopy bookCopy);

    /** Returns the copy with the given ID, or an empty Optional if there is none. */
    Optional<BookCopy> findById(String id);

    /** Returns true if a copy with the given ID is stored. */
    boolean existsById(String id);

    /** Returns all book copies with given ISBN in insertion order. Never returns null. */
    List<BookCopy> findByIsbn(String isbn);
}