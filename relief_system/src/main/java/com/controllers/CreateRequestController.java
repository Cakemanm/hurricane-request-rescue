package com.controllers;

import java.util.ArrayList;
import java.util.Arrays;

import com.model.ReliefFacade;
import com.model.RequestType;
import com.model.User;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.text.Text;

public class CreateRequestController {
    @FXML
    Button backButton;
    @FXML
    TextField titleField;
    @FXML
    TextField urgencyField;
    @FXML
    TextArea descriptionField;
    @FXML
    TextField addressField;
    @FXML
    TextField numberField;
    @FXML
    Button submitButton;
    @FXML
    Label searchFailText;
    @FXML
    FlowPane requestTypesPane;
    @FXML TextField searchField;

    private String title;
    private ArrayList<String> description;
    private String address;
    private String phoneNumber;
    private ArrayList<RequestType> suggestedRequestTypes;
    private ArrayList<RequestType> selectedRequestTypes;
    ReliefFacade reliefFacade = ReliefFacade.getInstance();
    User user = reliefFacade.getCurrentUser() == null ? reliefFacade.getUser("kyled") : reliefFacade.getCurrentUser();

    private ArrayList<RequestType> defaultRequestTypes = new ArrayList<RequestType>(
                Arrays.asList(RequestType.NO_SHELTER, RequestType.MEDICAL_ASSISTANCE, RequestType.ROADBLOCK,
                        RequestType.RESOURCE, RequestType.TRANSPORTATION));

    @FXML
    void initialize() {
        addressField.setText(user.getAddress().toString());
        numberField.setText(user.getPhoneNumber());
        suggestedRequestTypes = defaultRequestTypes;
        selectedRequestTypes = new ArrayList<RequestType>();
        displayRequestTypes();
    }

    @FXML
    void searchRequestTypes(ActionEvent event) {
        suggestedRequestTypes.clear();
        String searchText = searchField.getText().toLowerCase();
        for (RequestType type : RequestType.values()) {
            if(searchText.equals("")){
                suggestedRequestTypes = defaultRequestTypes;
                break;
            }
            else if (type.label.toLowerCase().contains(searchText)) {
                suggestedRequestTypes.add(type);
            }
        }
        if (suggestedRequestTypes.isEmpty()) {
            searchFailText.setText("No request types found for \"" + searchText + "\"");
            searchFailText.setVisible(true);
        } else {
            searchFailText.setVisible(false);
        }
        displayRequestTypes();
    }

    private void toggleRequestType(RequestType type) {
        if (selectedRequestTypes.contains(type)) {
            selectedRequestTypes.remove(type);
            suggestedRequestTypes.add(type);
        } else {
            selectedRequestTypes.add(type);
            suggestedRequestTypes.remove(type);
        }

        displayRequestTypes();
    }

    @FXML
    void displayRequestTypes() {
        requestTypesPane.getChildren().clear();
        if (!selectedRequestTypes.isEmpty()) {
            for (RequestType type : selectedRequestTypes) {
                Label badge = new Label(type.label);
                badge.getStyleClass().add("request-type-selected");
                badge.setOnMouseClicked(event -> toggleRequestType(type));
                badge.setWrapText(true);
                badge.setMinWidth(0);
                badge.maxWidthProperty().bind(requestTypesPane.widthProperty());
                requestTypesPane.getChildren().add(badge);
            }
        }
        int i = selectedRequestTypes.size();
        while (i < suggestedRequestTypes.size() + selectedRequestTypes.size() && i < 8) {
            RequestType type = suggestedRequestTypes.get(i - selectedRequestTypes.size());
            Label badge = new Label("+ " + type.label);
            badge.getStyleClass().add("request-type-suggested");
            badge.setOnMouseClicked(event -> toggleRequestType(type));
            badge.setWrapText(true);
            badge.setMinWidth(0);
            badge.maxWidthProperty().bind(requestTypesPane.widthProperty());
            requestTypesPane.getChildren().add(badge);
            i++;
        }

    }
}
