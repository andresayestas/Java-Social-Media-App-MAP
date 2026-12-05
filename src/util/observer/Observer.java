package util.observer;

/**
 * Defines a listener that reacts when an observed subject emits an event.
 *
 * @param <E> the type of event handled by this observer
 */
public interface Observer<E extends Event> {

    /**
     * Invoked automatically when the observed subject notifies a change.
     *
     * @param event the event describing the change
     */
    void update(E event);
}