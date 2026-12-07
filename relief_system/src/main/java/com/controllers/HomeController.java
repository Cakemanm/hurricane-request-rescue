package com.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import com.location.Address;
import com.model.FamilyMember;
import com.model.Hurricane;
import com.model.ReliefFacade;
import com.model.Request;
import com.model.RequestFeed;
import com.model.RequestStatus;
import com.model.RequestType;
import com.model.Shelter;
import com.model.ShelterType;
import com.model.Skill;
import com.model.User;
import com.relief.App;

/**
 * Home dashboard. Shows a storm alert for the user's ZIP code, the user's
 * requests, matching requests for volunteers, their shelter and household,
 * and big shortcut tiles. The menu button slides menu.fxml in over the page.
 */
public class HomeController {

    /** How many request rows to show on each card before "View all". */
    private static final int ROWS_PER_CARD = 3;

    @FXML
    private StackPane rootStack;

    @FXML
    private Label greetingLabel;
    @FXML
    private Label roleLabel;

    @FXML
    private VBox stormCard;
    @FXML
    private Label stormTitle;
    @FXML
    private Label stormDetails;
    @FXML
    private Label stormConditions;

    @FXML
    private VBox volunteerCard;
    @FXML
    private Label matchesSummary;
    @FXML
    private VBox matchesList;

    @FXML
    private Label requestsSummary;
    @FXML
    private VBox requestsList;

    @FXML
    private Label shelterHeading;
    @FXML
    private Label shelterName;
    @FXML
    private Label shelterDetails;
    @FXML
    private HBox shelterStats;
    @FXML
    private Button shelterButton;

    @FXML
    private Label householdSummary;
    @FXML
    private Label householdDetails;

    private final ReliefFacade facade = ReliefFacade.getInstance();
    private User user;

    /** The open side menu (dimmed backdrop + drawer), or null when closed. */
    private StackPane menuOverlay;

    @FXML
    private void initialize() {
        user = facade.getCurrentUser();

        if (user == null) {
            // Nobody is logged in, so send them back to the welcome screen.
            // runLater: the scene root can't be swapped while this page is still loading.
            Platform.runLater(() -> navigate("welcome"));
            return;
        }

        showGreeting();
        showStormAlert();
        showVolunteerMatches();
        showRequests();
        showShelter();
        showHousehold();
        ReliefFacade.backScreen = "home";
    }

    // =====================================================================
    // Dashboard sections
    // =====================================================================

    private void showGreeting() {
        greetingLabel.setText("Hi, " + user.getFirstName() + "!");

        if (isShelterStaff()) {
            Shelter shelter = user.getShelter();
            roleLabel.setText("Shelter staff" + (shelter != null ? " at " + shelter.getName() : ""));
        } else if (user.isVolunteer()) {
            List<String> labels = new ArrayList<>();
            for (Skill skill : user.getSkills()) {
                labels.add(skill.label);
            }
            roleLabel.setText("Volunteer · " + String.join(", ", labels));
        } else {
            roleLabel.setText("Household account · @" + user.getUsername());
        }
    }

    /**
     * Shows the first active hurricane whose affected ZIP codes include the user's
     * ZIP.
     */
    private void showStormAlert() {
        Integer zip = zipOf(user.getAddress());

        Hurricane local = null;
        int activeElsewhere = 0;
        for (Hurricane hurricane : facade.getStormStatus()) {
            if (!hurricane.getActive()) {
                continue;
            }
            if (zip != null && hurricane.getAffectedAreas().contains(zip)) {
                local = hurricane;
                break;
            }
            activeElsewhere++;
        }

        stormCard.getStyleClass().removeAll("alert-card", "calm-card");

        if (local != null) {
            stormCard.getStyleClass().add("alert-card");
            stormTitle.getStyleClass().setAll("label", "alert-title");
            stormTitle.setText("Hurricane " + local.getName() + " is affecting your area");
            stormDetails.setText("Category " + local.getCategory()
                    + "  ·  " + local.getWindSpeed() + " mph winds"
                    + "  ·  about " + Math.round(local.getSize()) + " miles wide");
            stormConditions.setText(local.getConditions());
            setShown(stormDetails, true);
            setShown(stormConditions, local.getConditions() != null && !local.getConditions().isBlank());
        } else {
            stormCard.getStyleClass().add("calm-card");
            stormTitle.getStyleClass().setAll("label", "calm-text");
            stormTitle.setText(zip == null
                    ? "No storm alerts"
                    : "No active storm alerts for " + user.getAddress().getZip());
            stormDetails.setText(activeElsewhere + " active storm" + (activeElsewhere == 1 ? " is" : "s are")
                    + " being tracked in other areas.");
            setShown(stormDetails, activeElsewhere > 0);
            setShown(stormConditions, false);
        }
    }

