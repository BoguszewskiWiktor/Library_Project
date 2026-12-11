package com.library.service;

import com.library.exception.*;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Loan;
import com.library.model.Member;
import com.library.repository.BookRepository;
import com.library.repository.CopyRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class LibraryService {

    private final BookRepository bookRepository;
    private final LoanRepository loanRepository;
    private final MemberRepository memberRepository;
    private final CopyRepository copyRepository;
    private final int MAX_ACTIVE_LOANS_PER_MEMBER = 5;
    private final int LOAN_PERIOD_DAYS = 14;
    private final BigDecimal DAILY_OVERDUE_FEE = new BigDecimal("0.50");
    private final BigDecimal MAX_OVERDUE_FEE = new BigDecimal("25.00");


    public LibraryService
            (
                    BookRepository bookRepository,
                    LoanRepository loanRepository,
                    MemberRepository memberRepository,
                    CopyRepository copyRepository
            ) {
        this.bookRepository = bookRepository;
        this.loanRepository = loanRepository;
        this.memberRepository = memberRepository;
        this.copyRepository = copyRepository;
    }

    /*
     First, you check whether the objects exist at all, then the state rules (availability), and finally
     the limit rules. This ensures that the user sees the most basic error first,
     and the messages are predictable.
     */

    public List<BookCopy> addBook(Book book, int copies) {
        Objects.requireNonNull(book, "Book must not be null");

        if (copies < 1) {
            throw new IllegalArgumentException("Copies must be at least 1");
        }

        if (bookRepository.existsByIsbn(book.isbn())) {
            throw new BookAlreadyExistsException(book.isbn());
        }

        bookRepository.save(book);
        return createCopies(book.isbn(), 1, copies);
    }

    public List<BookCopy> addCopies(String isbn, int count) {
        requireBookExists(isbn);

        if (count < 1) {
            throw new IllegalArgumentException("Count must be at least 1");
        }

//        numbering assumes copies are never removed.
        int firstNumber = copyRepository.findByIsbn(isbn).size() + 1;
        return createCopies(isbn, firstNumber, count);
    }

    public void registerMember(Member member) {
        Objects.requireNonNull(member, "Member must not be null");

        if (memberRepository.existsById(member.id())) {
            throw new MemberAlreadyExistsException(member.id());
        }

        memberRepository.save(member);
    }

    public Book findBook(String isbn) {
        return bookRepository.findByIsbn(isbn).orElseThrow(() -> new BookNotFoundException(isbn));
    }

    public List<Book> getAllBooks() {
        return bookRepository.findAll();
    }

    public List<Member> getAllMembers() {
        return memberRepository.findAll();
    }

    public List<Book> searchBooks(String phrase) {
        if (phrase == null || phrase.isBlank()) {
            throw new IllegalArgumentException("Phrase must not be null or blank");
        }

        String normalized = phrase.strip().toLowerCase();
        List<Book> result = new ArrayList<>();

            for (Book book : bookRepository.findAll()) {
                if (
                        book.title().toLowerCase().contains(normalized)
                                || book.author().toLowerCase().contains(normalized)
                ) {
                    result.add(book);
                }
            }

        return result;
    }

    public boolean isBookAvailable(String isbn) {
        findBook(isbn);
        return getAvailableCopiesCount(isbn) > 0;
    }

    public Loan borrowBook(String isbn, String memberId) {
        findBook(isbn);                 // throw BookNotFoundException
        requireMemberExists(memberId);     // throw MemberNotFoundException

        if (loanRepository.findActiveByMemberId(memberId).size() >= MAX_ACTIVE_LOANS_PER_MEMBER) {
            throw new LoanLimitExceededException(memberId);
        }

        if (loanRepository.findActiveByCopyId(isbn).isPresent()) {
            throw new BookNotAvailableException(isbn);
        }

        BookCopy copy = findFreeCopy(isbn).orElseThrow(() -> new BookNotAvailableException(isbn));
        LocalDate today = LocalDate.now();
        Loan loan = new Loan(copy.id(), memberId, today, today.plusDays(LOAN_PERIOD_DAYS));
        loanRepository.save(loan);

        return loan;
    }

    public Loan returnBook(String copyId) {
        findCopy(copyId);               // throws CopyNotFoundException when the copy does not exist

        Loan loan = loanRepository.findActiveByCopyId(copyId)
                .orElseThrow(() -> new LoanNotFoundException(copyId));
        loan.makeReturn(LocalDate.now());
        loanRepository.update(loan);
        return loan;
    }

    public List<Loan> getActiveLoansForMember(String memberId) {
        requireMemberExists(memberId);
        return loanRepository.findActiveByMemberId(memberId);
    }

    public List<Loan> getLoanHistoryForMember(String memberId) {
        requireMemberExists(memberId);
        return loanRepository.findAllByMemberId(memberId);
    }

    public List<Loan> getOverdueLoans() {
        List<Loan> overdueLoans = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (Loan loan : loanRepository.findAllActive()) {
            if (loan.isOverdue(today)) {
                overdueLoans.add(loan);
            }
        }
        return List.copyOf(overdueLoans);
    }

    public BigDecimal getOverdueFee(Loan loan, LocalDate today) {
        Objects.requireNonNull(loan, "Loan must not be null");

        int days = loan.overdueDays(today);

        BigDecimal fee = DAILY_OVERDUE_FEE.multiply(BigDecimal.valueOf(days));
        return fee.min(MAX_OVERDUE_FEE);
    }

    public BigDecimal getOverdueFee(Loan loan) {
        return getOverdueFee(loan, LocalDate.now());
    }

    public BigDecimal getTotalOverdueFees(String memberId) {
        List<Loan> memberLoans = getLoanHistoryForMember(memberId);
        LocalDate today = LocalDate.now();
        BigDecimal total = new BigDecimal("0.00");

        for (Loan loan : memberLoans) {
            total = total.add(getOverdueFee(loan, today));
        }

        return total;
    }

    public BookCopy findCopy(String copyId) {
        return copyRepository.findById(copyId).orElseThrow(() -> new CopyNotFoundException(copyId));
    }

    public Book findBookByCopyId(String copyId) {
        return findBook(findCopy(copyId).isbn());
    }

    public List<BookCopy> getCopiesForBook(String isbn) {
        requireBookExists(isbn);
        return copyRepository.findByIsbn(isbn);
    }

    private void requireMemberExists(String memberId) {
        memberRepository.findById(memberId)
                .orElseThrow(() -> new MemberNotFoundException(memberId));
    }

    private void requireBookExists(String isbn) {
        findBook(isbn);
    }

    public int getAvailableCopiesCount(String isbn) {
        requireBookExists(isbn);
        List<BookCopy> copies = copyRepository.findByIsbn(isbn);

        int count = 0;
        for (BookCopy copy : copies) {
            if (isFree(copy)) {
                count++;
            }
        }
        return count;
    }

    public boolean isCopyAvailable(String copyId) {
        return isFree(findCopy(copyId));
    }

    private List<BookCopy> createCopies(String isbn, int firstNumber, int count) {
        List<BookCopy> created = new ArrayList<>();

        for (int number = firstNumber; number < firstNumber + count; number++) {
            BookCopy copy = new BookCopy(isbn + "-" + number, isbn);
            copyRepository.save(copy);
            created.add(copy);
        }

        return List.copyOf(created);
    }

    private Optional<BookCopy> findFreeCopy(String isbn) {
        List<BookCopy> copies = copyRepository.findByIsbn(isbn);

        for (BookCopy copy : copies) {
            if (isFree(copy)) {
                return Optional.of(copy);
            }
        }

        return Optional.empty();
    }

    private boolean isFree(BookCopy copy) {
        return loanRepository.findActiveByCopyId(copy.id()).isEmpty();
    }
}