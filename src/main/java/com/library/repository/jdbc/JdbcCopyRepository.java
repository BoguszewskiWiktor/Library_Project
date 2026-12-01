package com.library.repository.jdbc;

import com.library.config.ConnectionFactory;
import com.library.exception.StorageException;
import com.library.model.BookCopy;
import com.library.repository.CopyRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcCopyRepository implements CopyRepository {

    private final ConnectionFactory connectionFactory;

    public JdbcCopyRepository(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public void save(BookCopy bookCopy) {
        String query = "INSERT INTO book_copies (id, isbn) VALUES (?, ?)";
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, bookCopy.id());
            statement.setString(2, bookCopy.isbn());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException("Cannot save copy: " + bookCopy.id(), e);
        }
    }

    @Override
    public Optional<BookCopy> findById(String id) {
        String query = "SELECT id, isbn FROM book_copies WHERE id = ?";
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setString(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapCopy(rs));
                }
                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new StorageException("Cannot read copy: " + id, e);
        }
    }

    @Override
    public boolean existsById(String id) {
        String query = "SELECT 1 FROM book_copies WHERE id = ?";
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setString(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            throw new StorageException("Cannot check if copy exists: " + id, e);
        }
    }

    @Override
    public List<BookCopy> findByIsbn(String isbn) {
        List<BookCopy> copies = new ArrayList<>();
        String query = "SELECT id, isbn FROM book_copies WHERE isbn = ? ORDER BY id";
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setString(1, isbn);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    copies.add(mapCopy(rs));
                }
            }
            return List.copyOf(copies);

        } catch (SQLException e) {
            throw new StorageException("Cannot read copies of book: " + isbn, e);
        }
    }

    private BookCopy mapCopy(ResultSet rs) throws SQLException {
        return new BookCopy(
                rs.getString("id"),
                rs.getString("isbn"));
    }
}