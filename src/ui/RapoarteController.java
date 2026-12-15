package ui;

import domain.FriendSuggestion;
import domain.HistoryItem;
import domain.MonthlyFriendshipStat;
import domain.StatusStat;
import domain.User;
import domain.UserStat;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import repository.RepositoryException;
import service.RaportService;
import validators.ValidationException;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Controller for the Reports and Statistics window displaying on-demand reports (R1-R4)
 * across dedicated tabs using {@link RaportService}.
 */
public class RapoarteController {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML private Label currentUserLabel;

    // R1 controls
    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private TableView<HistoryItem> historyTable;
    @FXML private TableColumn<HistoryItem, String> histDateCol;
    @FXML private TableColumn<HistoryItem, String> histTypeCol;
    @FXML private TableColumn<HistoryItem, String> histUserCol;
    @FXML private TableColumn<HistoryItem, String> histStatusCol;

    // R2 controls
    @FXML private Spinner<Integer> topNSpinner;
    @FXML private TableView<UserStat> topUsersTable;
    @FXML private TableColumn<UserStat, Long> topUserIdCol;
    @FXML private TableColumn<UserStat, String> topFirstNameCol;
    @FXML private TableColumn<UserStat, String> topLastNameCol;
    @FXML private TableColumn<UserStat, Long> topFriendsCountCol;

    // R3 controls
    @FXML private TableView<FriendSuggestion> suggestionsTable;
    @FXML private TableColumn<FriendSuggestion, Long> sugUserIdCol;
    @FXML private TableColumn<FriendSuggestion, String> sugFirstNameCol;
    @FXML private TableColumn<FriendSuggestion, String> sugLastNameCol;
    @FXML private TableColumn<FriendSuggestion, Long> sugMutualCountCol;

    // R4 controls
    @FXML private PieChart requestsPieChart;
    @FXML private BarChart<String, Number> monthlyFriendshipsBarChart;
    @FXML private CategoryAxis monthAxis;
    @FXML private NumberAxis countAxis;

    private final ObservableList<HistoryItem> historyModel = FXCollections.observableArrayList();
    private final ObservableList<UserStat> topUsersModel = FXCollections.observableArrayList();
    private final ObservableList<FriendSuggestion> suggestionsModel = FXCollections.observableArrayList();

    private RaportService raportService;
    private Stage dialogStage;
    private User currentUser;

