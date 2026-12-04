package com.library.repository.jdbc;

import com.library.config.ConnectionFactory;
import com.library.exception.LoanNotFoundException;
import com.library.exception.StorageException;
import com.library.model.Loan;
import com.library.repository.LoanRepository;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcLoanRepository implements LoanRepository {

    private final ConnectionFactory connectionFactory;

    public JdbcLoanRepository(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public void save(Loan loan) {
        String query = "INSERT INTO loans (member_id, loan_date, due_date, return_date, copy_id) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, loan.getMemberId());
            statement.setDate(2, Date.valueOf(loan.getLoanDate()));
            statement.setDate(3, Date.valueOf(loan.getDueDate()));
            statement.setString(5, loan.getCopyId());

            LocalDate returnDate = loan.getReturnDate();
            if (returnDate == null) {
                statement.setNull(4, Types.DATE);
            } else {
                statement.setDate(4, Date.valueOf(returnDate));
            }

            statement.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException(
                    "Cannot save loan for copy " + loan.getCopyId() + " and member " + loan.getMemberId(), e);
        }
    }

    @Override
    public void update(Loan loan) {
        String query = "UPDATE loans SET return_date = ? WHERE copy_id = ? AND return_date IS NULL";
        if (loan.getReturnDate() == null) {
            throw new IllegalArgumentException("Loan must have a return date to be updated");
        }

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setDate(1, Date.valueOf(loan.getReturnDate()));
            statement.setString(2, loan.getCopyId());
            int updated = statement.executeUpdate();
            if (updated == 0) {
                throw new LoanNotFoundException("No active loan for copy " + loan.getCopyId());
            }
        } catch (SQLException e) {
            throw new StorageException("Cannot update loan for copy " + loan.getCopyId(), e);
        }
    }

    @Override
    public Optional<Loan> findActiveByCopyId(String copyId) {
        String query = """
                SELECT member_id, loan_date, due_date, return_date, copy_id
                FROM loans
                WHERE copy_id = ? AND return_date IS NULL
                """;
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setString(1, copyId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapLoan(rs));
                }
                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new StorageException("Cannot read loan for copy: " + copyId, e);
        }
    }

    @Override
    public List<Loan> findActiveByMemberId(String memberId) {
        List<Loan> loans = new ArrayList<>();
        String query = """
                SELECT member_id, loan_date, due_date, return_date, copy_id
                FROM loans
                WHERE member_id = ? AND return_date IS NULL
                ORDER BY loan_date, copy_id
                """;
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setString(1, memberId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    loans.add(mapLoan(rs));
                }
                return List.copyOf(loans);
            }

        } catch (SQLException e) {
            throw new StorageException("Cannot read loans for member: " + memberId, e);
        }
    }

    @Override
    public List<Loan> findAllByMemberId(String memberId) {
        List<Loan> loans = new ArrayList<>();
        String query = """
                SELECT member_id, loan_date, due_date, return_date, copy_id
                FROM loans
                WHERE member_id = ?
                ORDER BY loan_date, copy_id
                """;
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setString(1, memberId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    loans.add(mapLoan(rs));
                }
                return List.copyOf(loans);
            }

        } catch (SQLException e) {
            throw new StorageException("Cannot raed loans for member: " + memberId, e);
        }
    }

    @Override
    public List<Loan> findAllActive() {
        List<Loan> loans = new ArrayList<>();
        String query = """
                SELECT member_id, loan_date, due_date, return_date, copy_id
                FROM loans
                WHERE return_date IS NULL
                ORDER BY loan_date, copy_id
                """;
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(query);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                loans.add(mapLoan(rs));
            }
            return List.copyOf(loans);

        } catch (SQLException e) {
            throw new StorageException("Cannot read active loans", e);
        }
    }

    private Loan mapLoan(ResultSet rs) throws SQLException {
        Loan loan = new Loan(
                rs.getString("copy_id"),
                rs.getString("member_id"),
                rs.getDate("loan_date").toLocalDate(),
                rs.getDate("due_date").toLocalDate());

        Date returnDate = rs.getDate("return_date");
        if (returnDate != null) {
            loan.makeReturn(returnDate.toLocalDate());
        }
        return loan;
    }
}