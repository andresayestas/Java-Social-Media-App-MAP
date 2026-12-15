package service;

import domain.CererePrietenie;
import domain.FriendSuggestion;
import domain.Friendship;
import domain.HistoryItem;
import domain.MonthlyFriendshipStat;
import domain.StatusCerere;
import domain.StatusStat;
import domain.Tuple;
import domain.User;
import domain.UserStat;
import repository.Repository;
import validators.ValidationException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Service providing analytical reports and statistics for the social network
 * implemented purely with Java Stream pipelines.
 */
public class RaportService {

    private final Repository<Long, User> userRepository;
    private final Repository<Tuple<Long, Long>, Friendship> friendshipRepository;
    private final Repository<Long, CererePrietenie> cerereRepository;

    /**
     * Creates a report service backed by the existing domain repositories.
     *
     * @param userRepository       repository for users
     * @param friendshipRepository repository for friendships
     * @param cerereRepository     repository for friend requests
     */
    public RaportService(
            Repository<Long, User> userRepository,
            Repository<Tuple<Long, Long>, Friendship> friendshipRepository,
            Repository<Long, CererePrietenie> cerereRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
        this.cerereRepository = cerereRepository;
    }

    /**
     * R1: Retrieves the chronological history of friendships created and friend requests
     * sent or received by the given user within an inclusive date interval.
     *
     * @param userId   the identifier of the target user
     * @param fromDate the start date (inclusive)
     * @param toDate   the end date (inclusive)
     * @return chronologically sorted list of {@link HistoryItem} records
     * @throws ValidationException if the user does not exist or the date interval is invalid
     */
    public List<HistoryItem> getUserHistory(Long userId, LocalDate fromDate, LocalDate toDate) throws ValidationException {
        if (userId == null) {
            throw new ValidationException("Selectati un utilizator din tabel.");
        }
        if (fromDate == null || toDate == null) {
            throw new ValidationException("Selectati ambele date (De la si Pana la).");
        }
        if (fromDate.isAfter(toDate)) {
            throw new ValidationException("Data de inceput (De la) nu poate fi dupa data de sfarsit (Pana la).");
        }

        Map<Long, User> usersById = loadUsersMap();
        if (!usersById.containsKey(userId)) {
            throw new ValidationException("Utilizatorul selectat nu exista.");
        }

        LocalDateTime start = fromDate.atStartOfDay();
        LocalDateTime end = toDate.atTime(LocalTime.MAX);

        Stream<HistoryItem> friendshipItems = StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
                .filter(f -> f.getDate() != null && !f.getDate().isBefore(start) && !f.getDate().isAfter(end))
                .filter(f -> f.getFirstFriend().getId().equals(userId) || f.getSecondFriend().getId().equals(userId))
                .map(f -> {
                    Long otherId = f.getFirstFriend().getId().equals(userId)
                            ? f.getSecondFriend().getId()
                            : f.getFirstFriend().getId();
                    User otherUser = usersById.getOrDefault(otherId,
                            f.getFirstFriend().getId().equals(userId) ? f.getSecondFriend() : f.getFirstFriend());
                    return new HistoryItem(f.getDate(), "Prietenie creata", otherUser, "ACTIVA");
                });

        Stream<HistoryItem> requestItems = StreamSupport.stream(cerereRepository.findAll().spliterator(), false)
                .filter(r -> r.getDate() != null && !r.getDate().isBefore(start) && !r.getDate().isAfter(end))
                .filter(r -> r.getFrom().getId().equals(userId) || r.getTo().getId().equals(userId))
                .map(r -> {
                    boolean isSent = r.getFrom().getId().equals(userId);
                    User rawOther = isSent ? r.getTo() : r.getFrom();
                    User otherUser = usersById.getOrDefault(rawOther.getId(), rawOther);
                    String direction = isSent ? "Cerere trimisa" : "Cerere primita";
                    return new HistoryItem(r.getDate(), direction, otherUser, r.getStatus().name());
                });

        return Stream.concat(friendshipItems, requestItems)
                .sorted(Comparator.comparing(HistoryItem::date))
                .toList();
    }

