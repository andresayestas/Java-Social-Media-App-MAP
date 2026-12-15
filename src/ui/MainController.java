package ui;

import domain.CererePrietenie;
import domain.StatusCerere;
import domain.User;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import repository.RepositoryException;
import service.CererePrietenieService;
import service.FriendshipService;
import service.RaportService;
import service.UserService;
import util.observer.CererePrietenieChangeEvent;
import util.observer.Event;
import util.observer.FriendshipChangeEvent;
import util.observer.Observer;
import util.observer.UserChangeEvent;
import util.paging.Page;
import util.paging.Pageable;
import validators.ValidationException;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.stream.StreamSupport;

/**
 * Main controller for users, friendships, and friend requests.
 */
public class MainController implements Observer<Event> {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML private Label selectedUserLabel;

    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, Long> userIdCol;
    @FXML private TableColumn<User, String> userFirstNameCol;
    @FXML private TableColumn<User, String> userLastNameCol;
    @FXML private Button prevUsersBtn;
    @FXML private Label usersPageLabel;
    @FXML private Button nextUsersBtn;

    @FXML private TableView<User> friendsTable;
    @FXML private TableColumn<User, Long> friendIdCol;
    @FXML private TableColumn<User, String> friendFirstNameCol;
    @FXML private TableColumn<User, String> friendLastNameCol;
    @FXML private Button prevFriendsBtn;
    @FXML private Label friendsPageLabel;
    @FXML private Button nextFriendsBtn;

    @FXML private TableView<CererePrietenie> requestsTable;
    @FXML private TableColumn<CererePrietenie, Long> reqIdCol;
    @FXML private TableColumn<CererePrietenie, String> reqFromCol;
    @FXML private TableColumn<CererePrietenie, StatusCerere> reqStatusCol;
    @FXML private TableColumn<CererePrietenie, String> reqDateCol;

    @FXML private ComboBox<User> targetUserComboBox;

    private final ObservableList<User> usersModel = FXCollections.observableArrayList();
    private final ObservableList<User> friendsModel = FXCollections.observableArrayList();
    private final ObservableList<CererePrietenie> requestsModel = FXCollections.observableArrayList();
    private final ObservableList<User> targetUsersModel = FXCollections.observableArrayList();

    private UserService userService;
    private FriendshipService friendshipService;
    private CererePrietenieService cererePrietenieService;
    private RaportService raportService;

    private int pageSize = 3;
    private int usersCurrentPage = 0;
    private int friendsCurrentPage = 0;

