-- v0.6, step 1: create the table for book copies
CREATE TABLE book_copies (
    id      VARCHAR(255) PRIMARY KEY,
    isbn    VARCHAR(255) NOT NULL REFERENCES books (isbn)
);

CREATE INDEX idx_book_copies_isbn ON book_copies (isbn);

-- v0.6, step 2: create one copy (<isbn>-1) for every existing book
INSERT INTO book_copies (id, isbn)
SELECT isbn || '-1', isbn
FROM books;