    /**
     * R2: Returns the top N users ranked descending by friend count,
     * breaking ties alphabetically by last name and then first name.
     *
     * @param topN maximum number of users to return (must be greater than 0)
     * @return ranked list of {@link UserStat} records
     * @throws ValidationException if {@code topN} is less than or equal to zero
     */
    public List<UserStat> getTopUsersByFriends(int topN) throws ValidationException {
        if (topN <= 0) {
            throw new ValidationException("Numarul N trebuie sa fie mai mare decat 0.");
        }

        Map<Long, Set<Long>> friendsMap = buildAdjacencyMap();

        return StreamSupport.stream(userRepository.findAll().spliterator(), false)
                .map(user -> new UserStat(user, friendsMap.getOrDefault(user.getId(), Set.of()).size()))
                .sorted(Comparator.comparingLong(UserStat::nrPrieteni).reversed()
                        .thenComparing(stat -> stat.user().getLastName(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(stat -> stat.user().getFirstName(), String.CASE_INSENSITIVE_ORDER))
                .limit(topN)
                .toList();
    }

    /**
     * R3: Suggests friends-of-friends for the given user who are not already direct friends,
     * ordered descending by the number of mutual friends.
     *
     * @param userId the identifier of the user requesting suggestions
     * @return sorted list of {@link FriendSuggestion} records
     * @throws ValidationException if {@code userId} is null or the user does not exist
     */
    public List<FriendSuggestion> getFriendSuggestions(Long userId) throws ValidationException {
        if (userId == null) {
            throw new ValidationException("Selectati un utilizator din tabel.");
        }

        Map<Long, User> usersById = loadUsersMap();
        if (!usersById.containsKey(userId)) {
            throw new ValidationException("Utilizatorul selectat nu exista.");
        }

        Map<Long, Set<Long>> friendsMap = buildAdjacencyMap();
        Set<Long> directFriends = friendsMap.getOrDefault(userId, Set.of());

        Map<Long, Long> mutualFriendCounts = directFriends.stream()
                .flatMap(friendId -> friendsMap.getOrDefault(friendId, Set.of()).stream())
                .filter(candidateId -> !candidateId.equals(userId)
                        && !directFriends.contains(candidateId)
                        && usersById.containsKey(candidateId))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        return mutualFriendCounts.entrySet().stream()
                .map(entry -> new FriendSuggestion(usersById.get(entry.getKey()), entry.getValue()))
                .sorted(Comparator.comparingLong(FriendSuggestion::commonFriendsCount).reversed()
                        .thenComparing(s -> s.user().getLastName(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(s -> s.user().getFirstName(), String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /**
     * R4 (part 1): Computes the number of friend requests involving the given user
     * grouped by {@link StatusCerere}.
     *
     * @param userId the identifier of the target user
     * @return list of {@link StatusStat} records covering all request statuses
     * @throws ValidationException if {@code userId} is null or the user does not exist
     */
    public List<StatusStat> getRequestStatsByStatus(Long userId) throws ValidationException {
        validateUserExists(userId);

        Map<StatusCerere, Long> countsByStatus = StreamSupport.stream(cerereRepository.findAll().spliterator(), false)
                .filter(r -> r.getFrom().getId().equals(userId) || r.getTo().getId().equals(userId))
                .collect(Collectors.groupingBy(CererePrietenie::getStatus, Collectors.counting()));

        return Arrays.stream(StatusCerere.values())
                .map(status -> new StatusStat(status, countsByStatus.getOrDefault(status, 0L)))
                .toList();
    }

    /**
     * R4 (part 2): Computes the number of newly created friendships for the given user
     * grouped chronologically by {@link YearMonth}.
     *
     * @param userId the identifier of the target user
     * @return chronologically ordered list of {@link MonthlyFriendshipStat} records
     * @throws ValidationException if {@code userId} is null or the user does not exist
     */
    public List<MonthlyFriendshipStat> getNewFriendshipsByMonth(Long userId) throws ValidationException {
        validateUserExists(userId);

        Map<YearMonth, Long> countsByMonth = StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
                .filter(f -> f.getDate() != null)
                .filter(f -> f.getFirstFriend().getId().equals(userId) || f.getSecondFriend().getId().equals(userId))
                .collect(Collectors.groupingBy(f -> YearMonth.from(f.getDate()), Collectors.counting()));

        return countsByMonth.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new MonthlyFriendshipStat(entry.getKey(), entry.getValue()))
                .toList();
    }

    private Map<Long, User> loadUsersMap() {
        return StreamSupport.stream(userRepository.findAll().spliterator(), false)
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }

    private Map<Long, Set<Long>> buildAdjacencyMap() {
        return StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
                .flatMap(f -> Stream.of(
                        Map.entry(f.getFirstFriend().getId(), f.getSecondFriend().getId()),
                        Map.entry(f.getSecondFriend().getId(), f.getFirstFriend().getId())
                ))
                .collect(Collectors.groupingBy(
                        Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toSet())
                ));
    }

    private void validateUserExists(Long userId) throws ValidationException {
        if (userId == null) {
            throw new ValidationException("Selectati un utilizator din tabel.");
        }
        if (userRepository.findOne(userId).isEmpty()) {
            throw new ValidationException("Utilizatorul selectat nu exista.");
        }
    }
}