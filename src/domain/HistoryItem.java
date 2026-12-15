package domain;

import java.time.LocalDateTime;

/**
 * Represents a chronological activity entry (friendship creation or friend request)
 * in a user's history report.
 *
 * @param date      the timestamp when the event occurred
 * @param type      the category of activity (e.g., friendship or sent/received request)
 * @param otherUser the other user involved in the interaction
 * @param status    the current status of the interaction
 */
public record HistoryItem(LocalDateTime date, String type, User otherUser, String status) {
}