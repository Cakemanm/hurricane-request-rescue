package com.controllers;

import java.util.ArrayList;

import com.model.RequestType;

import javafx.fxml.FXML;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.FlowPane;
import javafx.scene.control.Label;


public class RequestCardVolunteerController {
    @FXML private Label titleLabel;
    @FXML private Label nameAndDriveTime;
    @FXML private Label urgencyText;
    @FXML private ProgressBar urgency;
    @FXML private FlowPane tags;
    void setData(String title, String name, int driveTime, int urgency, ArrayList<RequestType> tags){
        this.titleLabel.setText(title);
        this.nameAndDriveTime.setText(name + ", " + driveTime + " mins away");
        String color = urgency >= 8 ? "#e44436" : urgency >= 5 ? "#e5ab42" : "#68b984";
        this.urgencyText.setText((urgency >= 8 ? "High Urgency" : (urgency >= 5) ? "Medium Urgency" : "Low Urgency"));
        this.urgencyText.setStyle("-fx-text-fill: " + color + ";");
        this.urgency.setStyle("-fx-accent: " + color + "; -fx-padding: 0;");
        this.urgency.setProgress(urgency / 10.0);
        
        this.tags.getChildren().clear();

        if (tags != null) {
            for (var requestType : tags) {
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
                badge.maxWidthProperty().bind(this.tags.widthProperty());

                this.tags.getChildren().add(badge);
            }
        }
        }
}
