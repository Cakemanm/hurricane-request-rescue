package com.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;

import com.location.Address;
import com.model.ReliefFacade;
import com.model.Request;
import com.model.RequestType;
import com.model.User;
import com.relief.App;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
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
    @FXML private TextField streetField;
    @FXML private TextField cityField;
    @FXML private TextField stateField;
    @FXML private TextField zipcodeField;
    @FXML TextField numberField;
    @FXML
    Button submitButton;
    @FXML
    Label searchFailText;
    @FXML
    FlowPane requestTypesPane;
    @FXML TextField searchField;

    private String title;
    private ArrayList<String> description;
    private Address address;
    private int urgency;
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
        Address userAddress = user.getAddress();
        streetField.setText(userAddress.getStreet());
        cityField.setText(userAddress.getCity());
        stateField.setText(userAddress.getState());
        zipcodeField.setText(userAddress.getZip());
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
        while (i < suggestedRequestTypes.size() + selectedRequestTypes.size() && i < 10) {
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

    @FXML
    void submitRequest(ActionEvent event) throws IOException {
        title = titleField.getText();
        description = new ArrayList<String>(Arrays.asList(descriptionField.getText().split("\n")));
        address = new Address(streetField.getText(), cityField.getText(), stateField.getText(), zipcodeField.getText());
        String temp = urgencyField.getText();
        if(temp.matches("\\d+") && Integer.parseInt(temp) >= 1 && Integer.parseInt(temp) <= 10){
            urgency = Integer.parseInt(urgencyField.getText());
        } else {
            searchFailText.setText("Urgency must be a number from 1 to 10.");
            searchFailText.setVisible(true);
            return;
        }

        if(numberField.getText().matches("\\d+") && numberField.getText().length() == 10)
            phoneNumber = numberField.getText();
        else {
            searchFailText.setText("Phone number must be a valid US phone number.");
            searchFailText.setVisible(true);
            return;
        }

        urgency = urgencyField.getText().isEmpty() ? 2 : Integer.parseInt(urgencyField.getText());

        if (title.isEmpty() || description.isEmpty() || address == null || phoneNumber.isEmpty()) {
            searchFailText.setText("Please fill in all fields.");
            searchFailText.setVisible(true);
            return;
        }

        if (selectedRequestTypes.isEmpty()) {
            searchFailText.setText("Please select at least one request type.");
            searchFailText.setVisible(true);
            return;
        }

        reliefFacade.createRequest(title, new ArrayList<>(selectedRequestTypes), address, urgency, description);
        searchFailText.setVisible(false);
        titleField.clear();
        descriptionField.clear();
        streetField.clear();
        cityField.clear();
        stateField.clear();
        zipcodeField.clear();
        numberField.clear();
        selectedRequestTypes.clear();
        suggestedRequestTypes = defaultRequestTypes;
        displayRequestTypes();
        Request request = reliefFacade.getCurrentUser().getRequests().get(reliefFacade.getCurrentUser().getRequests().size() - 1);
        reliefFacade.setSelectedRequest(request);

        App.setRoot("request_submitted");
    }

    @FXML 
    void back(ActionEvent event) throws IOException {
        App.setRoot(ReliefFacade.backScreen);
    }
}
