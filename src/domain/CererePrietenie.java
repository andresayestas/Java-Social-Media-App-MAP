package domain;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a friend request sent from one user to another.
 */
public class CererePrietenie extends Entity<Long> {
    private User from;
    private User to;
    private StatusCerere status;
    private LocalDateTime date;

    /**
     * Creates a new pending friend request initialized with the current timestamp.
     *
     * @param from the user sending the friend request
     * @param to   the user receiving the friend request
     */
    public CererePrietenie(User from, User to) {
        this.from = from;
        this.to = to;
        this.status = StatusCerere.PENDING;
        this.date = LocalDateTime.now();
    }

    /**
     * Creates a friend request with all fields specified, typically when loading from persistence.
     *
     * @param id     the unique identifier of the request
     * @param from   the user sending the friend request
     * @param to     the user receiving the friend request
     * @param status the current status of the request
     * @param date   the timestamp when the request was created
     */
    public CererePrietenie(Long id, User from, User to, StatusCerere status, LocalDateTime date) {
        setId(id);
        this.from = from;
        this.to = to;
        this.status = status;
        this.date = date;
    }

    /**
     * Gets the sender of the friend request.
     *
     * @return the user who sent the request
     */
    public User getFrom() {
        return from;
    }

    /**
     * Sets the sender of the friend request.
     *
     * @param from the user who sent the request
     */
    public void setFrom(User from) {
        this.from = from;
    }

    /**
     * Gets the recipient of the friend request.
     *
     * @return the user who received the request
     */
    public User getTo() {
        return to;
    }

    /**
     * Sets the recipient of the friend request.
     *
     * @param to the user who received the request
     */
    public void setTo(User to) {
        this.to = to;
    }

    /**
     * Gets the current status of the friend request.
     *
     * @return the status ({@code PENDING}, {@code APPROVED}, or {@code REJECTED})
     */
    public StatusCerere getStatus() {
        return status;
    }

    /**
     * Updates the status of the friend request.
     *
     * @param status the new status to assign
     */
    public void setStatus(StatusCerere status) {
        this.status = status;
    }

    /**
     * Gets the creation date and time of the friend request.
     *
     * @return the request timestamp
     */
    public LocalDateTime getDate() {
        return date;
    }

    /**
     * Sets the creation date and time of the friend request.
     *
     * @param date the request timestamp
     */
    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CererePrietenie that = (CererePrietenie) o;
        return Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }

    @Override
    public String toString() {
        return "CererePrietenie{" +
                "id=" + getId() +
                ", from=" + (from != null ? from.getId() : null) +
                ", to=" + (to != null ? to.getId() : null) +
                ", status=" + status +
                ", date=" + date +
                '}';
    }
}