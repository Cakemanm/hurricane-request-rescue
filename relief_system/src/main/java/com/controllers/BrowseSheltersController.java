package com.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.location.Address;
import com.location.Coordinates;
import com.location.MapTools;
import com.model.ReliefFacade;
import com.model.Shelter;
import com.model.ShelterList;
import com.model.ShelterType;
import com.model.User;
import com.relief.App;

import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.VBox;

/**
 * Lists shelters that fit the user's household, sorted by drive time.
 *
 * Drive times come from web requests (MapTools), so they are looked up on a
 * background thread. Doing them on the UI thread froze the window, and the
 * old closest-first sorting made ~100 requests, which also hit the routing
 * service's rate limit and made the page fail to load.
 */
public class BrowseSheltersController {
    @FXML private ToggleButton petFriendlyButton;
    @FXML private ToggleButton medicalButton;
    @FXML private ToggleButton accessibleButton;
    @FXML private VBox shelterContainer;

    boolean needsMedicalStaff = false;
    boolean needsPetFriendly = false;
    boolean needsAccessibility = false;
    ReliefFacade reliefFacade = ReliefFacade.getInstance();
    User user = reliefFacade.getCurrentUser();
    int groupSize = 1;
    ShelterList shelterList = ShelterList.getInstance();

    /** Increases with every search so results from an older, slower search are ignored. */
    private int loadId = 0;

    /** A shelter and its drive time from the user's address (null if it couldn't be found). */
    private static class ShelterResult {
        final Shelter shelter;
        final Integer minutes;

        ShelterResult(Shelter shelter, Integer minutes) {
            this.shelter = shelter;
            this.minutes = minutes;
        }
    }

    @FXML
    void initialize() {
        if (user == null) {
            user = reliefFacade.getUser("kyled");
        }
        groupSize = user.getHouseholdSize();

        updateCriteriaButton(petFriendlyButton, "Pet Friendly");
        updateCriteriaButton(medicalButton, "Medical Staff");
        updateCriteriaButton(accessibleButton, "Accessible");

        showFilteredShelters();
    }

    /** Shelters with room for the household that match the selected filters. */
    private void showFilteredShelters() {
        loadShelters(shelterList.filterShelters(groupSize, needsMedicalStaff, needsPetFriendly, needsAccessibility));
    }

