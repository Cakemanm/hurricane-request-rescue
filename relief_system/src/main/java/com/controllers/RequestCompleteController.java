package com.controllers;

import java.io.IOException;

import com.model.ReliefFacade;
import com.relief.App;
import com.model.Request;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;

public class RequestCompleteController {

    @FXML
    private RequestProgressController requestProgressController;

    @FXML
    private void initialize() {
        Request request = ReliefFacade.getInstance().getSelectedRequest();
        requestProgressController.setValues(request);
    }
    
    @FXML
    void backHome(ActionEvent event) throws IOException {
        App.setRoot("home");
    }
}
