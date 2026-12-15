package domain;

/**
 * Represents a friend recommendation along with the count of mutual friends.
 *
 * @param user               the suggested user who is not yet a direct friend
 * @param commonFriendsCount the number of mutual friends shared with the current user
 */
public record FriendSuggestion(User user, long commonFriendsCount) {
}