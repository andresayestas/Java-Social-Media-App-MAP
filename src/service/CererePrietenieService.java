package service;

import domain.CererePrietenie;
import domain.Friendship;
import domain.StatusCerere;
import domain.Tuple;
import domain.User;
import repository.Repository;
import util.observer.CererePrietenieChangeEvent;
import util.observer.ChangeEventType;
import util.observer.Observable;
import util.observer.Observer;
import validators.ValidationException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Service handling business rules and lifecycle transitions for friend requests.
 */
public class CererePrietenieService implements Observable<CererePrietenieChangeEvent> {

    private final Repository<Long, CererePrietenie> cerereRepository;
    private final Repository<Long, User> userRepository;
    private final Repository<Tuple<Long, Long>, Friendship> friendshipRepository;
    private final FriendshipService friendshipService;
    private final List<Observer<? super CererePrietenieChangeEvent>> observers = new ArrayList<>();

    /**
     * Creates a friend request service with the required repositories and friendship service.
     *
     * @param cerereRepository     repository for friend requests
     * @param userRepository       repository for users
     * @param friendshipRepository repository for friendships
     * @param friendshipService    service used to persist friendships when requests are approved
     */
    public CererePrietenieService(
            Repository<Long, CererePrietenie> cerereRepository,
            Repository<Long, User> userRepository,
            Repository<Tuple<Long, Long>, Friendship> friendshipRepository,
            FriendshipService friendshipService) {
        this.cerereRepository = cerereRepository;
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
        this.friendshipService = friendshipService;
    }

    /**
     * Sends a new pending friend request from one user to another.
     *
     * @param fromUserId the identifier of the sender
     * @param toUserId   the identifier of the recipient
     * @return the persisted friend request
     * @throws IllegalArgumentException if either user id is null
     * @throws ValidationException      if users are the same, do not exist, are already friends,
     *                                  or already have a pending request in either direction
     */
    public CererePrietenie sendFriendRequest(Long fromUserId, Long toUserId) throws ValidationException {
        if (fromUserId == null || toUserId == null) {
            throw new IllegalArgumentException("Id-ul utilizatorilor nu poate fi nul");
        }
        if (fromUserId.equals(toUserId)) {
            throw new ValidationException("Nu iti poti trimite singur o cerere de prietenie");
        }

        User fromUser = userRepository.findOne(fromUserId)
                .orElseThrow(() -> new ValidationException("Utilizatorul expeditor nu exista"));
        User toUser = userRepository.findOne(toUserId)
                .orElseThrow(() -> new ValidationException("Utilizatorul destinatar nu exista"));

        boolean alreadyFriends = StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
                .anyMatch(f -> {
                    Long u1 = f.getFirstFriend().getId();
                    Long u2 = f.getSecondFriend().getId();
                    return (u1.equals(fromUserId) && u2.equals(toUserId))
                            || (u1.equals(toUserId) && u2.equals(fromUserId));
                });
        if (alreadyFriends) {
            throw new ValidationException("Utilizatorii sunt deja prieteni");
        }

        boolean pendingExists = StreamSupport.stream(cerereRepository.findAll().spliterator(), false)
                .anyMatch(r -> r.getStatus() == StatusCerere.PENDING && (
                        (r.getFrom().getId().equals(fromUserId) && r.getTo().getId().equals(toUserId))
                                || (r.getFrom().getId().equals(toUserId) && r.getTo().getId().equals(fromUserId))
                ));
        if (pendingExists) {
            throw new ValidationException("Exista deja o cerere de prietenie in asteptare intre acesti utilizatori");
        }

        CererePrietenie request = new CererePrietenie(fromUser, toUser);
        cerereRepository.save(request).ifPresent(r -> {
            throw new ValidationException("Eroare la salvarea cererii de prietenie");
        });

        notifyObservers(new CererePrietenieChangeEvent(ChangeEventType.ADD, request));
        return request;
    }

    /**
     * Responds to a pending friend request as its recipient.
     * If approved, automatically creates the corresponding friendship.
     *
     * @param requestId       the identifier of the friend request
     * @param responderUserId the identifier of the user responding to the request
     * @param decision        the decision ({@link StatusCerere#APPROVED} or {@link StatusCerere#REJECTED})
     * @throws IllegalArgumentException if any parameter is null
     * @throws ValidationException      if the request does not exist, the responder is not the recipient,
     *                                  the request was already answered, or the decision is invalid
     */
    public void respondToRequest(Long requestId, Long responderUserId, StatusCerere decision) throws ValidationException {
        if (requestId == null || responderUserId == null || decision == null) {
            throw new IllegalArgumentException("Parametrii raspunsului nu pot fi nuli");
        }
        if (decision != StatusCerere.APPROVED && decision != StatusCerere.REJECTED) {
            throw new ValidationException("Raspunsul trebuie sa fie APPROVED sau REJECTED");
        }

        CererePrietenie request = cerereRepository.findOne(requestId)
                .orElseThrow(() -> new ValidationException("Cererea de prietenie nu exista"));

        if (!request.getTo().getId().equals(responderUserId)) {
            throw new ValidationException("Doar utilizatorul destinatar poate raspunde la aceasta cerere");
        }
        if (request.getStatus() != StatusCerere.PENDING) {
            throw new ValidationException("Aceasta cerere a primit deja un raspuns (" + request.getStatus() + ")");
        }

        request.setStatus(decision);
        cerereRepository.update(request).ifPresent(r -> {
            throw new ValidationException("Nu s-a putut actualiza cererea de prietenie");
        });

        if (decision == StatusCerere.APPROVED) {
            friendshipService.addFriendship(request.getFrom().getId(), request.getTo().getId());
        }

        notifyObservers(new CererePrietenieChangeEvent(ChangeEventType.UPDATE, request));
    }

    /**
     * Retrieves all pending friend requests received by a given user, ordered newest first.
     *
     * @param userId the identifier of the recipient user
     * @return list of pending incoming friend requests
     * @throws IllegalArgumentException if {@code userId} is null
     */
    public List<CererePrietenie> getPendingRequestsForUser(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("Id-ul utilizatorului nu poate fi nul");
        }
        return StreamSupport.stream(cerereRepository.findAll().spliterator(), false)
                .filter(r -> r.getTo().getId().equals(userId) && r.getStatus() == StatusCerere.PENDING)
                .sorted(Comparator.comparing(CererePrietenie::getDate).reversed())
                .collect(Collectors.toList());
    }

    /**
     * Retrieves all friend requests involving a given user (both sent and received).
     *
     * @param userId the identifier of the user
     * @return list of all friend requests associated with the user
     * @throws IllegalArgumentException if {@code userId} is null
     */
    public List<CererePrietenie> getAllRequestsForUser(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("Id-ul utilizatorului nu poate fi nul");
        }
        return StreamSupport.stream(cerereRepository.findAll().spliterator(), false)
                .filter(r -> r.getFrom().getId().equals(userId) || r.getTo().getId().equals(userId))
                .sorted(Comparator.comparing(CererePrietenie::getDate).reversed())
                .collect(Collectors.toList());
    }

    @Override
    public void addObserver(Observer<? super CererePrietenieChangeEvent> observer) {
        observers.add(observer);
    }

    @Override
    public void removeObserver(Observer<? super CererePrietenieChangeEvent> observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(CererePrietenieChangeEvent event) {
        observers.forEach(observer -> observer.update(event));
    }
}