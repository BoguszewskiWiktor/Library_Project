package com.library.service;

import com.library.exception.*;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Loan;
import com.library.model.Member;
import com.library.repository.*;
import com.library.repository.inMemory.InMemoryBookRepository;
import com.library.repository.inMemory.InMemoryCopyRepository;
import com.library.repository.inMemory.InMemoryLoanRepository;
import com.library.repository.inMemory.InMemoryMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class LibraryServiceTest {

    private BookRepository bookRepository;
    private MemberRepository memberRepository;
    private LoanRepository loanRepository;
    private CopyRepository copyRepository;
    private LibraryService libraryService;

    private static final LocalDate LOAN_DATE = LocalDate.of(2000, 1, 10);
    private static final LocalDate DUE_DATE = LocalDate.of(2000, 1, 24);
    private static final LocalDate RETURN_DATE = LocalDate.of(2000, 1, 22);


    private final Book book1 =
            new Book("111", "Harry Potter", "J.K. Rowling", 1999);
    private final Book book2 =
            new Book("222", "Harry Potter 2", "J.K. Rowling", 2001);
    private final Book book3 =
            new Book("333", "Lalka", "Bolesław Prus", 1975);
    private final Book book4 =
            new Book("444", "Lalka 2", "Bolesław Prus", 1976);
    private final Book book5 =
            new Book("555", "Lalka 3", "Bolesław Prus", 1977);
    private final Book book6 =
            new Book("666", "Lalka 4", "Bolesław Prus", 1978);

    private final Member member1 =
            new Member("A-1", "Jan", "Kowalski", "kowalski@gmail.com");
    private final Member member2 =
            new Member("A-2", "Adam", "Nowak", "nowak@gmail.com");

    private Loan returnedLoan(String copyId, String memberId) {
        Loan loan = new Loan(copyId, memberId, LOAN_DATE, DUE_DATE);
        loan.makeReturn(RETURN_DATE);
        return loan;
    }

    private void saveBookWithCopies(Book book, int copies) {
        bookRepository.save(book);
        for (int i = 1; i <= copies; i++) {
            copyRepository.save(new BookCopy(book.isbn() + "-" + i, book.isbn()));
        }
    }

    @BeforeEach
    public void setUp() {
        bookRepository = new InMemoryBookRepository();
        memberRepository = new InMemoryMemberRepository();
        loanRepository = new InMemoryLoanRepository();
        copyRepository = new InMemoryCopyRepository();
        libraryService = new LibraryService(bookRepository, loanRepository, memberRepository, copyRepository);
    }

    @Test
    void addBook_whenBookIsNew_savesBook() {
        libraryService.addBook(book1, 1);

        assertEquals(Optional.of(book1), bookRepository.findByIsbn("111"));
    }

    @Test
    void addBook_whenOneCopyGiven_createsSingleCopy() {
        libraryService.addBook(book1, 1);

        assertEquals(Optional.of(book1), bookRepository.findByIsbn("111"));
        assertEquals(List.of(new BookCopy("111-1", "111")), libraryService.getCopiesForBook("111"));
    }

    @Test
    void addBook_whenIsbnAlreadyExists_throwsBookAlreadyExistsException() {
        bookRepository.save(book1);

        assertThrows(BookAlreadyExistsException.class, () -> libraryService.addBook(book1, 1));
    }

    @Test
    void addBook_whenIsbnAlreadyExists_doesNotCreateCopies() {
        saveBookWithCopies(book1, 1);

        assertThrows(BookAlreadyExistsException.class, () -> libraryService.addBook(book1, 3));
        assertEquals(List.of(new BookCopy("111-1", "111")), libraryService.getCopiesForBook("111"));
    }

    @Test
    void addBook_whenBookIsNull_throwsNullPointerException() {
        assertThrows(NullPointerException.class, () -> libraryService.addBook(null, 1));
    }

    @Test
    void addBook_whenCopiesGiven_createsCopiesWithNumberedIds() {
        libraryService.addBook(book1, 3);

        assertEquals(List.of(new BookCopy("111-1", "111"),
                        new BookCopy("111-2", "111"),
                        new BookCopy("111-3", "111")),
                libraryService.getCopiesForBook("111"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void addBook_whenCopiesLessThanOne_throwsIllegalArgumentException(int copies) {
        assertThrows(IllegalArgumentException.class, () -> libraryService.addBook(book1, copies));
    }

    @Test
    void addBook_whenCopiesLessThanOne_doesNotSaveTheBook() {
        assertThrows(IllegalArgumentException.class, () -> libraryService.addBook(book1, 0));

        assertEquals(Optional.empty(), bookRepository.findByIsbn("111"));
    }

    @Test
    void addCopies_whenBookHasCopies_continuesNumbering() {
        saveBookWithCopies(book1, 3);
        libraryService.addCopies("111", 2);

        assertEquals(List.of(new BookCopy("111-1", "111"),
                        new BookCopy("111-2", "111"),
                        new BookCopy("111-3", "111"),
                        new BookCopy("111-4", "111"),
                        new BookCopy("111-5", "111")),
                libraryService.getCopiesForBook("111"));
    }

    @Test
    void addCopies_whenCountGiven_returnsCreatedCopies() {
        saveBookWithCopies(book1, 3);

        assertEquals(List.of(new BookCopy("111-4", "111"), new BookCopy("111-5", "111")),
                libraryService.addCopies("111", 2));
    }

    @Test
    void addCopies_whenBookNotFound_throwsBookNotFoundException() {
        assertThrows(BookNotFoundException.class, () -> libraryService.addCopies("999", 2));
        assertEquals(List.of(), copyRepository.findByIsbn("999"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void addCopies_whenCountLessThanOne_throwsIllegalArgumentException(int count) {
        saveBookWithCopies(book1, 1);
        assertThrows(IllegalArgumentException.class, () -> libraryService.addCopies("111", count));
        assertEquals(1, libraryService.getCopiesForBook("111").size());
    }

    @Test
    void addCopies_whenCalledTwice_numbersDoNotRepeat() {
        saveBookWithCopies(book1, 1);
        libraryService.addCopies("111", 1);
        libraryService.addCopies("111", 1);

        assertEquals(List.of(new BookCopy("111-1", "111"),
                        new BookCopy("111-2", "111"),
                        new BookCopy("111-3", "111")),
                libraryService.getCopiesForBook("111"));
    }

    @Test
    void registerMember_whenMemberIsNew_savesMember() {
        libraryService.registerMember(member1);

        assertEquals(Optional.of(member1), memberRepository.findById("A-1"));
    }

    @Test
    void registerMember_whenIdAlreadyExists_throwsMemberAlreadyExistsException() {
        memberRepository.save(member1);

        assertThrows(MemberAlreadyExistsException.class, () -> libraryService.registerMember(member1));
    }

    @Test
    void registerMember_whenMemberIsNull_throwsNullPointerException() {
        assertThrows(NullPointerException.class, () -> libraryService.registerMember(null));
    }

    @Test
    void findBook_whenBookExists_returnsBook() {
        bookRepository.save(book1);

        assertEquals(book1, libraryService.findBook("111"));
    }

    @Test
    void findBook_whenBookNotExists_throwsBookNotFoundException() {
        assertThrows(BookNotFoundException.class, () -> libraryService.findBook("111"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "   ", "\t"})
    void searchBooks_whenPhraseIsBlank_throwsIllegalArgumentException(String phrase) {
        assertThrows(IllegalArgumentException.class, () -> libraryService.searchBooks(phrase));
    }

    @Test
    void searchBooks_whenPhraseHasDifferentCase_findsBook() {
        bookRepository.save(book1);

        assertEquals(List.of(book1), libraryService.searchBooks("HaRrY"));
    }

    @Test
    void searchBooks_whenPhraseHasSurroundingSpaces_findsBook() {
        bookRepository.save(book1);

        assertEquals(List.of(book1), libraryService.searchBooks(" Harry "));
    }

    @Test
    void searchBooks_whenPhraseMatchesAuthor_returnsBook() {
        bookRepository.save(book1);

        assertEquals(List.of(book1), libraryService.searchBooks("J.K"));
    }

    @Test
    void searchBooks_whenNoBookMatches_returnsEmptyList() {
        bookRepository.save(book1);

        assertEquals(List.of(), libraryService.searchBooks("Anna"));
    }

    @Test
    void searchBooks_whenSeveralBooksMatch_returnsOnlyMatchingBooks() {
        bookRepository.save(book1);
        bookRepository.save(book2);
        bookRepository.save(book3);

        assertEquals(List.of(book1, book2), libraryService.searchBooks("Harry"));
    }

    @Test
    void isBookAvailable_whenBookIsAvailable_returnsTrue() {
        saveBookWithCopies(book1, 1);

        assertTrue(libraryService.isBookAvailable("111"));
    }

    @Test
    void isBookAvailable_whenBookIsNotAvailable_returnsFalse() {
        saveBookWithCopies(book1, 1);
        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        loanRepository.save(loan);

        assertFalse(libraryService.isBookAvailable("111"));
    }

    @Test
    void isBookAvailable_whenOneOfTwoCopiesIsBorrowed_returnsTrue() {
        saveBookWithCopies(book1, 2);
        loanRepository.save(new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE));

        assertTrue(libraryService.isBookAvailable("111"));
    }

    @Test
    void isBookAvailable_whenBookNotFound_throwsBookNotFoundException() {
        assertThrows(BookNotFoundException.class, () -> libraryService.isBookAvailable("111"));
    }

    @Test
    void borrowBook_whenValidData_returnsActiveLoanWithDueDateAfter14Days() {
        saveBookWithCopies(book1, 3);
        memberRepository.save(member1);

        Loan loan = libraryService.borrowBook("111", "A-1");

        assertEquals("111-1", loan.getCopyId());
        assertEquals("A-1", loan.getMemberId());
        assertEquals(LocalDate.now(), loan.getLoanDate());
        assertEquals(LocalDate.now().plusDays(14), loan.getDueDate());
        assertEquals(1, libraryService.getActiveLoansForMember("A-1").size());
    }

    @Test
    void borrowBook_whenBookIsUnknown_throwsBookNotFoundException() {
        saveBookWithCopies(book1, 1);

        assertThrows(BookNotFoundException.class, () -> libraryService.borrowBook("222", "A-1"));
    }

    @Test
    void borrowBook_whenMemberIsUnknown_throwsMemberNotFoundException() {
        saveBookWithCopies(book1, 1);

        assertThrows(MemberNotFoundException.class, () -> libraryService.borrowBook("111", "A-2"));
    }

    @Test
    void borrowBook_whenAllCopiesAreBorrowed_throwsBookNotAvailableException() {
        saveBookWithCopies(book1, 1);
        memberRepository.save(member1);
        loanRepository.save(new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE));

        assertThrows(BookNotAvailableException.class, () -> libraryService.borrowBook("111", "A-1"));
    }

    @Test
    void borrowBook_whenMemberHasReachedLoanLimit_throwsLoanLimitExceededException() {
        saveBookWithCopies(book1, 2);
        saveBookWithCopies(book2, 2);
        saveBookWithCopies(book3, 2);
        saveBookWithCopies(book4, 2);
        saveBookWithCopies(book5, 2);
        saveBookWithCopies(book6, 2);
        memberRepository.save(member1);

        loanRepository.save(new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE));
        loanRepository.save(new Loan("222-1", "A-1", LOAN_DATE, DUE_DATE));
        loanRepository.save(new Loan("333-1", "A-1", LOAN_DATE, DUE_DATE));
        loanRepository.save(new Loan("444-1", "A-1", LOAN_DATE, DUE_DATE));
        loanRepository.save(new Loan("555-1", "A-1", LOAN_DATE, DUE_DATE));

        assertThrows(LoanLimitExceededException.class, () -> libraryService.borrowBook("666", "A-1"));
    }

    @Test
    void borrowBook_whenMemberHoldsFiveCopiesOfSameBook_throwsLoanLimitExceededException() {
        saveBookWithCopies(book1, 6);
        memberRepository.save(member1);

        loanRepository.save(new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE));
        loanRepository.save(new Loan("111-2", "A-1", LOAN_DATE, DUE_DATE));
        loanRepository.save(new Loan("111-3", "A-1", LOAN_DATE, DUE_DATE));
        loanRepository.save(new Loan("111-4", "A-1", LOAN_DATE, DUE_DATE));
        loanRepository.save(new Loan("111-5", "A-1", LOAN_DATE, DUE_DATE));

        assertThrows(LoanLimitExceededException.class, () -> libraryService.borrowBook("111", "A-1"));
    }

    @Test
    void borrowBook_whenMemberHasFourActiveLoans_allowsFifthLoan() {
        saveBookWithCopies(book1, 2);
        saveBookWithCopies(book2, 2);
        saveBookWithCopies(book3, 2);
        saveBookWithCopies(book4, 2);
        saveBookWithCopies(book5, 2);
        memberRepository.save(member1);

        loanRepository.save(new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE));
        loanRepository.save(new Loan("222-1", "A-1", LOAN_DATE, DUE_DATE));
        loanRepository.save(new Loan("333-1", "A-1", LOAN_DATE, DUE_DATE));
        loanRepository.save(new Loan("444-1", "A-1", LOAN_DATE, DUE_DATE));

        Loan loan = libraryService.borrowBook("555", "A-1");

        assertEquals("555-1", loan.getCopyId());
        assertEquals("A-1", loan.getMemberId());
        assertEquals(5, libraryService.getActiveLoansForMember("A-1").size());
    }

    @Test
    void borrowBook_whenMemberHasOnlyReturnedLoans_doesNotCountThemToLimit() {
        saveBookWithCopies(book1, 2);
        saveBookWithCopies(book2, 2);
        saveBookWithCopies(book3, 2);
        saveBookWithCopies(book4, 2);
        saveBookWithCopies(book5, 2);
        saveBookWithCopies(book6, 2);
        memberRepository.save(member2);

        loanRepository.save(returnedLoan("111-1", "A-2"));
        loanRepository.save(returnedLoan("222-1", "A-2"));
        loanRepository.save(returnedLoan("333-1", "A-2"));
        loanRepository.save(returnedLoan("444-1", "A-2"));
        loanRepository.save(returnedLoan("555-1", "A-2"));

        Loan loan = libraryService.borrowBook("666", "A-2");

        assertEquals("666-1", loan.getCopyId());
        assertEquals("A-2", loan.getMemberId());
        assertEquals(1, libraryService.getActiveLoansForMember("A-2").size());
    }

    @Test
    void borrowBook_whenCopyWasPreviouslyReturned_assignsItAgain() {
        saveBookWithCopies(book1, 2);
        memberRepository.save(member1);

        loanRepository.save(returnedLoan("111-1", "A-1"));

        Loan loan = libraryService.borrowBook("111", "A-1");

        assertEquals("111-1", loan.getCopyId());
        assertEquals("A-1", loan.getMemberId());
        assertEquals(1, libraryService.getActiveLoansForMember("A-1").size());
        assertEquals(2, libraryService.getLoanHistoryForMember("A-1").size());
    }

    @Test
    void borrowBook_whenFirstCopyIsBorrowed_assignsNextFreeCopy() {
        saveBookWithCopies(book1, 2);
        memberRepository.save(member1);
        memberRepository.save(member2);

        libraryService.borrowBook("111", "A-1");
        Loan loan = libraryService.borrowBook("111", "A-2");

        assertEquals("111-2", loan.getCopyId());
        assertEquals("A-2", loan.getMemberId());
        assertEquals(1, libraryService.getActiveLoansForMember("A-2").size());
        assertEquals("111-2", libraryService.getActiveLoansForMember("A-2").getFirst().getCopyId());
    }

    @Test
    void borrowBook_whenMemberBorrowsTwoCopiesOfSameBook_allowsIt() {
        saveBookWithCopies(book1, 2);
        memberRepository.save(member1);

        Loan loan1 = libraryService.borrowBook("111", "A-1");
        Loan loan2 = libraryService.borrowBook("111", "A-1");

        assertEquals("111-1", loan1.getCopyId());
        assertEquals("111-2", loan2.getCopyId());
        assertEquals(List.of(loan1, loan2), libraryService.getActiveLoansForMember("A-1"));
    }

    @Test
    void returnBook_whenCopyIsUnknown_throwsCopyNotFoundException() {
        saveBookWithCopies(book1, 2);
        memberRepository.save(member1);
        loanRepository.save(new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE));

        assertThrows(CopyNotFoundException.class, () -> libraryService.returnBook("111-3"));
    }

    @Test
    void returnBook_whenCopyIsNotBorrowed_throwsLoanNotFoundException() {
        saveBookWithCopies(book1, 2);
        saveBookWithCopies(book2, 2);
        memberRepository.save(member1);
        loanRepository.save(new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE));

        assertThrows(LoanNotFoundException.class, () -> libraryService.returnBook("222-1"));
    }

    @Test
    void returnBook_whenCopyIsBorrowed_setsReturnDateAndKeepsSingleLoan() {
        saveBookWithCopies(book1, 1);
        memberRepository.save(member1);
        loanRepository.save(new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE));

        Loan returned = libraryService.returnBook("111-1");

        assertEquals("111-1", returned.getCopyId());
        assertEquals(LocalDate.now(), returned.getReturnDate());
        assertEquals(1, libraryService.getLoanHistoryForMember("A-1").size());
        assertTrue(libraryService.isBookAvailable("111"));
    }

    @Test
    void returnBook_whenCopyIsReturned_throwsLoanNotFoundException() {
        saveBookWithCopies(book1, 1);
        memberRepository.save(member1);

        loanRepository.save(returnedLoan("111-1", "A-1"));

        assertThrows(LoanNotFoundException.class, () -> libraryService.returnBook("111-1"));
    }

    @Test
    void returnBook_whenOneOfTwoCopiesIsReturned_freesOnlyThatCopy() {
        saveBookWithCopies(book1, 2);
        memberRepository.save(member1);
        memberRepository.save(member2);

        loanRepository.save(new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE));
        loanRepository.save(new Loan("111-2", "A-2", LOAN_DATE, DUE_DATE));
        libraryService.returnBook("111-1");

        assertEquals(1, libraryService.getAvailableCopiesCount("111"));
        assertEquals(List.of(new Loan("111-2", "A-2", LOAN_DATE, DUE_DATE)),
                libraryService.getActiveLoansForMember("A-2"));
        assertEquals(List.of(), libraryService.getActiveLoansForMember("A-1"));
    }

    @Test
    void getActiveLoansForMember_whenMemberHasActiveAndReturnedLoans_returnsOnlyActive() {
        saveBookWithCopies(book1, 1);
        saveBookWithCopies(book2, 1);
        saveBookWithCopies(book3, 1);
        memberRepository.save(member1);

        Loan loan1 = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        Loan loan2 = new Loan("333-1", "A-1", LOAN_DATE, DUE_DATE);
        loanRepository.save(loan1);
        loanRepository.save(loan2);
        loanRepository.save(returnedLoan("222-1", "A-1"));

        List<Loan> activeLoansForMember = libraryService.getActiveLoansForMember("A-1");

        assertEquals(List.of(loan1, loan2), activeLoansForMember);
    }

    @Test
    void getActiveLoansForMember_whenMemberHasNoLoans_returnsEmptyList() {
        memberRepository.save(member1);

        assertEquals(List.of(), libraryService.getActiveLoansForMember("A-1"));
    }

    @Test
    void getActiveLoansForMember_whenMemberUnknown_throwsMemberNotFoundException() {
        assertThrows(MemberNotFoundException.class, () -> libraryService.getActiveLoansForMember("111"));
    }

    @Test
    void getLoanHistoryForMember_whenMemberHasActiveAndReturnedLoans_returnsAllHisLoans() {
        saveBookWithCopies(book1, 1);
        saveBookWithCopies(book2, 1);
        memberRepository.save(member1);

        Loan loan1 = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        Loan loan2 = new Loan("222-1", "A-1", LOAN_DATE, DUE_DATE);
        loanRepository.save(loan1);
        loanRepository.save(loan2);

        Loan returnedLoan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        returnedLoan.makeReturn(DUE_DATE.plusDays(10));
        loanRepository.save(returnedLoan);

        List<Loan> loanHistoryForMember = libraryService.getLoanHistoryForMember("A-1");

        assertEquals(List.of(loan1, loan2, returnedLoan), loanHistoryForMember);
    }

    @Test
    void getLoanHistoryForMember_whenMemberHasNoLoans_returnsEmptyList() {
        memberRepository.save(member1);

        assertEquals(List.of(), libraryService.getLoanHistoryForMember("A-1"));
    }

    @Test
    void getLoanHistoryForMember_whenMemberUnknown_throwsMemberNotFoundException() {
        assertThrows(MemberNotFoundException.class, () -> libraryService.getLoanHistoryForMember("111"));
    }

    @Test
    void getOverdueLoans_whenActiveLoanIsPastDueDate_returnsAllOfThem() {
        saveBookWithCopies(book1, 1);
        saveBookWithCopies(book2, 1);
        memberRepository.save(member1);

        Loan loan1 = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        Loan loan2 = new Loan("222-1", "A-1", LOAN_DATE, DUE_DATE);

        loanRepository.save(loan1);
        loanRepository.save(loan2);

        assertEquals(List.of(loan1, loan2), libraryService.getOverdueLoans());
    }

    @Test
    void getOverdueLoans_whenLoanIsNotYetDue_returnsEmptyList() {
        saveBookWithCopies(book1, 1);
        memberRepository.save(member1);

        loanRepository.save(new Loan(
                "111-1",
                "A-1",
                LocalDate.of(2999, 1, 1),
                LocalDate.of(2999, 1, 15)
        ));

        assertEquals(List.of(), libraryService.getOverdueLoans());
    }

    @Test
    void getOverdueLoans_whenOverdueLoanWasReturned_isNotIncluded() {
        saveBookWithCopies(book1, 1);
        memberRepository.save(member1);

        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        loan.makeReturn(DUE_DATE.plusDays(10));
        loanRepository.save(loan);

        assertEquals(0, libraryService.getOverdueLoans().size());
    }

    @Test
    void getOverdueLoans_whenNoLoans_returnsEmptyList() {
        assertEquals(0, libraryService.getOverdueLoans().size());
    }

    @Test
    void getAllBooks_whenNoBooks_returnsEmptyList() {
        assertEquals(List.of(), libraryService.getAllBooks());
    }

    @Test
    void getAllBooks_whenBooksSaved_returnsAllOfThem() {
        bookRepository.save(book1);
        bookRepository.save(book2);
        bookRepository.save(book3);
        bookRepository.save(book4);
        bookRepository.save(book5);
        bookRepository.save(book6);

        assertEquals(List.of(book1, book2, book3, book4, book5, book6), libraryService.getAllBooks());
    }

    @Test
    void getAllMembers_whenNoMembers_returnsEmptyList() {
        assertEquals(List.of(), libraryService.getAllMembers());
    }

    @Test
    void getAllMembers_whenMembersSaved_returnsAllOfThem() {
        memberRepository.save(member1);
        memberRepository.save(member2);

        assertEquals(List.of(member1, member2), libraryService.getAllMembers());
    }

    @Test
    void getOverdueFee_whenLoanNotOverdue_returnsZero() {
        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        LocalDate date = DUE_DATE.minusDays(2);
        BigDecimal fee = libraryService.getOverdueFee(loan, date);

        assertEquals(new BigDecimal("0.00"), fee);
    }

    @Test
    void getOverdueFee_whenOneDayOverdue_returnsDailyFee() {
        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        LocalDate date = DUE_DATE.plusDays(1);
        BigDecimal fee = libraryService.getOverdueFee(loan, date);

        assertEquals(new BigDecimal("0.50"), fee);
    }

    @Test
    void getOverdueFee_whenSeveralDaysOverdue_returnsDaysTimesDailyFee() {
        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        LocalDate date = DUE_DATE.plusDays(10);
        BigDecimal fee = libraryService.getOverdueFee(loan, date);

        assertEquals(new BigDecimal("5.00"), fee);
    }

    @Test
    void getOverdueFee_when49DaysOverdue_returnsBelowLimit() {
        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        LocalDate date = DUE_DATE.plusDays(49);
        BigDecimal fee = libraryService.getOverdueFee(loan, date);

        assertEquals(new BigDecimal("24.50"), fee);
    }

    @Test
    void getOverdueFee_when50DaysOverdue_returnsMaxFee() {
        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        LocalDate date = DUE_DATE.plusDays(50);
        BigDecimal fee = libraryService.getOverdueFee(loan, date);

        assertEquals(new BigDecimal("25.00"), fee);
    }

    @Test
    void getOverdueFee_when51DaysOverdue_returnsMaxFee() {
        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        LocalDate date = DUE_DATE.plusDays(51);
        BigDecimal fee = libraryService.getOverdueFee(loan, date);

        assertEquals(new BigDecimal("25.00"), fee);
    }

    @Test
    void getOverdueFee_whenFarOverdue_returnsMaxFee() {
        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        LocalDate date = DUE_DATE.plusDays(100);
        BigDecimal fee = libraryService.getOverdueFee(loan, date);

        assertEquals(new BigDecimal("25.00"), fee);
    }

    @Test
    void getOverdueFee_whenReturnedLate_returnsFeeUpToReturnDate() {
        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        LocalDate returnDate = DUE_DATE.plusDays(3);
        loan.makeReturn(returnDate);
        BigDecimal fee = libraryService.getOverdueFee(loan, returnDate.plusDays(30));

        assertEquals(new BigDecimal("1.50"), fee);
    }

    @Test
    void getOverdueFee_whenReturnedLate_doesNotDependOnGivenDate() {
        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        LocalDate returnDate = DUE_DATE.plusDays(3);
        loan.makeReturn(returnDate);
        BigDecimal fee = libraryService.getOverdueFee(loan, DUE_DATE.plusDays(20));

        assertEquals(new BigDecimal("1.50"), fee);
    }

    @Test
    void getOverdueFee_whenReturnedOnTime_returnsZero() {
        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        LocalDate returnDate = DUE_DATE.minusDays(3);
        loan.makeReturn(returnDate);
        BigDecimal fee = libraryService.getOverdueFee(loan, DUE_DATE.plusDays(10));

        assertEquals(new BigDecimal("0.00"), fee);
    }

    @Test
    void getOverdueFee_whenReturnedOnDueDate_returnsZero() {
        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        loan.makeReturn(DUE_DATE);
        BigDecimal fee = libraryService.getOverdueFee(loan, DUE_DATE.plusDays(10));

        assertEquals(new BigDecimal("0.00"), fee);
    }

    @Test
    void getOverdueFee_whenLoanIsNull_throwsNullPointerException() {
        assertThrows(NullPointerException.class, () -> libraryService.getOverdueFee(null, DUE_DATE));
    }

    @Test
    void getTotalOverdueFees_whenMemberHasNoLoans_returnsZero() {
        memberRepository.save(member1);

        BigDecimal total = libraryService.getTotalOverdueFees(member1.id());

        assertEquals(new BigDecimal("0.00"), total);
    }

    @Test
    void getTotalOverdueFees_whenNoLoanIsOverdue_returnsZero() {
        saveBookWithCopies(book1, 1);
        memberRepository.save(member1);

        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        loan.makeReturn(DUE_DATE.minusDays(5));
        loanRepository.save(loan);

        BigDecimal total = libraryService.getTotalOverdueFees(member1.id());

        assertEquals(new BigDecimal("0.00"), total);
    }

    @Test
    void getTotalOverdueFees_whenSeveralLoansReturnedLate_returnsSumOfFees() {
        saveBookWithCopies(book1, 1);
        saveBookWithCopies(book2, 1);
        memberRepository.save(member1);

        Loan loan1 = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        Loan loan2 = new Loan("222-1", "A-1", LOAN_DATE, DUE_DATE);

        loan1.makeReturn(DUE_DATE.plusDays(5));
        loan2.makeReturn(DUE_DATE.plusDays(10));

        loanRepository.save(loan1);
        loanRepository.save(loan2);

        assertEquals(new BigDecimal("7.50"), libraryService.getTotalOverdueFees(member1.id()));
    }

    @Test
    void getTotalOverdueFees_whenLoanExceedsLimit_countsOnlyMaxFeeForThatLoan() {
        saveBookWithCopies(book1, 1);
        memberRepository.save(member1);

        loanRepository.save(new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE));

        assertEquals(new BigDecimal("25.00"), libraryService.getTotalOverdueFees(member1.id()));
    }

    @Test
    void getTotalOverdueFees_whenMixedLoans_returnsCorrectSum() {
        saveBookWithCopies(book1, 1);
        saveBookWithCopies(book2, 1);
        saveBookWithCopies(book3, 1);
        memberRepository.save(member1);

        Loan loan1 = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        Loan loan2 = new Loan("222-1", "A-1", LOAN_DATE, DUE_DATE);
        Loan loan3 = new Loan("333-1", "A-1", LOAN_DATE, DUE_DATE);

        loan1.makeReturn(DUE_DATE.plusDays(10));
        loan2.makeReturn(DUE_DATE.minusDays(5));
        loanRepository.save(loan1);
        loanRepository.save(loan2);
        loanRepository.save(loan3);

        assertEquals(new BigDecimal("30.00"), libraryService.getTotalOverdueFees(member1.id()));
    }

    @Test
    void getTotalOverdueFees_whenOtherMemberHasFees_doesNotCountThem() {
        saveBookWithCopies(book1, 1);
        saveBookWithCopies(book2, 1);
        saveBookWithCopies(book3, 1);
        memberRepository.save(member1);
        memberRepository.save(member2);

        Loan loan1 = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        Loan loan2 = new Loan("222-1", "A-2", LOAN_DATE, DUE_DATE);
        Loan loan3 = new Loan("333-1", "A-2", LOAN_DATE, DUE_DATE);

        loan1.makeReturn(DUE_DATE.minusDays(2));
        loan2.makeReturn(DUE_DATE.plusDays(5));
        loanRepository.save(loan1);
        loanRepository.save(loan2);
        loanRepository.save(loan3);

        assertEquals(new BigDecimal("0.00"), libraryService.getTotalOverdueFees(member1.id()));
        assertEquals(new BigDecimal("27.50"), libraryService.getTotalOverdueFees(member2.id()));
    }

    @Test
    void getTotalOverdueFees_whenMemberUnknown_throwsMemberNotFoundException() {
        assertThrows(MemberNotFoundException.class, () -> libraryService.getTotalOverdueFees(member1.id()));
    }

    @Test
    void findCopy_whenCopyFound_returnsCopy() {
        saveBookWithCopies(book1, 1);

        assertEquals(new BookCopy("111-1", "111"), libraryService.findCopy("111-1"));
    }

    @Test
    void findCopy_whenCopyNotFound_throwsCopyNotFoundException() {
        saveBookWithCopies(book1, 1);

        assertThrows(CopyNotFoundException.class, () -> libraryService.findCopy("111-2"));
    }

    @Test
    void findBookByCopyId_whenCopyFound_returnsBookOfThatCopy() {
        saveBookWithCopies(book1, 2);
        saveBookWithCopies(book2, 3);

        assertEquals(book1, libraryService.findBookByCopyId("111-1"));
        assertEquals(book2, libraryService.findBookByCopyId("222-3"));
    }

    @Test
    void findBookByCopyId_whenCopyNotFound_throwsCopyNotFoundException() {
        saveBookWithCopies(book3, 5);

        assertThrows(CopyNotFoundException.class, () -> libraryService.findBookByCopyId("333-7"));
    }

    @Test
    void findBookByCopyId_whenBookNotFound_throwsBookNotFoundException() {
        copyRepository.save(new BookCopy("999-1", "999"));

        assertThrows(BookNotFoundException.class, () -> libraryService.findBookByCopyId("999-1"));
    }

    @Test
    void getCopiesForBook_whenBookFound_returnsAllCopies() {
        saveBookWithCopies(book1, 2);
        saveBookWithCopies(book2, 3);

        assertEquals(List.of(new BookCopy("111-1", "111"), new BookCopy("111-2", "111")),
                libraryService.getCopiesForBook("111"));
    }

    @Test
    void getCopiesForBook_whenBookNotFound_throwsBookNotFoundException() {
        saveBookWithCopies(book1, 2);

        assertThrows(BookNotFoundException.class, () -> libraryService.getCopiesForBook("999"));
    }

    @Test
    void getAvailableCopiesCount_whenNoCopyIsBorrowed_returnsAllCopies() {
        saveBookWithCopies(book1, 2);

        assertEquals(2, libraryService.getAvailableCopiesCount("111"));
    }

    @Test
    void getAvailableCopiesCount_whenSomeCopiesAreBorrowed_returnsOnlyFreeOnes() {
        saveBookWithCopies(book1, 3);
        saveBookWithCopies(book2, 3);
        Loan loan1 = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        Loan loan2 = new Loan("222-1", "A-1", LOAN_DATE, DUE_DATE);
        loanRepository.save(loan1);
        loanRepository.save(loan2);

        assertEquals(2, libraryService.getAvailableCopiesCount("111"));
    }

    @Test
    void getAvailableCopiesCount_whenAllCopiesAreBorrowed_returnsZero() {
        saveBookWithCopies(book1, 2);
        Loan loan1 = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        Loan loan2 = new Loan("111-2", "A-2", LOAN_DATE, DUE_DATE);
        loanRepository.save(loan1);
        loanRepository.save(loan2);

        assertEquals(0, libraryService.getAvailableCopiesCount("111"));
    }

    @Test
    void getAvailableCopiesCount_whenCopyIsReturned_countsItAsFree() {
        saveBookWithCopies(book1, 2);
        Loan loan1 = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        loan1.makeReturn(DUE_DATE.minusDays(2));
        loanRepository.save(loan1);

        assertEquals(2, libraryService.getAvailableCopiesCount("111"));
    }

    @Test
    void getAvailableCopiesCount_whenBookNotFound_throwsBookNotFoundException() {
        assertThrows(BookNotFoundException.class, () -> libraryService.getAvailableCopiesCount("999"));
    }

    @Test
    void isCopyAvailable_whenCopyIsFree_returnsTrue() {
        saveBookWithCopies(book1, 1);

        assertTrue(libraryService.isCopyAvailable("111-1"));
    }

    @Test
    void isCopyAvailable_whenCopyIsBorrowed_returnsFalse() {
        saveBookWithCopies(book1, 1);
        loanRepository.save(new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE));

        assertFalse(libraryService.isCopyAvailable("111-1"));
    }

    @Test
    void isCopyAvailable_whenOtherCopyOfSameBookIsBorrowed_returnsTrue() {
        saveBookWithCopies(book1, 2);
        loanRepository.save(new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE));

        assertTrue(libraryService.isCopyAvailable("111-2"));
    }

    @Test
    void isCopyAvailable_whenCopyIsReturned_returnsTrue() {
        saveBookWithCopies(book1, 1);
        Loan loan = new Loan("111-1", "A-1", LOAN_DATE, DUE_DATE);
        loan.makeReturn(DUE_DATE.minusDays(2));
        loanRepository.save(loan);

        assertTrue(libraryService.isCopyAvailable("111-1"));
    }

    @Test
    void isCopyAvailable_whenCopyNotFound_throwsCopyNotFoundException() {
        saveBookWithCopies(book1, 1);

        assertThrows(CopyNotFoundException.class, () -> libraryService.isCopyAvailable("111-2"));
    }
}