    /**
     * Initializes table columns and selection listeners.
     */
    @FXML
    public void initialize() {
        userIdCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getId()));
        userFirstNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFirstName()));
        userLastNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getLastName()));
        usersTable.setItems(usersModel);

        friendIdCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getId()));
        friendFirstNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFirstName()));
        friendLastNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getLastName()));
        friendsTable.setItems(friendsModel);

        reqIdCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getId()));
        reqFromCol.setCellValueFactory(c -> {
            User from = c.getValue().getFrom();
            return new SimpleStringProperty(from.getFirstName() + " " + from.getLastName() + " (ID: " + from.getId() + ")");
        });
        reqStatusCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getStatus()));
        reqDateCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDate().format(DATE_FORMATTER)));
        requestsTable.setItems(requestsModel);

        targetUserComboBox.setItems(targetUsersModel);
        targetUserComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(User user) {
                return user == null ? "" : user.getId() + " - " + user.getFirstName() + " " + user.getLastName();
            }

            @Override
            public User fromString(String string) {
                return null;
            }
        });

        usersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            friendsCurrentPage = 0;
            onUserSelected(newVal);
        });
    }

    /**
     * Injects services, registers this controller as observer, and loads initial data.
     * @param userService the user service
     * @param friendshipService the friendship service
     * @param cererePrietenieService the friend request service
     * @param raportService
     * @param pageSize number of items per page
     */
    public void setServices(UserService userService, FriendshipService friendshipService,
                            CererePrietenieService cererePrietenieService, RaportService raportService, int pageSize) {
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.cererePrietenieService = cererePrietenieService;
        this.raportService = raportService;
        this.pageSize = pageSize;

        this.userService.addObserver(this);
        this.friendshipService.addObserver(this);
        this.cererePrietenieService.addObserver(this);

        loadUsersPage();
        loadTargetUsers();
        onUserSelected(null);
    }

    /**
     * Updates the UI when a service notifies a data change.
     * @param event the change event
     */
    @Override
    public void update(Event event) {
        if (event instanceof UserChangeEvent) {
            User selected = usersTable.getSelectionModel().getSelectedItem();
            loadUsersPage();
            loadTargetUsers();
            if (selected != null) {
                usersModel.stream()
                        .filter(u -> u.getId().equals(selected.getId()))
                        .findFirst()
                        .ifPresentOrElse(u -> usersTable.getSelectionModel().select(u), () -> onUserSelected(null));
            } else {
                onUserSelected(null);
            }
        } else if (event instanceof FriendshipChangeEvent) {
            User selected = usersTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                loadFriendsPage(selected.getId());
            }
        } else if (event instanceof CererePrietenieChangeEvent) {
            User selected = usersTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                loadPendingRequests(selected.getId());
                loadFriendsPage(selected.getId());
            }
        }
    }

    private void onUserSelected(User user) {
        if (user == null) {
            selectedUserLabel.setText("Selectati un utilizator din tabel");
            friendsModel.clear();
            requestsModel.clear();
            updatePageBar(0, 0, friendsPageLabel, prevFriendsBtn, nextFriendsBtn);
            return;
        }
        selectedUserLabel.setText("Utilizator selectat: " + user.getFirstName() + " " + user.getLastName() + " (ID: " + user.getId() + ")");
        loadFriendsPage(user.getId());
        loadPendingRequests(user.getId());
    }

    private void loadUsersPage() {
        try {
            Page<User> page = userService.getUsersOnPage(new Pageable(usersCurrentPage, pageSize));
            int totalPages = (int) Math.ceil((double) page.getTotalNumberOfElements() / pageSize);
            if (totalPages > 0 && usersCurrentPage >= totalPages) {
                usersCurrentPage = totalPages - 1;
                page = userService.getUsersOnPage(new Pageable(usersCurrentPage, pageSize));
            }
            usersModel.setAll(StreamSupport.stream(page.getElementsOnPage().spliterator(), false).toList());
            updatePageBar(usersCurrentPage, totalPages, usersPageLabel, prevUsersBtn, nextUsersBtn);
        } catch (RepositoryException | IllegalArgumentException | UnsupportedOperationException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    private void loadFriendsPage(Long userId) {
        try {
            Page<User> page = friendshipService.getFriendsOnPage(userId, new Pageable(friendsCurrentPage, pageSize));
            int totalPages = (int) Math.ceil((double) page.getTotalNumberOfElements() / pageSize);
            if (totalPages > 0 && friendsCurrentPage >= totalPages) {
                friendsCurrentPage = totalPages - 1;
                page = friendshipService.getFriendsOnPage(userId, new Pageable(friendsCurrentPage, pageSize));
            }
            friendsModel.setAll(StreamSupport.stream(page.getElementsOnPage().spliterator(), false).toList());
            updatePageBar(friendsCurrentPage, totalPages, friendsPageLabel, prevFriendsBtn, nextFriendsBtn);
        } catch (ValidationException | RepositoryException | IllegalArgumentException | UnsupportedOperationException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    private void updatePageBar(int currentPage, int totalPages, Label label, Button prevBtn, Button nextBtn) {
        int displayedPage = totalPages == 0 ? 0 : currentPage + 1;
        label.setText("Pagina " + displayedPage + " din " + totalPages);
        prevBtn.setDisable(currentPage <= 0);
        nextBtn.setDisable(currentPage + 1 >= totalPages);
    }

    private void loadPendingRequests(Long userId) {
        try {
            requestsModel.setAll(cererePrietenieService.getPendingRequestsForUser(userId));
        } catch (RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    private void loadTargetUsers() {
        try {
            targetUsersModel.setAll(StreamSupport.stream(userService.getAllUsers().spliterator(), false).toList());
        } catch (RepositoryException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    @FXML
    private void handlePrevUsersPage() {
        if (usersCurrentPage > 0) {
            usersCurrentPage--;
            loadUsersPage();
        }
    }

    @FXML
    private void handleNextUsersPage() {
        usersCurrentPage++;
        loadUsersPage();
    }

    @FXML
    private void handlePrevFriendsPage() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected != null && friendsCurrentPage > 0) {
            friendsCurrentPage--;
            loadFriendsPage(selected.getId());
        }
    }

    @FXML
    private void handleNextFriendsPage() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            friendsCurrentPage++;
            loadFriendsPage(selected.getId());
        }
    }

    @FXML
    private void handleAddUser() {
        openEditUserDialog(null);
    }

    @FXML
    private void handleEditUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showErrorMessage(getStage(), "Selectati un utilizator pentru editare.");
            return;
        }
        openEditUserDialog(selected);
    }

    @FXML
    private void handleDeleteUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showErrorMessage(getStage(), "Selectati un utilizator pentru stergere.");
            return;
        }
        boolean confirmed = MessageAlert.showConfirmMessage(getStage(), "Confirmare stergere",
                "Sigur doriti sa stergeti utilizatorul " + selected.getFirstName() + " " + selected.getLastName() + "?");
        if (!confirmed) {
            return;
        }
        try {
            userService.deleteUser(selected.getId());
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    @FXML
    private void handleDeleteFriendship() {
        User selectedUser = usersTable.getSelectionModel().getSelectedItem();
        User selectedFriend = friendsTable.getSelectionModel().getSelectedItem();
        if (selectedUser == null || selectedFriend == null) {
            MessageAlert.showErrorMessage(getStage(), "Selectati un utilizator si un prieten din lista.");
            return;
        }
        try {
            friendshipService.deleteFriendship(selectedUser.getId(), selectedFriend.getId());
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    @FXML
    private void handleAcceptRequest() {
        respondToSelectedRequest(StatusCerere.APPROVED);
    }

    @FXML
    private void handleRejectRequest() {
        respondToSelectedRequest(StatusCerere.REJECTED);
    }

    private void respondToSelectedRequest(StatusCerere decision) {
        User selectedUser = usersTable.getSelectionModel().getSelectedItem();
        CererePrietenie selectedRequest = requestsTable.getSelectionModel().getSelectedItem();
        if (selectedUser == null || selectedRequest == null) {
            MessageAlert.showErrorMessage(getStage(), "Selectati o cerere de prietenie din tabel.");
            return;
        }
        try {
            cererePrietenieService.respondToRequest(selectedRequest.getId(), selectedUser.getId(), decision);
            String statusText = decision == StatusCerere.APPROVED ? "acceptata" : "respinsa";
            MessageAlert.showInfoMessage(getStage(), "Cerere actualizata", "Cererea de prietenie a fost " + statusText + ".");
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    @FXML
    private void handleSendRequest() {
        User sender = usersTable.getSelectionModel().getSelectedItem();
        User recipient = targetUserComboBox.getSelectionModel().getSelectedItem();
        if (sender == null || recipient == null) {
            MessageAlert.showErrorMessage(getStage(), "Selectati utilizatorul expeditor si destinatarul.");
            return;
        }
        try {
            cererePrietenieService.sendFriendRequest(sender.getId(), recipient.getId());
            MessageAlert.showInfoMessage(getStage(), "Cerere trimisa",
                    "Cererea catre " + recipient.getFirstName() + " " + recipient.getLastName() + " a fost trimisa.");
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    /**
     * Opens the modal reports and statistics window for the currently selected user. //
     */
    @FXML
    private void handleOpenReports() {
        try {
            FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource("/resources/ui/rapoarte-view.fxml"));
            Stage dialogStage = new Stage();
            dialogStage.setTitle("Rapoarte si Statistici");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(getStage());
            dialogStage.setScene(new Scene(loader.load()));

            RapoarteController controller = loader.getController();
            User selectedUser = usersTable.getSelectionModel().getSelectedItem();
            controller.setService(raportService, dialogStage, selectedUser);
            dialogStage.showAndWait();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(getStage(), "Nu s-a putut deschide fereastra de rapoarte: " + e.getMessage());
        }
    }

    private void openEditUserDialog(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource("/resources/ui/edit-user-view.fxml"));
            Stage dialogStage = new Stage();
            dialogStage.setTitle(user == null ? "Adauga utilizator" : "Editeaza utilizator");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(getStage());
            dialogStage.setScene(new Scene(loader.load()));

            EditUserController controller = loader.getController();
            controller.setService(userService, dialogStage, user);
            dialogStage.showAndWait();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(getStage(), "Nu s-a putut deschide fereastra de editare: " + e.getMessage());
        }
    }

    private Stage getStage() {
        return (Stage) usersTable.getScene().getWindow();
    }
}