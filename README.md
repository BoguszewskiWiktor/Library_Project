# Library Management System

A console application for managing a small library: books, members and loans.
Written in plain Java as a learning project, with a focus on clean layered
architecture, validation, automated testing and persistence with JDBC and
PostgreSQL.

**Current version: v0.5** (console app with PostgreSQL persistence, late fees, unit and integration tests)

**In progress: v0.6** - several copies of one book (branch `feature/book-copies`, see
[Version 0.6: book copies (in progress)](#version-06-book-copies-in-progress))

## Tech stack

- Java 21
- Maven
- PostgreSQL + JDBC (`org.postgresql:postgresql`)
- JUnit 5 (unit and integration tests)
- Maven Surefire (unit tests) and Failsafe (integration tests)
- No frameworks yet (objects are wired manually in `Main`)

## Features

- Add books and register members
- Find a book by ISBN and search books by title or author
  (case-insensitive, surrounding spaces ignored)
- Check whether a book is available
- Borrow and return books
- List active loans and full loan history of a member
  (returned loans show their return date)
- List overdue loans
- Late fees: calculated per loan, shown in loan listings and after returning
  a book, with the total of a member's fees under the loan history
- List all books and all members
- Interactive console menu with readable error messages
- Data is stored in PostgreSQL and survives application restarts

## Console menu

```
1. Add book
2. List all books
3. Search books
4. Register member
5. List members
6. Borrow book
7. Return book
8. Show member's active loans
9. Show member's loan history
10. Show overdue loans
0. Exit
```

## Business rules

- One ISBN identifies exactly one copy of a book
- A loan lasts 14 days
- A member can have at most 5 active loans (returned loans do not count)
- A book can be borrowed only if it has no active loan
- ISBN and member id must be unique
- Required fields cannot be null or blank; the email must contain `@`
- A loan is overdue when it is still active and the due date has passed
- Late fee: 0.50 PLN for each day after the due date, capped at 25.00 PLN per
  loan (reached after 50 days)
- Returning a book on the due date or earlier costs nothing
- For an active loan the fee is counted up to today; for a returned loan it is
  counted up to the return date, so it stops growing after the return
- Late fees do not block borrowing

## Architecture

```
config       DatabaseConfig (loads a .properties file), ConnectionFactory
model        Book, Member (records with validation), Loan
util         Validation helpers
exception    LibraryException and its subclasses (unchecked)
repository   BookRepository, MemberRepository, LoanRepository (interfaces)
             InMemory... implementations (used in unit tests)
             Jdbc... implementations (PostgreSQL)
service      LibraryService - all business rules
ui           ConsoleUI, ConsoleInput, DemoData (optional sample data)
Main         assembles the objects and starts the UI
```

Dependencies point one way: `ui` -> `service` -> `repository` -> `model`.
The service depends only on repository interfaces, so the storage can be
replaced (memory, database) without changing business logic.

Design decisions:

- `Book` and `Member` are immutable records; `Loan` is a class because only
  its return date changes. `Loan` implements `equals` and `hashCode` by value.
- Book availability is derived from active loans, not stored on the book.
- A loan without a return date is active (`return_date IS NULL` in the
  database).
- Late fees are derived from the loan dates and are not stored in the
  database. Amounts use `BigDecimal` (created from text, two decimal places),
  never `double`. The calculation takes the reference date as a parameter, so
  it can be tested with fixed dates.
- Repositories never return `null` (they use `Optional` and empty lists) and
  return unmodifiable lists.
- Business errors are reported with custom unchecked exceptions
  (`BookNotFoundException`, `BookAlreadyExistsException`,
  `BookNotAvailableException`, `MemberNotFoundException`,
  `MemberAlreadyExistsException`, `LoanNotFoundException`,
  `LoanLimitExceededException`, `StorageException`). The UI catches them and
  prints a message. Database errors are wrapped in `StorageException` with the
  original cause.
- JDBC repositories use `PreparedStatement` with parameters and
  try-with-resources. One connection is opened per operation (created by
  `ConnectionFactory`); there is no connection pool and no transactions yet.
- The database also enforces the rules: foreign keys, `CHECK` constraints and
  a partial unique index that allows only one active loan per book.

## Database setup

1. Create a PostgreSQL database named `library` (UTF-8 encoding).
2. Run the schema script `src/main/resources/schema.sql` (creates the tables
   `books`, `members` and `loans`).
3. Copy `src/main/resources/database.properties.example` to
   `src/main/resources/database.properties` and fill in your values:

   ```
   db.url=jdbc:postgresql://localhost:5432/library
   db.username=your_user
   db.password=your_password
   ```

`database.properties` contains credentials and is ignored by Git. Only the
`.example` template is committed.

## Running the application

1. Open the project in IntelliJ IDEA (JDK 21).
2. Make sure the database is set up as described above.
3. Run the `Main` class.
4. Use the numbered menu in the console.

Optional sample data can be loaded with `DemoData` (see `Main`).

## Tests

### Unit tests (no database needed)

Written with JUnit 5 and run by Maven Surefire. They cover:

- `Loan`, `Book`, `Member`: construction, validation, `isActive`, `isOverdue`,
  `overdueDays`, `makeReturn`, equality
- `InMemoryBookRepository`, `InMemoryMemberRepository`,
  `InMemoryLoanRepository`: saving, searching, filtering active loans,
  `update`, unmodifiable results
- `LibraryService`: registration, search, availability, borrowing (loan limit,
  returned loans, unavailable books), returning, reports, late fees (limits,
  returned and active loans) and the total fees of a member, error cases

Tests use fresh in-memory repositories for every test and fixed dates, so
they are deterministic.

```
mvn test
```

### Integration tests (need a test database)

Classes named `*IT` test the JDBC repositories against a real PostgreSQL
database and are run by Maven Failsafe. They cover saving and reading back
all fields (including dates, `NULL` return dates and Polish characters),
ordering, filtering of active loans, `update`, and the database constraints
(duplicate keys, foreign keys, one active loan per book).

Setup:

1. Create a separate database named `library_test` (UTF-8) and run
   `schema.sql` in it.
2. Copy `src/test/resources/database-test.properties.example` to
   `src/test/resources/database-test.properties` and fill in your values.

The test helper `TestDatabase` refuses to run unless the database name ends
with `_test`, and it clears all tables before every test, so the integration
tests can never touch the main `library` database.

Run unit and integration tests together:

```
mvn verify
```

Both commands require JDK 21.

## Version 0.6: book copies (in progress)

This section describes the planned change. The sections above describe the
current state (v0.5) and will be updated when v0.6 is finished.

A title can have several physical copies, and each copy is borrowed separately.

Planned rules:

- A book (identified by ISBN) describes a title. A copy describes one physical
  item of that title.
- Each copy has its own id made of the ISBN and a number, for example `111-1`,
  `111-2`. The application assigns the numbers.
- A book is created with at least one copy. More copies can be added later.
- A loan refers to a copy, not to a book.
- A book is available when at least one of its copies has no active loan.
  Borrowing picks the first free copy automatically.
- A copy can have at most one active loan.
- A book can have several active loans at the same time (one per copy).
- A member can borrow several copies of the same title; the limit of 5 active
  loans still applies to all loans together.
- A book is returned by the copy id.
- Late fees and the loan period do not change.

Planned changes:

- New model class `BookCopy` and exception `CopyNotFoundException`.
- New `CopyRepository` (in-memory and JDBC); `LoanRepository` finds an active
  loan by copy id instead of ISBN.
- New table `book_copies`. In `loans`, the column `copy_id` replaces `isbn`,
  and the partial unique index applies to `copy_id`.
- Existing data is migrated: every existing book gets one copy (`<isbn>-1`) and
  every existing loan points to it.
- Console menu: adding a book asks for the number of copies, listings show free
  and total copies, returning asks for the copy id, plus new options for adding
  copies and showing the copies of a book.

Known limitation: adding a book with several copies and borrowing the last copy
by two users at once need transactions, which are planned for a later version.

## Roadmap

- [x] v0.1 - console application with in-memory storage, manual test scenarios
- [x] v0.2 - unit tests with JUnit 5
- [x] v0.3 - PostgreSQL persistence with JDBC
- [x] v0.4 - integration tests for the JDBC repositories
- [x] v0.5 - late fees
- [ ] v0.6 - book copies (in progress)
- [ ] v0.7 - JDBC transactions
- [ ] v0.8 - streams in search and reports
- [ ] v0.9 - copy status, withdrawing and removing copies
- [ ] v0.10 - reservations
- [ ] v0.11 - stored late fees and payments
- [ ] v0.12 - roles (librarian and reader)
- [ ] Later: Spring Boot, logging, additional test libraries
