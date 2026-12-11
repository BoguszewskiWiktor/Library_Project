package com.library.ui;

import com.library.exception.LibraryException;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Loan;
import com.library.model.Member;
import com.library.service.LibraryService;

import java.math.BigDecimal;
import java.util.List;
import java.util.StringJoiner;

public class ConsoleUI {

    private final LibraryService libraryService;
    private final ConsoleInput consoleInput;

    public ConsoleUI(LibraryService libraryService, ConsoleInput consoleInput) {
        this.libraryService = libraryService;
        this.consoleInput = consoleInput;
    }

    public void run() {
        boolean running = true;

        while (running) {
            printMenu();
            int choice = consoleInput.readInteger("Please enter your choice: ");

            try {
                switch (choice) {
                    case 1 -> System.out.println(addBook());
                    case 2 -> listAllBooks();
                    case 3 -> searchBooks();
                    case 4 -> System.out.println(registerMember());
                    case 5 -> listAllMembers();
                    case 6 -> System.out.println(borrowBook());
                    case 7 -> System.out.println(returnBook());
                    case 8 -> showActiveLoansForMember();
                    case 9 -> showLoanHistoryForMember();
                    case 10 -> showOverdueLoans();
                    case 11 -> System.out.println(addCopies());
                    case 12 -> showCopiesOfABook();
                    case 0 -> running = false;
                    default -> System.out.println("Unknown option. Try again.");
                }
            } catch (LibraryException | IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            }
            System.out.println();
        }
        System.out.println("Goodbye!");
    }

    private void printMenu() {
        System.out.println("1. Add book");
        System.out.println("2. List all books");
        System.out.println("3. Search books");
        System.out.println("4. Register member");
        System.out.println("5. List members");
        System.out.println("6. Borrow book");
        System.out.println("7. Return book");
        System.out.println("8. Show member's active loans");
        System.out.println("9. Show member's loan history");
        System.out.println("10. Show overdue loans");
        System.out.println("11. Add copies");
        System.out.println("12. Show copies of a book");
        System.out.println("0. Exit");
    }

    private String addBook() {
        String isbn = consoleInput.readNonBlankString("Please enter book ISBN: ");
        String title = consoleInput.readNonBlankString("Please enter book title: ");
        String author = consoleInput.readNonBlankString("Please enter book author: ");
        int publicationYear = consoleInput.readInteger("Please enter book publication year: ");
        Book book = new Book(isbn, title, author, publicationYear);

        List<BookCopy> copies = libraryService.addBook(book, 1);
        return "Book added with copy " + copies.getFirst().id();
    }

    private void listAllBooks() {
        displayBooks(libraryService.getAllBooks());
    }

    private void searchBooks() {
        String phrase = consoleInput.readNonBlankString("Please enter phrase: ");
        displayBooks(libraryService.searchBooks(phrase));
    }

    private String registerMember() {
        String id = consoleInput.readNonBlankString("Please enter member ID: ");
        String firstName = consoleInput.readNonBlankString("Please enter member first name: ");
        String lastName = consoleInput.readNonBlankString("Please enter member last name: ");
        String email = consoleInput.readNonBlankString("Please enter member email: ");
        Member member = new Member(id, firstName, lastName, email);

        libraryService.registerMember(member);
        return "Member registered successfully!";
    }

    private void listAllMembers() {
        displayMembers(libraryService.getAllMembers());
    }

    private String borrowBook() {
        String isbn = consoleInput.readNonBlankString("Please enter the book ISBN: ");
        String memberId = consoleInput.readNonBlankString("Please enter the member ID: ");

        Loan loan = libraryService.borrowBook(isbn, memberId);
        Book book = libraryService.findBook(isbn);

        return String.format("%s - %s, borrowed successfully! Due date: %s",
                book.title(), loan.getCopyId(), loan.getDueDate());
    }

    private String returnBook() {
        String copyId = consoleInput.readNonBlankString("Please enter the copy ID (e.g. 111-1): ");
        Loan returned = libraryService.returnBook(copyId);
        String title = libraryService.findBookByCopyId(copyId).title();
        BigDecimal overdueFee = libraryService.getOverdueFee(returned);

        String message = String.format("%s has been returned successfully.",title);
        if (overdueFee.compareTo(BigDecimal.ZERO) > 0) {
            return message += String.format(" Late fee: %s PLN.", overdueFee);
        }
        return message;
    }