    /**
     * Volunteers see open requests whose types need one of their skills, highest
     * priority first.
     */
    private void showVolunteerMatches() {
        boolean volunteer = user.isVolunteer();
        setShown(volunteerCard, volunteer);
        if (!volunteer) {
            return;
        }

        List<Request> matches = new ArrayList<>();
        for (Request request : RequestFeed.getInstance().getRequests()) {
            boolean open = request.getStatus() == RequestStatus.PENDING
                    || request.getStatus() == RequestStatus.BACKUP_REQUESTED;
            if (open && request.getRequester() != user && needsMySkills(request)) {
                matches.add(request);
            }
        }
        matches.sort(Comparator.comparingInt(Request::getRequestPriority).reversed());

        matchesList.getChildren().clear();
        if (matches.isEmpty()) {
            matchesSummary.setText("No open requests need your skills right now.");
            return;
        }

        matchesSummary.setText(matches.size() + " open request" + (matches.size() == 1 ? " needs" : "s need")
                + " your skills. Highest priority first:");
        for (Request request : matches.subList(0, Math.min(ROWS_PER_CARD, matches.size()))) {
            matchesList.getChildren().add(requestRow(request));
        }
    }

    /** The user's own requests (made or responding to) that are still open. */
    private void showRequests() {
        List<Request> mine = user.getRequests();
        List<Request> open = new ArrayList<>();
        for (Request request : mine) {
            if (request.getStatus() != RequestStatus.COMPLETED && request.getStatus() != RequestStatus.CANCELED) {
                open.add(request);
            }
        }
        open.sort(Comparator.comparingInt(Request::getRequestPriority).reversed());

        requestsList.getChildren().clear();
        if (mine.isEmpty()) {
            requestsSummary.setText("You haven't made or taken any requests yet.");
            return;
        }

        int closed = mine.size() - open.size();
        requestsSummary.setText(open.size() + " open  ·  " + closed + " closed");
        for (Request request : open.subList(0, Math.min(ROWS_PER_CARD, open.size()))) {
            requestsList.getChildren().add(requestRow(request));
        }
    }

    private void showShelter() {
        Shelter shelter = user.getShelter();
        shelterStats.getChildren().clear();

        if (shelter == null) {
            shelterHeading.setText("YOUR SHELTER");
            shelterName.setText("Not checked into a shelter");
            shelterDetails.setText("Browse open shelters, sorted by drive time from your address.");
            shelterButton.setText("Find a Shelter");
            setShown(shelterStats, false);
            return;
        }

        shelterButton.setText("Browse Shelters");
        setShown(shelterStats, true);
        shelterName.setText(shelter.getName());

        if (isShelterStaff()) {
            // Scenario: Felix sees capacity, occupancy and open spaces for the shelter he
            // manages
            shelterHeading.setText("SHELTER YOU MANAGE");
            shelterDetails.setText(shelter.getAddress().toString());
            shelterStats.getChildren().addAll(
                    badge(shelter.getOccupancy() + " / " + shelter.getCapacity() + " people", false),
                    badge(shelter.getAvailableSpaces() + " spaces open", false),
                    badge("Pets " + shelter.getPetCount() + " / " + shelter.getPetCapacity(), true));
        } else {
            shelterHeading.setText("YOUR SHELTER");
            shelterDetails.setText("You're checked in here.  " + shelter.getAddress());
            for (ShelterType type : shelter.getShelterTypes()) {
                shelterStats.getChildren().add(badge(pretty(type.name()), true));
            }
        }
    }

    private void showHousehold() {
        int people = user.getHouseholdSize();
        householdSummary.setText(people + (people == 1 ? " person" : " people")
                + (user.hasPet() ? "  ·  1 pet" : ""));

        List<String> names = new ArrayList<>();
        names.add(user.getFullName() + " (you), " + user.getAge());
        for (FamilyMember member : user.getFamilyMembers()) {
            names.add(member.getName() + ", " + member.getAge());
        }
        String details = String.join("\n", names);
        if (user.hasPet()) {
            String pet = user.getPetDescription();
            details += "\nPet: " + (pet == null || pet.isBlank() ? "no description yet" : pet);
        }
        householdDetails.setText(details);
    }

    // =====================================================================
    // Small builders
    // =====================================================================

