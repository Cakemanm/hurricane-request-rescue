
package com.controllers;

import com.model.ReliefFacade;
import com.model.Request;
import com.model.RequestStatus;

import javafx.fxml.FXML;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.scene.Group;

public class RequestProgressController {
    @FXML
    private Circle pendingCircle;
    @FXML
    private Circle assignedCircle;
    @FXML
    private Circle onTheWayCircle;
    @FXML
    private Circle completedCircle;

    @FXML
    private Group pendingCheck;
    @FXML
    private Group assignedCheck;
    @FXML
    private Group onTheWayCheck;
    @FXML
    private Group completedCheck;

    private static final Color ACTIVE = Color.web("#85AED3");
    private static final Color DONE = Color.web("#488060");
    private static final Color BORDER = Color.web("#555B60");

    @FXML
    public void initialize() {
        // I made this seperate so that the request-setting process can become more
        // complicated
        // As more scenarios develop
        ReliefFacade reliefFacade = ReliefFacade.getInstance();
        Request request = reliefFacade.getSelectedRequest();

        if (request != null) {
            setValues(request);
        }
    }

    public void setValues(Request request) {
        RequestStatus status = request.getStatus();

        int currentStage;

        switch (status) {
            case PENDING:
                currentStage = 0;
                break;
            case BACKUP_REQUESTED:
                currentStage = 0;
                break;
            case ASSIGNED:
                currentStage = 1;
                break;
            case HELP_ON_THE_WAY:
                currentStage = 2;
                break;
            case AT_SITE:
                currentStage = 3;
                break;
            case COMPLETED:
                // All four stages are finished.
                currentStage = 4;
                break;
            default:
                throw new IllegalArgumentException(
                        "Unsupported request status: " + status);
        }

        Circle[] circles = {
                pendingCircle,
                assignedCircle,
                onTheWayCircle,
                completedCircle
        };

        Group[] checks = {
                pendingCheck,
                assignedCheck,
                onTheWayCheck,
                completedCheck
        };

        for (int i = 0; i < circles.length; i++) {
            boolean finished = i < currentStage;
            boolean active = i == currentStage;

            Color fill = finished ? DONE
                    : active ? ACTIVE
                            : Color.TRANSPARENT;

            circles[i].setFill(fill);
            circles[i].setStroke(
                    finished ? DONE : active ? ACTIVE : BORDER);

            checks[i].setVisible(finished);
        }
    }
}
