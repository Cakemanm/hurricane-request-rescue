package com.controllers;

import java.io.IOException;

import com.model.ReliefFacade;
import com.model.Request;
import com.relief.App;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.FlowPane;
import javafx.scene.text.Text;
import javafx.scene.control.Label;

public class RequestCardPersonalController {
    @FXML
    private Text title;
    @FXML
    private Text status;
    @FXML
    private Text dateSubmitted;
    @FXML
    private Text urgencyText;
    @FXML
    private ProgressBar urgencyBar;
    @FXML
    private FlowPane requestTypesPane;
    @FXML
    private Button viewDetailsButton;

    private Request request;

    public void setRequest(Request request) {
        this.request = request;
        title.setText(request.getTitle());
        status.setText(request.getStatus().label);
        dateSubmitted.setText(""); // Supply the real date using setSubmittedText().

        requestTypesPane.getChildren().clear();

        if (request.getRequestTypes() != null) {
            for (var requestType : request.getRequestTypes()) {
                Label badge = new Label(requestType.label);

                badge.setStyle(
                        "-fx-background-color: #223f70;" +
                                "-fx-background-radius: 8;" +
                                "-fx-border-color: #4269a2;" +
                                "-fx-border-radius: 8;" +
                                "-fx-padding: 5 8;" +
                                "-fx-text-fill: #edf2fc;" +
                                "-fx-font-size: 11px;");

                badge.setWrapText(true);
                badge.setMinWidth(0);
                badge.maxWidthProperty().bind(requestTypesPane.widthProperty());

                requestTypesPane.getChildren().add(badge);
            }
        }

        int urgency = request.getRequestPriority();
        String color = urgency >= 8 ? "#e44436" : urgency >= 5 ? "#e5ab42" : "#68b984";
        String level = color + (urgency >= 8 ? "Urgent" : urgency >= 5 ? "Medium" : "Low");
        urgencyText.setText(color + level + " - " + urgency + "/10");
        urgencyText.setFill(javafx.scene.paint.Color.web(color));
        urgencyBar.setProgress(Math.max(0, Math.min(1, urgency / 10.0)));
        urgencyBar.setStyle("-fx-accent: " + color + ";");
    }

    @FXML
    public void viewDetails() throws IOException {
        ReliefFacade.getInstance().setSelectedRequest(request);
        ReliefFacade.backScreen = "my-requests";
        App.setRoot("expand-request");
    }

}
