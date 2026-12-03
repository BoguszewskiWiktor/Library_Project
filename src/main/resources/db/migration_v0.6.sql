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

ALTER TABLE loans
ADD COLUMN copy_id VARCHAR(255) REFERENCES book_copies(id);

UPDATE loans
SET copy_id = isbn || '-1';

ALTER TABLE loans
ALTER COLUMN copy_id SET NOT NULL;

CREATE UNIQUE INDEX idx_loans_active_copy
ON loans (copy_id)
WHERE return_date IS NULL;

DROP INDEX one_active_loan_per_book;

ALTER TABLE loans
DROP COLUMN isbn;