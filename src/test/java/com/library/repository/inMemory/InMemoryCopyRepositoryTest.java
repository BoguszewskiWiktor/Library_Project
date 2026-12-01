package com.library.repository.inMemory;

import com.library.model.BookCopy;
import com.library.repository.CopyRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class InMemoryCopyRepositoryTest {

    private final CopyRepository copyRepository = new InMemoryCopyRepository();
    private final BookCopy bookCopy1 = new BookCopy("111-1", "111");
    private final BookCopy bookCopy2 = new BookCopy("111-2", "111");
    private final BookCopy bookCopy3 = new BookCopy("222-1", "222");
    private final BookCopy bookCopy4 = new BookCopy("111-1", "222");

    @Test
    void save_whenSaveCopyCorrectly_findByIdShowsThisCopy() {
        copyRepository.save(bookCopy1);

        assertEquals(Optional.of(bookCopy1), copyRepository.findById(bookCopy1.id()));
    }

    @Test
    void save_whenIdAlreadyExists_overwritesOldCopy() {
        copyRepository.save(bookCopy1);
        copyRepository.save(bookCopy4);

        assertEquals(Optional.of(bookCopy4), copyRepository.findById("111-1"));
        assertEquals(List.of(), copyRepository.findByIsbn("111"));
    }

    @Test
    void findById_whenIdUnknown_returnsEmptyOptional() {
        assertEquals(Optional.empty(), copyRepository.findById("111"));
    }

    @Test
    void existsById_whenExists_returnsTrue() {
        copyRepository.save(bookCopy1);

        assertTrue(copyRepository.existsById("111-1"));
    }

    @Test
    void existsById_whenNotExists_returnsFalse() {
        assertFalse(copyRepository.existsById("111-1"));
    }

    @Test
    void findByIsbn_whenNoCopies_returnsEmptyList() {
        assertEquals(List.of(), copyRepository.findByIsbn("111"));
    }

    @Test
    void findByIsbn_whenCopiesSaved_returnsThemInInsertionOrder() {
        copyRepository.save(bookCopy1);
        copyRepository.save(bookCopy2);

        assertEquals(List.of(bookCopy1, bookCopy2), copyRepository.findByIsbn("111"));
    }

    @Test
    void findByIsbn_whenCopiesOfDifferentBooks_returnsOnlyCopiesOfGivenBook() {
        copyRepository.save(bookCopy1);
        copyRepository.save(bookCopy2);
        copyRepository.save(bookCopy3);

        assertEquals(List.of(bookCopy1, bookCopy2), copyRepository.findByIsbn("111"));
        assertEquals(List.of(bookCopy3), copyRepository.findByIsbn("222"));
    }

    @Test
    void findByIsbn_whenReturnedListIsModified_throwsUnsupportedOperationException() {
        copyRepository.save(bookCopy1);
        List<BookCopy> copies = copyRepository.findByIsbn("111");

        assertThrows(UnsupportedOperationException.class, () -> copies.add(bookCopy1));
        assertEquals(List.of(bookCopy1), copies);
    }
}