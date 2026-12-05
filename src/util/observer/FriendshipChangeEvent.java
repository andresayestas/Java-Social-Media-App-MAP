package util.observer;

import domain.Friendship;

/**
 * Event emitted whenever a friendship entity is added or deleted.
 */
public class FriendshipChangeEvent implements Event {
    private final ChangeEventType type;
    private final Friendship data;

    /**
     * Creates a new event describing a change on a friendship.
     *
     * @param type the type of change performed
     * @param data the affected friendship entity
     */
    public FriendshipChangeEvent(ChangeEventType type, Friendship data) {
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
     * Gets the friendship entity associated with this event.
     *
     * @return the affected friendship
     */
    public Friendship getData() {
        return data;
    }
}