    /** Looks up drive times in the background, then shows the cards nearest first. */
    private void loadShelters(ArrayList<Shelter> shelters) {
        int requestId = ++loadId;

        if (shelters == null || shelters.isEmpty()) {
            showMessage("No shelters match your criteria. Try changing your filters.");
            return;
        }

        showMessage("Finding drive times from your address...");

        List<Shelter> toLoad = new ArrayList<>(shelters);
        Address home = user.getAddress();

        Task<List<ShelterResult>> task = new Task<>() {
            @Override
            protected List<ShelterResult> call() {
                return withDrivingTimes(home, toLoad);
            }
        };

        task.setOnSucceeded(event -> {
            if (requestId == loadId) {
                displayShelters(task.getValue());
            }
        });

        task.setOnFailed(event -> {
            if (requestId == loadId) {
                task.getException().printStackTrace();
                showMessage("Could not load shelters. Please try again.");
            }
        });

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Runs on the background thread. One drive-time lookup per shelter
     * (MapTools caches them, so changing filters doesn't repeat requests).
     * Shelters whose drive time can't be found are still listed, last.
     */
    private static List<ShelterResult> withDrivingTimes(Address home, List<Shelter> shelters) {
        MapTools maps = MapTools.getInstance();

        Coordinates start = null;
        try {
            start = maps.getCoordinates(home);
        } catch (Exception e) {
            System.out.println("Could not find coordinates for your address: " + e.getMessage());
        }

        List<ShelterResult> results = new ArrayList<>();
        for (Shelter shelter : shelters) {
            Integer minutes = null;
            if (start != null) {
                try {
                    // getDrivingTime returns SECONDS
                    double seconds = maps.getDrivingTime(start, maps.getCoordinates(shelter.getAddress()));
                    minutes = (int) Math.round(seconds / 480.0);
                } catch (Exception e) {
                    System.out.println("No drive time for " + shelter.getName() + ": " + e.getMessage());
                }
            }
            results.add(new ShelterResult(shelter, minutes));
        }

        results.sort(Comparator.comparingInt(r -> r.minutes == null ? Integer.MAX_VALUE : r.minutes));
        return results;
    }

    /** Runs on the UI thread once drive times are ready. */
    private void displayShelters(List<ShelterResult> results) {
        shelterContainer.getChildren().clear();

        boolean anyDriveTimes = results.stream().anyMatch(r -> r.minutes != null);
        if (!anyDriveTimes) {
            Label notice = messageLabel("Drive times are unavailable right now, so shelters aren't sorted by distance.");
            shelterContainer.getChildren().add(notice);
        }

        for (ShelterResult result : results) {
            Shelter shelter = result.shelter;
            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/com/relief/helper-files/shelter-card.fxml"));
                VBox card = loader.load();
                ShelterCardController controller = loader.getController();

        controller.setData(
        shelter,
        result.minutes == null ? "Drive time unavailable" : result.minutes + " min drive",
        shelter.getAvailableSpaces(),
        shelter.hasType(ShelterType.PET_FRIENDLY),
        shelter.hasType(ShelterType.MEDICAL_STAFF),
        shelter.hasType(ShelterType.DISABILITY_ACCESSIBLE));

// Make the card clickable to open the individual shelter page
card.setStyle(card.getStyle() + "; -fx-cursor: hand;");
card.setOnMouseClicked(e -> {
    reliefFacade.setSelectedShelter(shelter);
    try {
        App.setRoot("viewshelter");
    } catch (IOException ex) {
        ex.printStackTrace();
    }
});

shelterContainer.getChildren().add(card);

                controller.setData(
                        shelter.getName(),
                        result.minutes == null ? "Drive time unavailable" : result.minutes + " min drive",
                        shelter.getAvailableSpaces(),
                        shelter.hasType(ShelterType.PET_FRIENDLY),
                        shelter.hasType(ShelterType.MEDICAL_STAFF),
                        shelter.hasType(ShelterType.DISABILITY_ACCESSIBLE));

                shelterContainer.getChildren().add(card);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void showMessage(String text) {
        shelterContainer.getChildren().setAll(messageLabel(text));
    }

    private Label messageLabel(String text) {
        Label message = new Label(text);
        message.setWrapText(true);
        message.setStyle("-fx-text-fill: #8eb5d8;");
        return message;
    }

    @FXML
    void toggleMedicalStaff(ActionEvent event) {
        needsMedicalStaff = !needsMedicalStaff;
        updateCriteriaButton(medicalButton, "Medical Staff");
        showFilteredShelters();
    }

    @FXML
    void togglePetFriendly(ActionEvent event) {
        needsPetFriendly = !needsPetFriendly;
        updateCriteriaButton(petFriendlyButton, "Pet Friendly");
        showFilteredShelters();
    }

    @FXML
    void toggleAccessibility(ActionEvent event) {
        needsAccessibility = !needsAccessibility;
        updateCriteriaButton(accessibleButton, "Accessible");
        showFilteredShelters();
    }

    @FXML
    void search(ActionEvent event) {
        String searchKey = ((TextField) event.getSource()).getText().trim();
        if (searchKey.isEmpty()) {
            showFilteredShelters();   // empty search: back to the filtered list
        } else {
            loadShelters(shelterList.searchSheltersByName(searchKey));
        }
    }

    @FXML
    void home(ActionEvent event) throws IOException {
        App.setRoot("home");
    }

    @FXML
    void backHome(ActionEvent event) throws IOException {
        App.setRoot(ReliefFacade.backScreen);
    }

    @FXML
    void menu(ActionEvent event) throws IOException {
        App.setRoot("menu");
    }

    private void updateCriteriaButton(ToggleButton button, String title) {
        boolean selected = button.isSelected();

        button.setText((selected ? "- " : "+ ") + title);

        String background = selected ? "#254b82" : "#181b1b";
        String textColor = selected ? "#ffffff" : "#8eb5d8";

        button.setStyle(
            "-fx-background-color: " + background + ";" +
            "-fx-text-fill: " + textColor + ";" +
            "-fx-background-radius: 18;" +
            "-fx-font-size: 15;" +
            "-fx-cursor: hand;"
        );
    }
}