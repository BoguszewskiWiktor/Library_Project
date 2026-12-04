CREATE TABLE books (
    isbn             VARCHAR(255) PRIMARY KEY,
    title            VARCHAR(255) NOT NULL,
    author           VARCHAR(255) NOT NULL,
    publication_year INTEGER      NOT NULL CHECK (publication_year > 0)
);

CREATE TABLE book_copies (
    id      VARCHAR(255) PRIMARY KEY,
    isbn    VARCHAR(255) NOT NULL REFERENCES books (isbn)
);

CREATE INDEX idx_book_copies_isbn ON book_copies (isbn);

CREATE TABLE members (
    id         VARCHAR(255) PRIMARY KEY,
    first_name VARCHAR(255) NOT NULL,
    last_name  VARCHAR(255) NOT NULL,
    email      VARCHAR(255) NOT NULL CHECK (email LIKE '%@%')
);

CREATE TABLE loans (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id   VARCHAR(255) NOT NULL REFERENCES members (id),
    loan_date   DATE NOT NULL,
    due_date    DATE NOT NULL,
    return_date DATE,
    copy_id     VARCHAR(255) NOT NULL REFERENCES book_copies (id),
    CHECK (due_date >= loan_date),
    CHECK (return_date IS NULL OR return_date >= loan_date)
);

CREATE UNIQUE INDEX idx_loans_active_copy
ON loans (copy_id)
WHERE return_date IS NULL;