    private void showActiveLoansForMember() {
        String memberId = consoleInput.readNonBlankString("Please enter the member ID: ");
        displayLoans(libraryService.getActiveLoansForMember(memberId));
    }

    private void showLoanHistoryForMember() {
        String memberId = consoleInput.readNonBlankString("Please enter your member ID: ");
        displayLoans(libraryService.getLoanHistoryForMember(memberId));

        BigDecimal totalOverdueFees = libraryService.getTotalOverdueFees(memberId);
        if (totalOverdueFees.compareTo(BigDecimal.ZERO) > 0) {
            System.out.printf("Total late fees: %s PLN. %n", totalOverdueFees);
        }
    }

    private void showOverdueLoans() {
        displayLoans(libraryService.getOverdueLoans());
    }

    private String addCopies() {
        String isbn = consoleInput.readNonBlankString("Please enter the book ISBN: ");
        int count = consoleInput.readPositiveInteger("Please enter the number of copies to add: ");

        List<BookCopy> created = libraryService.addCopies(isbn, count);
        if (count == 1) {
            return "Added " + created.size() + " copy: " + formatCopyIds(created);
        } else {
            return "Added " + created.size() + " copies: " + formatCopyIds(created);
        }
    }

    private void showCopiesOfABook() {
        String isbn = consoleInput.readNonBlankString("Please enter the book ISBN: ");
        List<BookCopy> copies = libraryService.getCopiesForBook(isbn);

        if (copies.isEmpty()) {
            System.out.println("No copies found.");
            return;
        }

        System.out.printf("Copies of book %s, ISBN: %s:%n", libraryService.findBook(isbn).title(), isbn);
        for (BookCopy copy : copies) {
            String status = libraryService.isCopyAvailable(copy.id()) ? "free" : "borrowed";
            System.out.printf("%s - %s%n", copy.id(), status);
        }
    }

    private void displayMembers(List<Member> allMembers) {
        if (allMembers.isEmpty()) {
            System.out.println("No members found.");
            return;
        }

        for (Member member : allMembers) {
            System.out.println(formatMember(member));
        }
    }

    private String formatMember(Member member) {
        return String.format("%s %s (ID: %s), %s",
                member.lastName(), member.firstName(), member.id(), member.email());
    }

    private void displayBooks(List<Book> books) {
        if (books.isEmpty()) {
            System.out.println("No books found.");
            return;
        }

        for (Book book : books) {
            System.out.println(formatBook(book));
        }
    }

    private String formatBook(Book book) {
        int available = libraryService.getAvailableCopiesCount(book.isbn());
        int total = libraryService.getCopiesForBook(book.isbn()).size();

        return String.format("%s by %s (%d), ISBN: %s - %d/%d available.",
                book.title(), book.author(), book.publicationYear(), book.isbn(), available, total);
    }

    private void displayLoans(List<Loan> loans) {
        if (loans.isEmpty()) {
            System.out.println("No loans found.");
            return;
        }

        for (Loan loan : loans) {
            System.out.println(formatLoan(loan));
        }
    }

    private String formatLoan(Loan loan) {
        Book book = libraryService.findBookByCopyId(loan.getCopyId());

        String text = String.format("%s (ISBN: %s), Copy ID: %s, MemberID: %s, Loan Date: %s, Due Date: %s",
                book.title(), book.isbn(), loan.getCopyId(),
                loan.getMemberId(), loan.getLoanDate(), loan.getDueDate());

        if (loan.getReturnDate() != null) {
            text += String.format(", Returned: %s", loan.getReturnDate());
        }

        BigDecimal fee = libraryService.getOverdueFee(loan);
        if (fee.compareTo(BigDecimal.ZERO) > 0) {
            text += String.format(", Late fee: %s PLN", fee);
        }
        return text;
    }

    private String formatCopyIds(List<BookCopy> copies) {
        StringJoiner joiner = new StringJoiner(", ");
        for (BookCopy copy : copies) {
            joiner.add(copy.id());
        }
        return joiner.toString();
    }
}