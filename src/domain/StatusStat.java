package domain;

/**
 * Represents the count of friend requests grouped by lifecycle status.
 *
 * @param status the friend request status ({@code PENDING}, {@code APPROVED}, or {@code REJECTED})
 * @param count  the number of requests in that status
 */
public record StatusStat(StatusCerere status, long count) {
}