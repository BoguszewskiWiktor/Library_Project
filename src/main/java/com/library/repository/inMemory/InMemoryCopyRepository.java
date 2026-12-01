package com.library.repository.inMemory;

import com.library.model.BookCopy;
import com.library.repository.CopyRepository;

import java.util.*;

public class InMemoryCopyRepository implements CopyRepository {

    private final Map<String, BookCopy> copies = new LinkedHashMap<>();

    @Override
    public void save(BookCopy bookCopy) {
        copies.put(bookCopy.id(), bookCopy);
    }

    @Override
    public Optional<BookCopy> findById(String id) {
        return Optional.ofNullable(copies.get(id));
    }

    @Override
    public boolean existsById(String id) {
        return copies.containsKey(id);
    }

    @Override
    public List<BookCopy> findByIsbn(String isbn) {
        List<BookCopy> bookCopies = new ArrayList<>();

        for (BookCopy copy : copies.values()) {
            if (copy.isbn().equals(isbn)) {
                bookCopies.add(copy);
            }
        }
        return List.copyOf(bookCopies);
    }
}