    /**
     * Initializes table cell value factories and default spinner bounds.
     */
    @FXML
    public void initialize() {
        histDateCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().date().format(DATE_TIME_FORMATTER)));
        histTypeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().type()));
        histUserCol.setCellValueFactory(c -> {
            User other = c.getValue().otherUser();
            return new SimpleStringProperty(other.getFirstName() + " " + other.getLastName() + " (ID: " + other.getId() + ")");
        });
        histStatusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().status()));
        historyTable.setItems(historyModel);

        topNSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(-100, 100, 5));
        topUserIdCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().user().getId()));
        topFirstNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().user().getFirstName()));
        topLastNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().user().getLastName()));
        topFriendsCountCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().nrPrieteni()));
        topUsersTable.setItems(topUsersModel);

        sugUserIdCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().user().getId()));
        sugFirstNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().user().getFirstName()));
        sugLastNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().user().getLastName()));
        sugMutualCountCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().commonFriendsCount()));
        suggestionsTable.setItems(suggestionsModel);
    }

    /**
     * Injects the report service, modal stage, and currently selected user.
     *
     * @param raportService the service calculating analytical reports
     * @param dialogStage   the stage hosting the reports view
     * @param currentUser   the user selected in the main window, or {@code null} if none is selected
     */
    public void setService(RaportService raportService, Stage dialogStage, User currentUser) {
        this.raportService = raportService;
        this.dialogStage = dialogStage;
        this.currentUser = currentUser;

        if (currentUser != null) {
            currentUserLabel.setText("Utilizator curent: " + currentUser.getFirstName() + " " + currentUser.getLastName()
                    + " (ID: " + currentUser.getId() + ")");
        } else {
            currentUserLabel.setText("Utilizator curent: niciun utilizator selectat");
        }
    }

    /**
     * Generates report R1 (chronological activity history within the selected date range).
     * Displays an alert via {@link MessageAlert} when dates are invalid or no records exist.
     */
    @FXML
    private void handleGenerateR1() {
        try {
            Long userId = currentUser != null ? currentUser.getId() : null;
            List<HistoryItem> items = raportService.getUserHistory(
                    userId,
                    fromDatePicker.getValue(),
                    toDatePicker.getValue()
            );
            historyModel.setAll(items);
            if (items.isEmpty()) {
                MessageAlert.showInfoMessage(dialogStage, "Raport gol",
                        "Nu exista prietenii sau cereri in perioada selectata.");
            }
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            historyModel.clear();
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        }
    }

    /**
     * Generates report R2 (top N users ranked by friend count and alphabetically on ties).
     */
    @FXML
    private void handleGenerateR2() {
        try {
            int topN = parseTopN();
            List<UserStat> stats = raportService.getTopUsersByFriends(topN);
            topUsersModel.setAll(stats);
            if (stats.isEmpty()) {
                MessageAlert.showInfoMessage(dialogStage, "Raport gol",
                        "Nu exista utilizatori inregistrati in retea.");
            }
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            topUsersModel.clear();
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        }
    }

    /**
     * Generates report R3 (friend-of-friend suggestions ordered descending by mutual friend count).
     */
    @FXML
    private void handleGenerateR3() {
        try {
            Long userId = currentUser != null ? currentUser.getId() : null;
            List<FriendSuggestion> suggestions = raportService.getFriendSuggestions(userId);
            suggestionsModel.setAll(suggestions);
            if (suggestions.isEmpty()) {
                MessageAlert.showInfoMessage(dialogStage, "Raport gol",
                        "Nu exista sugestii de prietenie pentru utilizatorul selectat.");
            }
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            suggestionsModel.clear();
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        }
    }

    /**
     * Generates report R4 (request counts by status in a {@link PieChart}
     * and monthly new friendships in a {@link BarChart}).
     */
    @FXML
    private void handleGenerateR4() {
        try {
            Long userId = currentUser != null ? currentUser.getId() : null;
            List<StatusStat> statusStats = raportService.getRequestStatsByStatus(userId);
            List<MonthlyFriendshipStat> monthlyStats = raportService.getNewFriendshipsByMonth(userId);

            long totalRequests = statusStats.stream().mapToLong(StatusStat::count).sum();

            ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList(
                    statusStats.stream()
                            .filter(s -> s.count() > 0)
                            .map(s -> new PieChart.Data(s.status().name() + " (" + s.count() + ")", s.count()))
                            .toList()
            );
            requestsPieChart.setData(pieData);

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Prietenii noi");
            series.getData().setAll(
                    monthlyStats.stream()
                            .map(stat -> new XYChart.Data<String, Number>(stat.month().toString(), stat.count()))
                            .toList()
            );
            monthlyFriendshipsBarChart.getData().setAll(series);

            if (totalRequests == 0 && monthlyStats.isEmpty()) {
                MessageAlert.showInfoMessage(dialogStage, "Raport gol",
                        "Utilizatorul selectat nu are cereri de prietenie sau prietenii inregistrate.");
            }
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            requestsPieChart.getData().clear();
            monthlyFriendshipsBarChart.getData().clear();
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        }
    }

    /**
     * Closes the reports dialog window.
     */
    @FXML
    private void handleClose() {
        dialogStage.close();
    }

    private int parseTopN() throws ValidationException {
        String text = topNSpinner.getEditor().getText();
        if (text == null || text.trim().isEmpty()) {
            throw new ValidationException("Introduceti un numar valid pentru N.");
        }
        try {
            int value = Integer.parseInt(text.trim());
            if (value <= 0) {
                throw new ValidationException("Numarul N trebuie sa fie mai mare decat 0.");
            }
            topNSpinner.getValueFactory().setValue(value);
            return value;
        } catch (NumberFormatException e) {
            throw new ValidationException("Numarul N trebuie sa fie un numar intreg valid.");
        }
    }
}