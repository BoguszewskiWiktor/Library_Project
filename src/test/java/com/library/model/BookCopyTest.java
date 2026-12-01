package com.library.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

public class BookCopyTest {

    @Test
    void constructor_withValidData_storesValues() {
        BookCopy bookCopy = new BookCopy("111-1", "111");

        assertEquals("111-1", bookCopy.id());
        assertEquals("111", bookCopy.isbn());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "   ", "\t"})
    void constructor_whenIdIsBlank_throwsIllegalArgumentException(String id) {
        assertThrows(IllegalArgumentException.class, () -> new BookCopy(id, "111"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "   ", "\t"})
    void constructor_whenIsbnIsBlank_throwsIllegalArgumentException(String isbn) {
        assertThrows(IllegalArgumentException.class, () -> new BookCopy("111-1", isbn));
    }

    @Test
    void constructor_whenTextHasSurroundingSpaces_stripsThem() {
        BookCopy bookCopy = new BookCopy("   111-1   ", "   111   ");

        assertEquals("111-1", bookCopy.id());
        assertEquals("111", bookCopy.isbn());
    }

    @Test
    void equals_whenBooksHaveSameData_returnsTrue() {
        BookCopy bookCopy1 = new BookCopy("111-1", "111");
        BookCopy bookCopy2 = new BookCopy("111-1", "111");

        assertEquals(bookCopy1, bookCopy2);
    }
}