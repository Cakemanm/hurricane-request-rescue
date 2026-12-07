package com.controllers;

import java.io.IOException;

import com.model.ReliefFacade;
import com.model.Skill;
import com.model.User;
import com.relief.App;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

/**
 * Side menu. Works two ways:
 *  - as a drawer slid in by HomeController (setOnClose is called), or
 *  - as a full screen via App.setRoot("menu") from other pages' Back buttons.
 */
public class MenuController {

    @FXML private Label nameOfUser;
    @FXML private Label roleOfUser;

    @FXML private Button homeButton;
    @FXML private Button requestsButton;
    @FXML private Button sheltersButton;
    @FXML private Button mapButton;
    @FXML private Button settingsButton;
    @FXML private Button findRequestsButton;

    private final ReliefFacade reliefFacade = ReliefFacade.getInstance();

    /** Set when the menu is a drawer; null when it is a full screen. */
    private Runnable onClose;

    @FXML
    private void initialize() {
        User user = reliefFacade.getCurrentUser();
        if (user == null) {
            nameOfUser.setText("Not logged in");
            roleOfUser.setText("");
            return;
        }

        nameOfUser.setText(user.getFullName());
        if (user.getSkills().contains(Skill.SHELTER_STAFF)) {
            roleOfUser.setText("Shelter staff");

        } else if (user.isVolunteer()) {
            roleOfUser.setText("Volunteer");
        } else {
            roleOfUser.setText("@" + user.getUsername());
        }

        if (user.isVolunteer()) {
            findRequestsButton.setVisible(true);
            findRequestsButton.setManaged(true);
        } else {
            findRequestsButton.setVisible(false);
            findRequestsButton.setManaged(false);
        }
    }

    /** Called by the page that opened the menu as a drawer. */
    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    /**
     * Highlights the menu item for the current page.
     * @param page "home", "my-requests", "browseshelters", "mapview" or "settings"
     */
    public void setActivePage(String page) {
        Button active = null;
        if ("home".equals(page)) {
            active = homeButton;
        } else if ("my-requests".equals(page)) {
            active = requestsButton;
        } else if ("browseshelters".equals(page)) {
            active = sheltersButton;
        } else if ("mapview".equals(page)) {
            active = mapButton;
        } else if ("settings".equals(page)) {
            active = settingsButton;
        }
        if (active != null && !active.getStyleClass().contains("active")) {
            active.getStyleClass().add("active");
        }
    }

    @FXML
    void close(ActionEvent event) throws IOException {
        if (onClose != null) {
            onClose.run();          // slide the drawer away
        } else {
            App.setRoot("home");    // full-screen menu: go home
        }
    }

    @FXML
    void home(ActionEvent event) throws IOException {
        ReliefFacade.backScreen = "menu";
        App.setRoot("home");
    }

    @FXML
    void myRequests(ActionEvent event) throws IOException {
        ReliefFacade.backScreen = "home";
        App.setRoot("my-requests");
    }

    @FXML
    void shelters(ActionEvent event) throws IOException {
        ReliefFacade.backScreen = "home";
        App.setRoot("browseshelters");
    }

    @FXML
    void map(ActionEvent event) throws IOException {
        ReliefFacade.backScreen = "home";
        App.setRoot("mapview");
    }

    @FXML
    void settings(ActionEvent event) throws IOException {
        ReliefFacade.backScreen = "home";
        App.setRoot("settings");
    }

    /** Disabled in menu.fxml until a create-request page exists. */
    @FXML
    void createRequest(ActionEvent event) throws IOException {
        ReliefFacade.backScreen = "home";
        App.setRoot("create-request");
    }

    @FXML
    void logout(ActionEvent event) throws IOException {
        reliefFacade.logout(); // also saves users, shelters and requests
        App.setRoot("welcome");
    }

    @FXML 
    void findRequests(ActionEvent event) throws IOException {
        ReliefFacade.backScreen = "home";
        App.setRoot("view-requests");
    }
}
