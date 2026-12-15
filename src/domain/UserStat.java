package domain;

/**
 * Represents a user paired with their total number of friends for ranking reports.
 *
 * @param user       the user entity
 * @param nrPrieteni the total count of friends belonging to the user
 */
public record UserStat(User user, long nrPrieteni) {
}