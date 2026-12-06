package com.controllers;

import java.io.IOException;
import java.util.UUID;

import com.model.ReliefFacade;
import com.model.Request;
import com.model.RequestFeed;
import com.model.RequestStatus;
import com.model.User;
import com.relief.App;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ProgressBar;
import javafx.scene.text.Text;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.control.ComboBox;
import javafx.util.StringConverter;

public class ExpandRequestController {
    ReliefFacade reliefFacade = ReliefFacade.getInstance();
    RequestFeed requestFeed = RequestFeed.getInstance();
    Request request = reliefFacade.getSelectedRequest();
    User user = reliefFacade.getCurrentUser();;

    @FXML
    private Text title;
    @FXML
    private Text status;
    @FXML
    private Text urgencyText;
    @FXML
    private ProgressBar urgencyBar;
    @FXML
    private Text address;
    @FXML
    private Text phoneNumber;
    @FXML
    private Text volunteer;
    @FXML
    private Text description;
    @FXML
    private FlowPane requestTypesPane;
    @FXML private Button claimRequest; // was declared as a Label with no fx:id, so it was always null
    @FXML private ComboBox<RequestStatus> statusComboBox;
    @FXML private RequestProgressController requestProgressController;

    @FXML
    void initialize() throws IOException, InterruptedException {
        if(user == null){
            user = reliefFacade.getUser("kyled");
        }
        title.setText(request.getTitle());
        status.setText(request.getStatus().label);
        address.setText(request.getAddress().toString());
        phoneNumber.setText(request.getRequester().numberToString());
        volunteer.setText(request.getResponder() == null ? "Unassigned"
                : request.getResponder().getFullName() + ", " + request.getResponder().numberToString());
        description.setText(request.getCommentsFull());

        String urgencyTextString = "";
        int urgency = request.getRequestPriority();
        if (urgency >= 8) {
            urgencyTextString = "High Urgency - " + urgency;
        } else if (urgency >= 5) {
            urgencyTextString = "Medium Urgency - " + urgency;
        } else {
            urgencyTextString = "Low Urgency - " + urgency;
        }
        urgencyText.setText(urgencyTextString);
        urgencyBar.setProgress(request.getRequestPriority() / 10.0);
        String urgencyColor;

        if (urgency >= 8) {
            urgencyColor = "#e44436";
        } else if (urgency >= 5) {
            urgencyColor = "#e5ab42";
        } else {
            urgencyColor = "#68b984";
        }

        urgencyText.setFill(javafx.scene.paint.Color.web(urgencyColor));
        urgencyBar.setStyle("-fx-accent: " + urgencyColor + "; -fx-padding: 0;");

        // Remove the example badges defined in the FXML.
        requestTypesPane.getChildren().clear();

        if (request.getRequestTypes() != null) {
            for (var requestType : request.getRequestTypes()) {
                Label badge = new Label(requestType.label);

                badge.setStyle(
                        "-fx-background-color: #223f70;" +
                                "-fx-background-radius: 10;" +
                                "-fx-border-color: #4269a2;" +
                                "-fx-border-radius: 10;" +
                                "-fx-padding: 6 9;" +
                                "-fx-text-fill: #edf2fc;" +
                                "-fx-font-size: 12px;");

                badge.setWrapText(true);
                badge.maxWidthProperty().bind(requestTypesPane.widthProperty());

                requestTypesPane.getChildren().add(badge);
            }
        }
        // Only volunteers can claim, and only requests that aren't theirs and aren't taken
        boolean canClaim = user.isVolunteer()
                && request.getResponder() == null
                && request.getRequester() != user
                && (request.getStatus() == RequestStatus.PENDING
                    || request.getStatus() == RequestStatus.BACKUP_REQUESTED);
        claimRequest.setVisible(canClaim);
        claimRequest.setManaged(canClaim);

        statusComboBox.setEditable(false);
        statusComboBox.getItems().setAll(RequestStatus.values());

        statusComboBox.setConverter(new StringConverter<RequestStatus>() {
         @Override
        public String toString(RequestStatus value) {
            return value == null ? "" : value.label;
        }

        @Override
        public RequestStatus fromString(String text) {
            for (RequestStatus value : RequestStatus.values()) {
                if (value.label.equals(text)) {
                    return value;
                }
            }
            return null;
        }
        });

        statusComboBox.setValue(request.getStatus());
        requestProgressController.setValues(request);
    }

    @FXML
    void home(ActionEvent event) throws IOException {
        App.setRoot("home");
    }

    @FXML
    void backRequests(ActionEvent event) throws IOException {
        App.setRoot(ReliefFacade.backScreen);

    }

    @FXML 
    void claimRequest(ActionEvent event) throws IOException {
        if(user.isVolunteer()){
            request.setResponder(user);
            request.setStatus(RequestStatus.ASSIGNED);
            user.addToRequestList(request);
            requestFeed.save(); // persist the assignment to Requests.json
            App.setRoot("my-requests");
        }
    }

    @FXML
    private void handleUpdateStatus(ActionEvent event) throws IOException {
        RequestStatus selectedStatus = statusComboBox.getValue();

        if (selectedStatus == null || selectedStatus == request.getStatus()) {
            return;
        }

        request.setStatus(selectedStatus);
        requestFeed.save();

        if (selectedStatus == RequestStatus.COMPLETED) {
            App.setRoot("request_complete");
            return;
        }
        // Refresh the status displayed on this screen.
        status.setText(selectedStatus.label);
        requestProgressController.setValues(request);

        // Update whether the Claim Request button should appear.
        boolean canClaim = user.isVolunteer()
            && request.getResponder() == null
            && request.getRequester() != user
            && (selectedStatus == RequestStatus.PENDING
                || selectedStatus == RequestStatus.BACKUP_REQUESTED);

        claimRequest.setVisible(canClaim);
        claimRequest.setManaged(canClaim);
}

}
