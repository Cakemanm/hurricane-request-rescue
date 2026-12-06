package com.controllers;

import java.io.IOException;
import java.util.ArrayList;

import com.model.ReliefFacade;
import com.model.Request;
import com.model.User;
import com.relief.App;

import javafx.fxml.FXML;
import javafx.scene.layout.VBox;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;

public class MyRequestsController {
    @FXML
    private VBox requestContainer;
    ReliefFacade reliefFacade = ReliefFacade.getInstance();
    User user = reliefFacade.getCurrentUser();

    @FXML
    void initialize() throws IOException {
        if (user == null) {
            user = reliefFacade.getUser("kyled");
        }
        requestContainer.getChildren().clear();
        ArrayList<Request> requests = user.getRequests();

        // Checked before the loop: inside the loop it could never run for an empty list
        if (requests == null || requests.isEmpty()) {
            Label message = new Label("You don't have any requests tied to this account.");
            message.setWrapText(true);
            message.setStyle("-fx-text-fill: #8eb5d8;");
            requestContainer.getChildren().add(message);
            return;
        }

        for (Request request : requests) {
            FXMLLoader loader = new FXMLLoader(
            getClass().getResource("/com/relief/helper-files/request-card-personal.fxml"));
            VBox card = loader.load();
            card.setMinWidth(0);
            card.setMaxWidth(Double.MAX_VALUE);

            RequestCardPersonalController requestCard = loader.getController();
            requestCard.setRequest(request);

            // Added once (it used to be added twice, which threw "duplicate children added")
            requestContainer.getChildren().add(card);
        }
    }

    @FXML
    void home() throws IOException {
        App.setRoot("home");
    }

    @FXML
    void backHome() throws IOException {
        App.setRoot(ReliefFacade.backScreen);
    }

    @FXML
    void backMenu() throws IOException {
        App.setRoot(ReliefFacade.backScreen);
    }
}
