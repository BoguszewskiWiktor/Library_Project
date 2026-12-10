package com.library.exception;

public class LoanNotFoundException extends LibraryException {
    public LoanNotFoundException(String copyId) {
        super("No active loan for copy " + copyId);
    }
}
