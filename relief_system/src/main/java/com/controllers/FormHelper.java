package com.controllers;

import java.util.ArrayList;
import java.util.List;

import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;

import com.model.Skill;

/**
 * Small helpers shared by the Sign Up and Settings pages.
 */
final class FormHelper {

    private FormHelper() {
    }

    /**
     * Fills a FlowPane with one checkbox per Skill. The Skill is stored in
     * each checkbox's userData so {@link #selectedSkills} can read it back.
     * @param pane the pane to fill
     * @param checked skills to start checked, or null for none
     */
    static void addSkillCheckboxes(FlowPane pane, List<Skill> checked) {
        pane.getChildren().clear();
        for (Skill skill : Skill.values()) {
            CheckBox box = new CheckBox(skill.label);
            box.setUserData(skill);
            box.setSelected(checked != null && checked.contains(skill));
            pane.getChildren().add(box);
        }
    }

    /** @return the skills whose checkboxes are checked */
    static ArrayList<Skill> selectedSkills(FlowPane pane) {
        ArrayList<Skill> skills = new ArrayList<>();
        for (Node node : pane.getChildren()) {
            if (node instanceof CheckBox && ((CheckBox) node).isSelected()) {
                skills.add((Skill) node.getUserData());
            }
        }
        return skills;
    }

    /** @return the age as an int, or null if it isn't a whole number from 0 to 130 */
    static Integer parseAge(String text) {
        try {
            int age = Integer.parseInt(text.trim());
            return (age >= 0 && age <= 130) ? age : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Shows or hides a node, and removes it from the layout while hidden. */
    static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    /** Shows a message label using the given style class ("error-label" or "success-label"). */
    static void showMessage(Label label, String message, String styleClass) {
        label.getStyleClass().removeAll("error-label", "success-label");
        label.getStyleClass().add(styleClass);
        label.setText(message);
        setShown(label, true);
    }

    static void hideMessage(Label label) {
        label.setText("");
        setShown(label, false);
    }
}
