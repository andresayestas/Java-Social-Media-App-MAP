package util.observer;

import domain.User;

/**
 * Event emitted whenever a user entity is added, updated, or deleted.
 */
public class UserChangeEvent implements Event {
    private final ChangeEventType type;
    private final User data;

    /**
     * Creates a new event describing a change on a user.
     *
     * @param type the type of change performed
     * @param data the affected user entity
     */
    public UserChangeEvent(ChangeEventType type, User data) {
        this.type = type;
        this.data = data;
    }

    /**
     * Gets the type of change performed.
     *
     * @return the change event type
     */
    public ChangeEventType getType() {
        return type;
    }

    /**
     * Gets the user entity associated with this event.
     *
     * @return the affected user
     */
    public User getData() {
        return data;
    }
}