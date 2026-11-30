package com.controllers;

import java.util.ArrayList;
import java.util.List;
import java.io.IOException;
import javafx.event.ActionEvent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.location.Address;
import com.location.Coordinates;
import com.location.DrivingRoute;
import com.location.MapTools;
import com.model.ReliefFacade;
import com.model.Shelter;
import com.model.ShelterList;
import com.model.User;
import com.relief.App;

import javafx.concurrent.Task;
import javafx.concurrent.Worker;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.web.WebView;
import netscape.javascript.JSObject;

public class MapController {

    @FXML private WebView webView;
    @FXML private Label closestShelterLabel;

    private final ObjectMapper mapper = new ObjectMapper();

    private List<Shelter> shelters = new ArrayList<>();

    // Prevents an older request from replacing a newer route.
    private int routeRequestId = 0;

    @FXML
    private void initialize() {
        webView.getEngine().getLoadWorker().stateProperty()
            .addListener((observable, oldState, newState) -> {
                if (newState == Worker.State.SUCCEEDED) {
                    JSObject window = (JSObject)
                        webView.getEngine().executeScript("window");

                    window.setMember("javaController", this);

                    // Keep the callback object reachable while the page is open.
                    webView.getProperties().put("mapController", this);

                    loadShelters();
                } else if (newState == Worker.State.FAILED) {
                    closestShelterLabel.setText("Could not load the map.");
                }
            });

        webView.getEngine().load(
            App.class.getResource("map.html").toExternalForm()
        );
    }

    private void loadShelters() {
        closestShelterLabel.setText("Loading shelters...");

        Task<ArrayNode> task = new Task<>() {
            @Override
            protected ArrayNode call() throws Exception {
                List<Shelter> loaded = new ArrayList<>(
                    ShelterList.getInstance().getShelters()
                );

                ArrayNode locations = mapper.createArrayNode();

                for (int i = 0; i < loaded.size(); i++) {
                    Shelter shelter = loaded.get(i);

                    Coordinates coordinates = MapTools.getInstance()
                        .getCoordinates(shelter.getAddress());

                    ObjectNode location = locations.addObject();

                    location.put("index", i);
                    location.put("name", shelter.getName());
                    location.put(
                        "address", shelter.getAddress().toString()
                    );
                    location.put(
                        "latitude", coordinates.getLatitude()
                    );
                    location.put(
                        "longitude", coordinates.getLongitude()
                    );
                }

                shelters = loaded;
                return locations;
            }
        };

        task.setOnSucceeded(event -> {
            webView.getEngine().executeScript(
                "window.showLocations(" + task.getValue() + ");"
            );

            closestShelterLabel.setText(
                shelters.isEmpty()
                    ? "No shelters found."
                    : "Click a shelter to show a driving route."
            );
        });

        task.setOnFailed(event -> {
            closestShelterLabel.setText("Could not load shelters.");
            task.getException().printStackTrace();
        });

        startTask(task);
    }

    // Must be public so JavaScript can call it.
    public void routeToShelter(int index) {
        if (index < 0 || index >= shelters.size()) {
            return;
        }

        User user = ReliefFacade.getInstance().getCurrentUser();

        if (user == null || user.getAddress() == null) {
            closestShelterLabel.setText(
                "Sign in with a saved address to get directions."
            );
            return;
        }

        Shelter shelter = shelters.get(index);
        Address startingAddress = user.getAddress();

        int requestId = ++routeRequestId;

        // Remove the previous route while the new one loads.
        webView.getEngine().executeScript("window.clearRoute();");

        closestShelterLabel.setText(
            "Finding route to " + shelter.getName() + "..."
        );

        Task<DrivingRoute> task = new Task<>() {
            @Override
            protected DrivingRoute call() throws Exception {
                return MapTools.getInstance().getDrivingRoute(
                    startingAddress,
                    shelter.getAddress()
                );
            }
        };

        task.setOnSucceeded(event -> {
            if (requestId != routeRequestId) {
                return;
            }

            DrivingRoute route = task.getValue();
            ArrayNode points = mapper.createArrayNode();

            for (Coordinates point : route.getRoutePoints()) {
                ArrayNode pair = points.addArray();
                pair.add(point.getLatitude());
                pair.add(point.getLongitude());
            }

            if (points.isEmpty()) {
                closestShelterLabel.setText(
                    "No driving route was returned."
                );
                return;
            }

            Coordinates start = route.getStartingLocation()
                .getCoordinates();

            webView.getEngine().executeScript(
                "window.showUserLocation("
                    + start.getLatitude() + ","
                    + start.getLongitude() + ");"
            );

            webView.getEngine().executeScript(
                "window.showRoute(" + points + ");"
            );

            closestShelterLabel.setText(
                "Route from your saved address to " + shelter.getName()
            );
        });

        task.setOnFailed(event -> {
            if (requestId != routeRequestId) {
                return;
            }

            closestShelterLabel.setText(
                "Could not get a route to " + shelter.getName()
            );
            task.getException().printStackTrace();
        });

        startTask(task);
    }

    private void startTask(Task<?> task) {
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    @FXML
    void backHome(ActionEvent event) throws IOException {
        App.setRoot("home");
    }
}