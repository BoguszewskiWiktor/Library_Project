package com.library.model;

import com.library.util.Validation;

public record BookCopy(String id, String isbn) {

    public BookCopy {
        id = Validation.requireNotBlank(id, "id");
        isbn = Validation.requireNotBlank(isbn, "isbn");
    }
}