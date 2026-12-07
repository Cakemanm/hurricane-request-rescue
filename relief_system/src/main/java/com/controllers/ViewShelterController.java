package com.controllers;

import java.io.IOException;

import com.location.Coordinates;
import com.location.MapTools;
import com.model.ReliefFacade;
import com.model.Shelter;
import com.model.ShelterType;
import com.model.User;
import com.relief.App;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class ViewShelterController {

    @FXML private Label shelterNameLabel;
    @FXML private Label addressLabel;
    @FXML private Label openSpacesLabel;
    @FXML private Label driveTimeLabel;
    @FXML private Button checkInButton;
    @FXML private Button homeButton;
    @FXML private VBox accommodationsList;
    @FXML private Label statusMessageLabel;

    private final ReliefFacade facade = ReliefFacade.getInstance();
    private Shelter shelter;
    private User user;

    @FXML
    private void initialize() {
        user = facade.getCurrentUser();
        shelter = facade.getSelectedShelter();

        if (shelter == null && !facade.getShelters().isEmpty()) {
            shelter = facade.getShelters().get(0);
        }
        if (shelter == null) {
            Platform.runLater(() -> navigate("browseshelters"));
            return;
        }

        shelterNameLabel.setText(shelter.getName());
        addressLabel.setText(shelter.getAddress() != null ? shelter.getAddress().toString() : "Address unavailable");
        openSpacesLabel.setText(String.valueOf(shelter.getAvailableSpaces()));

        accommodationsList.getChildren().setAll(
                row("Disability accessible", shelter.hasType(ShelterType.DISABILITY_ACCESSIBLE)),
                row("Medical staff on site", shelter.hasType(ShelterType.MEDICAL_STAFF)),
                row("Pet friendly", shelter.hasType(ShelterType.PET_FRIENDLY))
        );

        if (user != null && shelter.equals(user.getShelter())) {
            checkInButton.setText("Checked In Here");
            checkInButton.setDisable(true);
        }

        loadDriveTime();
    }

    private Label row(String label, boolean hasIt) {
        Label item = new Label((hasIt ? "✓  " : "✕  ") + label);
        item.getStyleClass().add("body-text");
        return item;
    }

    private void loadDriveTime() {
        if (user == null || user.getAddress() == null || shelter.getAddress() == null) {
            driveTimeLabel.setText("N/A");
            return;
        }
        Task<Integer> task = new Task<>() {
            @Override
            protected Integer call() throws Exception {
                MapTools maps = MapTools.getInstance();
                Coordinates start = maps.getCoordinates(user.getAddress());
                Coordinates end = maps.getCoordinates(shelter.getAddress());
                return (int) Math.round(maps.getDrivingTime(start, end) / 60.0);
            }
        };
        task.setOnSucceeded(e -> driveTimeLabel.setText(task.getValue() + " min"));
        task.setOnFailed(e -> driveTimeLabel.setText("N/A"));
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    @FXML
    void handleCheckIn(ActionEvent event) {
        if (user == null) {
            statusMessageLabel.setText("Log in first to sign up for a shelter.");
            return;
        }
        Shelter joined = facade.signUpForShelter(shelter.getName());
        if (joined != null) {
            openSpacesLabel.setText(String.valueOf(joined.getAvailableSpaces()));
            checkInButton.setText("Checked In Here");
            checkInButton.setDisable(true);
            statusMessageLabel.setText("Checked in to " + joined.getName() + "!");
        } else {
            statusMessageLabel.setText("Could not check in to this shelter.");
        }
    }

    @FXML
    void handleBack(ActionEvent event) {
        navigate("browseshelters");
    }

    @FXML
    void home(ActionEvent event) {
        navigate("home");
    }

    private void navigate(String page) {
        try {
            App.setRoot(page);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}