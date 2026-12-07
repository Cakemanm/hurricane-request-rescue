package com.controllers;

import java.io.IOException;
import java.net.URL;

import com.model.ReliefFacade;
import com.model.Request;
import com.model.RequestFeed;
import com.relief.App;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class RequestSubmittedController {
    
    //private static final URL ReliefFacade = null;
    @FXML private StackPane requestCardContainer;

    @FXML
    void initialize() throws IOException{
        
        ReliefFacade reliefFacade = ReliefFacade.getInstance();;
        Request request = reliefFacade.getCurrentUser().getRequests().get(reliefFacade.getCurrentUser().getRequests().size() - 1);
        FXMLLoader loader = new FXMLLoader(
        getClass().getResource("/com/relief/helper-files/request-card-personal.fxml"));
        VBox card = loader.load();
        card.setMinWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);

        RequestCardPersonalController requestCard = loader.getController();
        requestCard.setRequest(request);

        requestCardContainer.getChildren().clear();
        requestCardContainer.getChildren().add(card);
        
    }
    
    @FXML
    void backHome(ActionEvent event) throws IOException {
        App.setRoot("home");
    }

    @FXML
    void toMyRequests(ActionEvent event) throws IOException {
        App.setRoot("my-requests");
    }
}
