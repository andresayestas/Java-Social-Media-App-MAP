package repository;

import domain.CererePrietenie;
import domain.StatusCerere;
import domain.User;
import validators.ValidationException;
import validators.Validator;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * PostgreSQL JDBC repository for {@link CererePrietenie} entities.
 */
public class CererePrietenieDbRepository implements Repository<Long, CererePrietenie> {
    private final Validator<CererePrietenie> validator;
    private final String url;
    private final String username;
    private final String password;

    private static final String BASE_SELECT =
            "SELECT fr.id, fr.from_id, fr.to_id, fr.status, fr.date, " +
                    "u1.first_name AS from_first_name, u1.last_name AS from_last_name, " +
                    "u2.first_name AS to_first_name, u2.last_name AS to_last_name " +
                    "FROM friend_requests fr " +
                    "JOIN users u1 ON fr.from_id = u1.id " +
                    "JOIN users u2 ON fr.to_id = u2.id ";

    /**
     * Creates a database repository for friend requests.
     *
     * @param validator the validator for friend requests
     * @param url       the database JDBC URL
     * @param username  the database username
     * @param password  the database password
     */
    public CererePrietenieDbRepository(Validator<CererePrietenie> validator, String url, String username, String password) {
        this.validator = validator;
        this.url = url;
        this.username = username;
        this.password = password;
    }

    /**
     * Finds a friend request by its unique identifier.
     *
     * @param id the identifier of the friend request
     * @return an {@link Optional} containing the request if found, or empty otherwise
     * @throws IllegalArgumentException if {@code id} is null
     * @throws RepositoryException      if a database access error occurs
     */
    @Override
    public Optional<CererePrietenie> findOne(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id-ul nu poate fi nul");
        }

        String sql = BASE_SELECT + "WHERE fr.id = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(extractEntity(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw handleSqlException("findOne", e);
        }
    }

    /**
     * Retrieves all friend requests ordered by identifier.
     *
     * @return all persisted friend requests
     * @throws RepositoryException if a database access error occurs
     */
    @Override
    public Iterable<CererePrietenie> findAll() {
        List<CererePrietenie> requests = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY fr.id";

        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                requests.add(extractEntity(resultSet));
            }
        } catch (SQLException e) {
            throw handleSqlException("findAll", e);
        }
        return requests;
    }

    /**
     * Saves a new friend request and assigns the database-generated identifier.
     *
     * @param entity the friend request to persist
     * @return {@link Optional#empty()} when saved successfully
     * @throws IllegalArgumentException if {@code entity} is null
     * @throws ValidationException      if {@code entity} fails validation
     * @throws RepositoryException      if a database access error occurs
     */
    @Override
    public Optional<CererePrietenie> save(CererePrietenie entity) throws ValidationException {
        if (entity == null) {
            throw new IllegalArgumentException("Entity nu poate fi nula");
        }
        validator.validate(entity);

        String sql = "INSERT INTO friend_requests (from_id, to_id, status, date) VALUES (?, ?, ?, ?)";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setLong(1, entity.getFrom().getId());
            statement.setLong(2, entity.getTo().getId());
            statement.setString(3, entity.getStatus().name());
            statement.setTimestamp(4, Timestamp.valueOf(entity.getDate()));
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    entity.setId(keys.getLong("id"));
                }
            }
        } catch (SQLException e) {
            throw handleSqlException("save", e);
        }
        return Optional.empty();
    }

    /**
     * Deletes a friend request by its identifier.
     *
     * @param id the identifier of the friend request to delete
     * @return an {@link Optional} containing the deleted request, or empty if not found
     * @throws IllegalArgumentException if {@code id} is null
     * @throws RepositoryException      if a database access error occurs
     */
    @Override
    public Optional<CererePrietenie> delete(Long id) {
        Optional<CererePrietenie> found = findOne(id);
        if (found.isEmpty()) {
            return Optional.empty();
        }

        String sql = "DELETE FROM friend_requests WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw handleSqlException("delete", e);
        }
        return found;
    }

    /**
     * Updates an existing friend request in the database.
     *
     * @param entity the friend request with updated fields
     * @return {@link Optional#empty()} if updated, or an {@link Optional} with {@code entity} if not found
     * @throws IllegalArgumentException if {@code entity} or its id is null
     * @throws ValidationException      if {@code entity} fails validation
     * @throws RepositoryException      if a database access error occurs
     */
    @Override
    public Optional<CererePrietenie> update(CererePrietenie entity) throws ValidationException {
        if (entity == null) {
            throw new IllegalArgumentException("Entity nu poate fi nula");
        }
        if (entity.getId() == null) {
            throw new IllegalArgumentException("Id-ul nu poate fi nul");
        }
        validator.validate(entity);

        String sql = "UPDATE friend_requests SET from_id = ?, to_id = ?, status = ?, date = ? WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, entity.getFrom().getId());
            statement.setLong(2, entity.getTo().getId());
            statement.setString(3, entity.getStatus().name());
            statement.setTimestamp(4, Timestamp.valueOf(entity.getDate()));
            statement.setLong(5, entity.getId());

            int rows = statement.executeUpdate();
            return rows == 0 ? Optional.of(entity) : Optional.empty();
        } catch (SQLException e) {
            throw handleSqlException("update", e);
        }
    }

    private CererePrietenie extractEntity(ResultSet rs) throws SQLException {
        Long id = rs.getLong("id");

        User from = new User(rs.getString("from_first_name"), rs.getString("from_last_name"));
        from.setId(rs.getLong("from_id"));

        User to = new User(rs.getString("to_first_name"), rs.getString("to_last_name"));
        to.setId(rs.getLong("to_id"));

        StatusCerere status = StatusCerere.valueOf(rs.getString("status"));
        LocalDateTime date = rs.getTimestamp("date").toLocalDateTime();

        return new CererePrietenie(id, from, to, status, date);
    }

    private RepositoryException handleSqlException(String operation, SQLException e) {
        String sqlState = e.getSQLState();
        if (sqlState != null && sqlState.startsWith("08")) {
            return new RepositoryException("Nu se poate conecta la baza de date, server e oprit", e);
        }
        if (sqlState != null && sqlState.startsWith("23")) {
            return new RepositoryException("Date invalide in baza de date", e);
        }
        return new RepositoryException("Eroare la baza de date (" + operation + "): " + e.getMessage(), e);
    }

    /**
     * Checks whether a PENDING friend request already exists between two users in either direction.
     *
     * @param user1Id the first user's ID
     * @param user2Id the second user's ID
     * @return {@code true} if a pending request exists, {@code false} otherwise
     */
    public boolean existsPendingBetween(Long user1Id, Long user2Id) {
        String sql = "SELECT 1 FROM friend_requests " +
                "WHERE status = 'PENDING' " +
                "AND ((from_id = ? AND to_id = ?) OR (from_id = ? AND to_id = ?)) " +
                "LIMIT 1";

        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, user1Id);
            statement.setLong(2, user2Id);
            statement.setLong(3, user2Id);
            statement.setLong(4, user1Id);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException e) {
            throw handleSqlException("existsPendingBetween", e);
        }
    }

}