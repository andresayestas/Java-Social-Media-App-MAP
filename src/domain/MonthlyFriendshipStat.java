package domain;

import java.time.YearMonth;

/**
 * Represents the count of newly created friendships grouped by calendar month.
 *
 * @param month the year and month when the friendships were created
 * @param count the number of friendships created in that month
 */
public record MonthlyFriendshipStat(YearMonth month, long count) {
}