package util.observer;

import domain.CererePrietenie;

/**
 * Event emitted whenever a friend request is sent or its status is updated.
 */
public class CererePrietenieChangeEvent implements Event {
    private final ChangeEventType type;
    private final CererePrietenie data;

    /**
     * Creates a new event describing a change on a friend request.
     *
     * @param type the type of change performed
     * @param data the affected friend request entity
     */
    public CererePrietenieChangeEvent(ChangeEventType type, CererePrietenie data) {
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
     * Gets the friend request entity associated with this event.
     *
     * @return the affected friend request
     */
    public CererePrietenie getData() {
        return data;
    }
}