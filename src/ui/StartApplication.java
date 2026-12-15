package ui;

import domain.CererePrietenie;
import domain.Friendship;
import domain.Tuple;
import domain.User;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import repository.Repository;
import repository.RepositoryFactory;
import service.*;
import validators.CererePrietenieValidator;
import validators.FriendshipValidator;
import validators.UserValidator;
import validators.ValidationException;
import validators.Validator;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Main JavaFX application entry point for the social network GUI.
 */
public class StartApplication extends Application {

    private UserService userService;
    private FriendshipService friendshipService;
    private CommunityService communityService;
    private CererePrietenieService cererePrietenieService;
    private RaportService raportService;
    private int pageSize;

    /**
     * Initializes configuration, repositories, and services before launching the UI.
     */
    @Override
    public void init() {
        Properties config = loadConfiguration();
        RepositoryFactory factory = new RepositoryFactory(config);

        Validator<User> baseUserValidator = new UserValidator();
        Validator<User> userValidator = baseUserValidator.andThen(u -> {
            if (u.getFirstName().length() < 2 || u.getLastName().length() < 2) {
                throw new ValidationException("Nume si prenume trebuie sa aiba cel putin 2 caractere");
            }
        });
        Validator<Friendship> friendshipValidator = new FriendshipValidator();
        Validator<CererePrietenie> cerereValidator = new CererePrietenieValidator();

        Repository<Long, User> userRepository = factory.createUserRepository(userValidator);
        Repository<Tuple<Long, Long>, Friendship> friendshipRepository = factory.createFriendshipRepository(friendshipValidator);
        Repository<Long, CererePrietenie> cerereRepository = factory.createCererePrietenieRepository(cerereValidator);

        this.userService = new UserService(userRepository, friendshipRepository);
        this.friendshipService = new FriendshipService(friendshipRepository, userRepository);
        this.communityService = new CommunityService(userRepository, friendshipRepository);
        this.cererePrietenieService = new CererePrietenieService(
                cerereRepository,
                userRepository,
                friendshipRepository,
                friendshipService
        );

        this.raportService = new RaportService(userRepository, friendshipRepository, cerereRepository);

        this.pageSize = Integer.parseInt(config.getProperty("page.size", "3").trim());
        if (this.pageSize <= 0) {
            throw new IllegalArgumentException("Page size must be greater than zero");
        }
    }

    /**
     * Loads the main FXML layout, injects services into {@link MainController}, and displays the primary stage.
     *
     * @param primaryStage the primary window created by the JavaFX runtime
     * @throws IOException if the FXML file cannot be loaded
     */
    @Override
    public void start(Stage primaryStage) throws IOException {
        FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource("/resources/ui/main-view.fxml"));
        Scene scene = new Scene(loader.load());

        MainController controller = loader.getController();
        controller.setServices(userService, friendshipService, cererePrietenieService, raportService, pageSize);

        primaryStage.setTitle("Social Network");
        primaryStage.setMinWidth(950);
        primaryStage.setMinHeight(580);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private Properties loadConfiguration() {
        Properties props = new Properties();
        try (InputStream is = StartApplication.class.getResourceAsStream("/resources/config.properties")) {
            if (is == null) {
                throw new RuntimeException("Fisierul config.properties nu a fost gasit!");
            }
            props.load(is);
        } catch (IOException e) {
            throw new RuntimeException("Eroare la citirea fisierului de configurare", e);
        }
        return props;
    }
}