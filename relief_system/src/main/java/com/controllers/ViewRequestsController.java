package com.controllers;

import java.io.IOException;
import java.util.ArrayList;

import com.location.Address;
import com.location.MapTools;
import com.model.ReliefFacade;
import com.model.Request;
import com.model.RequestFeed;
import com.model.User;
import com.relief.App;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.VBox;

public class ViewRequestsController {
    @FXML private VBox requestContainer;
    ReliefFacade reliefFacade = ReliefFacade.getInstance();
    RequestFeed requestFeed = RequestFeed.getInstance();

    @FXML
    void initialize() throws IOException, InterruptedException {
        User user = reliefFacade.getCurrentUser() == null ? reliefFacade.getUser("kyled") : reliefFacade.getCurrentUser();
        ArrayList<Request> requests = requestFeed.findRelevantRequests(user);

        displayRequests(requests);
    }
    

    @FXML
    private void displayRequests(ArrayList<Request> requests) throws InterruptedException {
        requestContainer.getChildren().clear();

        for(Request request : requests) {
            try {
                FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/relief/helper-files/request-card-volunteer.fxml"));

                VBox card = loader.load();
                
                card.setMinWidth(0);
                card.setMaxWidth(Double.MAX_VALUE);

                RequestCardVolunteerController controller = loader.getController();
                card.setStyle(card.getStyle() + "; -fx-cursor: hand;");
                card.setOnMouseClicked(event -> {
					try {
						openRequest(request);
					} catch (IOException e) {
						e.printStackTrace();
					}
				});
                User user = reliefFacade.getCurrentUser() == null ? reliefFacade.getUser("kyled") : reliefFacade.getCurrentUser();
                Address userAddress = user.getAddress();
                MapTools maps = MapTools.getInstance();
                double drivingTime = maps.getDrivingTime(maps.getCoordinates(request.getAddress()), maps.getCoordinates(userAddress))/240.0;

                controller.setData(
                        request.getTitle(),
                        request.getRequester().getFullName(),
                        (int)Math.round(drivingTime),
                        request.getRequestPriority(),
                        request.getRequestTypes()
                );

                requestContainer.getChildren().add(card);
            } catch (IOException e) {
                e.printStackTrace();
            }

        }
        
    }

    void openRequest(Request request) throws IOException{
        ReliefFacade.backScreen = "view-requests";
        reliefFacade.setSelectedRequest(request);
        App.setRoot("expand-request");
    }

    @FXML
    void back(ActionEvent event) throws IOException {
        App.setRoot(ReliefFacade.backScreen);
    }

    @FXML void home(ActionEvent event) throws IOException {
        App.setRoot("home");
    }
}