    /**
     * A clickable row: title, priority and status. Opens the request details page.
     */
    private Button requestRow(Request request) {
        Label title = new Label(request.getTitle());
        title.getStyleClass().add("home-request-title");
        title.setWrapText(true);
        title.setMinWidth(0);
        title.setMaxWidth(Double.MAX_VALUE);
        title.setMinHeight(Region.USE_PREF_SIZE);
        HBox.setHgrow(title, Priority.ALWAYS);

        Label urgency = new Label("Urgency " + request.getRequestPriority());
        urgency.getStyleClass().add("home-request-urgency");
        urgency.setMinWidth(Region.USE_PREF_SIZE);

        HBox header = new HBox(10, title, urgency);
        header.setAlignment(Pos.TOP_LEFT);

        FXMLLoader loader = new FXMLLoader(getClass().getResource(
                "/com/relief/helper-files/request-progress.fxml"));

        Region progress;
        try {
            progress = loader.load();
        } catch (IOException ex) {
            throw new IllegalStateException("Could not load request-progress.fxml", ex);
        }
        progress.getStyleClass().add("compact-request-progress");

        RequestProgressController progressController = loader.getController();
        progressController.setValues(request);

        progress.setMinWidth(0);
        progress.setPrefWidth(0);
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.setMinHeight(Region.USE_PREF_SIZE);

        VBox content = new VBox(14, header, progress);
        content.setFillWidth(true);
        content.setMinWidth(0);
        content.setMouseTransparent(true);

        Button card = new Button();
        card.setGraphic(content);
        card.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        card.setWrapText(true);
        card.setGraphicTextGap(0);
        card.getStyleClass().add("home-request-card");
        card.setMinWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setMinHeight(Region.USE_PREF_SIZE);
        card.setMnemonicParsing(false);
        card.setMinHeight(Region.USE_PREF_SIZE);
card.setMaxHeight(Region.USE_PREF_SIZE);
VBox.setVgrow(card, Priority.NEVER);
        card.setAccessibleText(
                "View request details: " + request.getTitle()
                        + ", " + request.getStatus().label);

        content.prefWidthProperty().bind(
                Bindings.createDoubleBinding(
                        () -> Math.max(0, card.getWidth()
                                - card.getInsets().getLeft()
                                - card.getInsets().getRight()),
                        card.widthProperty(),
                        card.insetsProperty()));

        card.setOnAction(event -> {
            facade.setSelectedRequest(request);
            navigate("expand-request");
        });

        return card;
    }

    private Label badge(String text, boolean muted) {
        Label badge = new Label(text);
        badge.getStyleClass().add("badge");
        if (muted) {
            badge.getStyleClass().add("badge-muted");
        }
        badge.setMinWidth(Region.USE_PREF_SIZE);
        return badge;
    }

    // =====================================================================
    // Side menu (slides in from the left over this page)
    // =====================================================================

    @FXML
    void openMenu(ActionEvent event) throws IOException {
        if (menuOverlay != null) {
            return;
        }

        FXMLLoader loader = new FXMLLoader(App.class.getResource("menu.fxml"));
        Region drawer = loader.load();
        MenuController menuController = loader.getController();
        menuController.setActivePage("home");
        menuController.setOnClose(this::closeMenu);

        // Dimmed backdrop; clicking it closes the menu
        Region scrim = new Region();
        scrim.setStyle("-fx-background-color: rgba(0, 0, 0, 0.5);");
        scrim.setOnMouseClicked(e -> closeMenu());

        StackPane.setAlignment(drawer, Pos.CENTER_LEFT);
        menuOverlay = new StackPane(scrim, drawer);
        rootStack.getChildren().add(menuOverlay);

        double width = drawer.getPrefWidth();
        TranslateTransition slide = new TranslateTransition(Duration.millis(220), drawer);
        slide.setFromX(-width);
        slide.setToX(0);
        FadeTransition fade = new FadeTransition(Duration.millis(220), scrim);
        fade.setFromValue(0);
        fade.setToValue(1);
        slide.play();
        fade.play();
    }

    private void closeMenu() {
        if (menuOverlay == null) {
            return;
        }
        StackPane overlay = menuOverlay;
        menuOverlay = null;

        Node scrim = overlay.getChildren().get(0);
        Region drawer = (Region) overlay.getChildren().get(1);

        TranslateTransition slide = new TranslateTransition(Duration.millis(180), drawer);
        slide.setToX(-drawer.getWidth());
        slide.setOnFinished(e -> rootStack.getChildren().remove(overlay));
        FadeTransition fade = new FadeTransition(Duration.millis(180), scrim);
        fade.setToValue(0);
        slide.play();
        fade.play();
    }

    // =====================================================================
    // Navigation
    // =====================================================================

    @FXML
    void openSettings(ActionEvent event) {
        ReliefFacade.backScreen = "home";
        navigate("settings");
    }

    @FXML
    void openShelters(ActionEvent event) {
        ReliefFacade.backScreen = "home";
        navigate("browseshelters");
    }

    @FXML
    void openMap(ActionEvent event) {
        ReliefFacade.backScreen = "home";
        navigate("mapview");
    }

    @FXML
    void openMyRequests(ActionEvent event) {
        ReliefFacade.backScreen = "home";
        navigate("my-requests");
    }

    private void navigate(String page) {
        try {
            App.setRoot(page);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private boolean isShelterStaff() {
        return user.getSkills().contains(Skill.SHELTER_STAFF);
    }

    private boolean needsMySkills(Request request) {
        for (RequestType type : request.getRequestTypes()) {
            if (user.getSkills().contains(type.skill)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The address's ZIP as a number (Hurricane stores affected areas as Integers).
     */
    private static Integer zipOf(Address address) {
        if (address == null || address.getZip() == null) {
            return null;
        }
        try {
            return Integer.parseInt(address.getZip().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** PET_FRIENDLY -> "Pet friendly" */
    private static String pretty(String enumName) {
        String words = enumName.replace('_', ' ').toLowerCase();
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }
}
