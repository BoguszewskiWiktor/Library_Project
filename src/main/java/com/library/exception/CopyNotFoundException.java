package com.library.exception;

public class CopyNotFoundException extends LibraryException {
    public CopyNotFoundException(String copyId) {
        super("Copy with id " + copyId + " was not found");
    }
}
