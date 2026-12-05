package util.observer;

/**
 * Defines a subject that maintains a list of observers and notifies them of state changes.
 *
 * @param <E> the type of event emitted by this observable
 */
public interface Observable<E extends Event> {

    /**
     * Registers a new observer to receive future notifications.
     *
     * @param observer the observer to add
     */
    void addObserver(Observer<? super E> observer);

    /**
     * Unregisters an existing observer so it no longer receives notifications.
     *
     * @param observer the observer to remove
     */
    void removeObserver(Observer<? super E> observer);

    /**
     * Notifies all registered observers about a new event.
     *
     * @param event the event to broadcast
     */
    void notifyObservers(E event);
}