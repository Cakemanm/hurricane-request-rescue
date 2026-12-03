package com.controllers;

import java.io.IOException;

import com.model.ReliefFacade;
import com.model.Shelter;
import com.relief.App;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class ShelterCardController {

    @FXML private VBox cardRoot; // Make sure your root VBox in shelter-card.fxml has fx:id="cardRoot"
    @FXML private Label nameLabel;
    @FXML private Label travelTimeLabel;
    @FXML private Label spacesLabel;
    @FXML private Label petFriendlyLabel;
    @FXML private Label medicalLabel;
    @FXML private Label accessibleLabel;

    private Shelter shelter;

    public void setData(
            Shelter shelter,
            String travelTime,
            int openSpaces,
            boolean petFriendly,
            boolean medical,
            boolean accessible) {

        this.shelter = shelter;

        nameLabel.setText(shelter.getName());
        travelTimeLabel.setText(travelTime);
        spacesLabel.setText(openSpaces + " open spaces");

        petFriendlyLabel.setVisible(petFriendly);
        petFriendlyLabel.setManaged(petFriendly);

        medicalLabel.setVisible(medical);
        medicalLabel.setManaged(medical);

        accessibleLabel.setVisible(accessible);
        accessibleLabel.setManaged(accessible);

        // Make the card clickable and navigate to shelter details
        if (cardRoot != null) {
            cardRoot.setStyle(cardRoot.getStyle() + "; -fx-cursor: hand;");
            cardRoot.setOnMouseClicked(e -> {
                ReliefFacade.getInstance().setSelectedShelter(shelter);
                try {
                    App.setRoot("viewshelter");
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            });
        }
    }
}