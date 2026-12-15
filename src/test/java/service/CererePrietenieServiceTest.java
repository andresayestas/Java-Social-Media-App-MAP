package service;

import domain.CererePrietenie;
import domain.Friendship;
import domain.StatusCerere;
import domain.Tuple;
import domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.CererePrietenieDbRepository;
import repository.Repository;
import validators.ValidationException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link CererePrietenieService} using Mockito mocks without database access.
 */
@ExtendWith(MockitoExtension.class)
class CererePrietenieServiceTest {

    @Mock
    private CererePrietenieDbRepository cerereRepository;

    @Mock
    private Repository<Long, User> userRepository;

    @Mock
    private Repository<Tuple<Long, Long>, Friendship> friendshipRepository;

    private CererePrietenieService cererePrietenieService;

    private User sender;
    private User recipient;

    /**
     * Initializes test users and wires {@link CererePrietenieService} with mocked repositories.
     */
    @BeforeEach
    void setUp() {
        sender = new User("Ana", "Popescu");
        sender.setId(1L);

        recipient = new User("Mihai", "Ionescu");
        recipient.setId(2L);

        FriendshipService friendshipService = new FriendshipService(friendshipRepository, userRepository);
        cererePrietenieService = new CererePrietenieService(
                cerereRepository,
                userRepository,
                friendshipRepository,
                friendshipService
        );
    }

    /**
     * Verifies that sending a friend request to oneself throws {@link ValidationException}.
     */
    @Test
    void sendFriendRequest_toSelf_throwsValidationException() {
        assertThrows(ValidationException.class, () ->
                cererePrietenieService.sendFriendRequest(1L, 1L)
        );

        verifyNoInteractions(cerereRepository);
    }

    /**
     * Verifies that sending a duplicate PENDING friend request between the same two users
     * throws {@link ValidationException} and does not persist a new request.
     */
    @Test
    void sendFriendRequest_duplicatePendingRequest_throwsValidationException() {
        when(userRepository.findOne(1L)).thenReturn(Optional.of(sender));
        when(userRepository.findOne(2L)).thenReturn(Optional.of(recipient));
        when(friendshipRepository.findOne(new Tuple<>(1L, 2L))).thenReturn(Optional.empty());
        when(cerereRepository.existsPendingBetween(1L, 2L)).thenReturn(true);

        assertThrows(ValidationException.class, () ->
                cererePrietenieService.sendFriendRequest(1L, 2L)
        );

        verify(cerereRepository, never()).save(any());
    }

    /**
     * Verifies that sending a friend request to an existing friend throws {@link ValidationException}.
     */
    @Test
    void sendFriendRequest_alreadyFriends_throwsValidationException() {
        when(userRepository.findOne(1L)).thenReturn(Optional.of(sender));
        when(userRepository.findOne(2L)).thenReturn(Optional.of(recipient));
        when(friendshipRepository.findOne(new Tuple<>(1L, 2L)))
                .thenReturn(Optional.of(new Friendship(sender, recipient)));

        assertThrows(ValidationException.class, () ->
                cererePrietenieService.sendFriendRequest(1L, 2L)
        );

        verify(cerereRepository, never()).save(any());
    }

    /**
     * Verifies that approving a pending request updates its status to {@code APPROVED}
     * and persists the new friendship in {@code friendshipRepository}.
     */
    @Test
    void respondToRequest_approved_updatesStatusAndSavesFriendship() {
        CererePrietenie request = new CererePrietenie(10L, sender, recipient, StatusCerere.PENDING, LocalDateTime.now());
        when(cerereRepository.findOne(10L)).thenReturn(Optional.of(request));
        when(cerereRepository.update(request)).thenReturn(Optional.empty());
        when(userRepository.findOne(1L)).thenReturn(Optional.of(sender));
        when(userRepository.findOne(2L)).thenReturn(Optional.of(recipient));

        cererePrietenieService.respondToRequest(10L, 2L, StatusCerere.APPROVED);

        assertEquals(StatusCerere.APPROVED, request.getStatus());
        verify(cerereRepository).update(request);
        verify(friendshipRepository).save(any(Friendship.class));
    }

    /**
     * Verifies that rejecting a pending request updates its status to {@code REJECTED}
     * and never saves a friendship in {@code friendshipRepository}.
     */
    @Test
    void respondToRequest_rejected_updatesStatusAndDoesNotSaveFriendship() {
        CererePrietenie request = new CererePrietenie(11L, sender, recipient, StatusCerere.PENDING, LocalDateTime.now());
        when(cerereRepository.findOne(11L)).thenReturn(Optional.of(request));
        when(cerereRepository.update(request)).thenReturn(Optional.empty());

        cererePrietenieService.respondToRequest(11L, 2L, StatusCerere.REJECTED);

        assertEquals(StatusCerere.REJECTED, request.getStatus());
        verify(cerereRepository).update(request);
        verify(friendshipRepository, never()).save(any(Friendship.class));
    }
}