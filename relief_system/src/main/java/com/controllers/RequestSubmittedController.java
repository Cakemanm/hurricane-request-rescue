package com.controllers;

import java.io.IOException;

import com.relief.App;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;

public class RequestSubmittedController {
    
    @FXML
    void backHome(ActionEvent event) throws IOException {
        App.setRoot("home");
    }

    @FXML
    void toMyRequests(ActionEvent event) throws IOException {
        App.setRoot("my-requests");
    }
}
