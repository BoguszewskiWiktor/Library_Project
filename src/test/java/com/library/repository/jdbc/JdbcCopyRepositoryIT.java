package com.library.repository.jdbc;

import com.library.exception.StorageException;
import com.library.model.Book;
import com.library.model.BookCopy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class JdbcCopyRepositoryIT {

    private final TestDatabase testDatabase = new TestDatabase();
    private JdbcCopyRepository copyRepository;
    private final Book book1 = new Book("111", "Harry Potter", "J.K. Rowling", 1999);
    private final Book book2 = new Book("222", "Effective Java", "Joshua Bloch", 2018);

    @BeforeEach
    void setUp() {
        testDatabase.cleanDatabase();
        copyRepository = new JdbcCopyRepository(testDatabase.connectionFactory());
        JdbcBookRepository bookRepository = new JdbcBookRepository(testDatabase.connectionFactory());

        bookRepository.save(book1);
        bookRepository.save(book2);
    }

    @Test
    void save_whenCopyIsValid_canBeReadBack() {
        BookCopy copy = new BookCopy("111-1", "111");
        copyRepository.save(copy);

        assertEquals(Optional.of(copy), copyRepository.findById("111-1"));
    }

    @Test
    void save_whenIdAlreadyExists_throwsStorageException() {
        BookCopy copy = new BookCopy("111-1", "111");
        copyRepository.save(copy);

        assertThrows(StorageException.class, () -> copyRepository.save(new BookCopy("111-1", "222")));
        assertEquals(Optional.of(copy), copyRepository.findById("111-1"));
    }

    @Test
    void save_whenBookDoesNotExist_throwsStorageException() {
        assertThrows(StorageException.class, () -> copyRepository.save(new BookCopy("999-1", "999")));
    }

    @Test
    void findById_whenIdUnknown_returnsEmptyOptional() {
        BookCopy copy = new BookCopy("111-1", "111");
        copyRepository.save(copy);

        assertEquals(Optional.empty(), copyRepository.findById("111-2"));
    }

    @Test
    void findById_whenManyCopiesSaved_returnsCopyWithGivenId() {
        BookCopy firstBookCopy = new BookCopy("111-1", "111");
        BookCopy secondBookCopy = new BookCopy("222-1", "222");
        copyRepository.save(secondBookCopy);
        copyRepository.save(firstBookCopy);

        assertEquals(Optional.of(firstBookCopy), copyRepository.findById("111-1"));
        assertEquals(Optional.of(secondBookCopy), copyRepository.findById("222-1"));
    }

    @Test
    void existsById_whenCopyExists_returnsTrue() {
        BookCopy copy = new BookCopy("111-1", "111");
        copyRepository.save(copy);

        assertTrue(copyRepository.existsById("111-1"));
    }

    @Test
    void existsById_whenCopyDoesNotExist_returnsFalse() {
        BookCopy copy = new BookCopy("111-1", "111");
        copyRepository.save(copy);

        assertFalse(copyRepository.existsById("999-1"));
    }

    @Test
    void findByIsbn_whenNoCopies_returnsEmptyList() {
        assertEquals(List.of(), copyRepository.findByIsbn("111"));
    }

    @Test
    void findByIsbn_whenBookDoesNotExist_returnsEmptyList() {
        assertEquals(List.of(), copyRepository.findByIsbn("999"));
    }

    @Test
    void findByIsbn_whenCopiesSaved_returnsThemOrderedById() {
        BookCopy copy2 = new BookCopy("111-2", "111");
        BookCopy copy1 = new BookCopy("111-1", "111");

        copyRepository.save(copy2);
        copyRepository.save(copy1);

        assertEquals(List.of(copy1, copy2), copyRepository.findByIsbn("111"));
    }

    @Test
    void findByIsbn_whenCopiesOfDifferentBooks_returnsOnlyCopiesOfGivenBook() {
        BookCopy copy1 = new BookCopy("111-1", "111");
        BookCopy copy2 = new BookCopy("111-2", "111");
        BookCopy copy3 = new BookCopy("222-1", "222");

        copyRepository.save(copy2);
        copyRepository.save(copy3);
        copyRepository.save(copy1);

        assertEquals(List.of(copy1, copy2), copyRepository.findByIsbn("111"));
    }

    @Test
    void findByIsbn_whenReturnedListIsModified_throwsUnsupportedOperationException() {
        BookCopy copy1 = new BookCopy("111-1", "111");
        BookCopy copy2 = new BookCopy("111-2", "111");

        copyRepository.save(copy1);

        assertThrows(UnsupportedOperationException.class, () -> copyRepository.findByIsbn("111").add(copy2));
        assertEquals(List.of(copy1), copyRepository.findByIsbn("111"));

    }
}