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

    /**
     * Combines the pet fields into one string, in the same style as the
     * existing data ("Dog named Buddy"). User only stores one pet description.
     * Moved here from SignUpController so Settings writes the same format.
     * @return the description, or null if every pet field is empty
     */
    static String buildPetDescription(String name, String type, String notes) {
        name = name.trim();
        type = type.trim();
        notes = notes.trim();

        if (name.isEmpty() && type.isEmpty() && notes.isEmpty()) {
            return null;
        }

        StringBuilder description = new StringBuilder();
        if (!type.isEmpty()) {
            description.append(type);
        }
        if (!name.isEmpty()) {
            description.append(description.length() > 0 ? " named " : "").append(name);
        }
        if (!notes.isEmpty()) {
            description.append(description.length() > 0 ? ". " : "").append(notes);
        }
        return description.toString();
    }

    /**
     * Splits a saved description back into the Sign Up pet fields, so Settings
     * can show them in the same boxes. Reverses {@link #buildPetDescription}:
     * "Dog named Buddy. Scared of storms" -> name "Buddy", type "Dog", notes "Scared of storms".
     * Text that doesn't follow that pattern goes into notes, so nothing is lost.
     * @return {name, type, notes}, never null
     */
    static String[] parsePetDescription(String description) {
        String name = "";
        String type = "";
        String notes = "";
        if (description == null || description.isBlank()) {
            return new String[] { name, type, notes };
        }

        String main = description.trim();
        int dot = main.indexOf(". ");
        if (dot >= 0) {
            notes = main.substring(dot + 2).trim();
            main = main.substring(0, dot).trim();
        }

        int named = main.indexOf(" named ");
        if (named >= 0) {
            type = main.substring(0, named).trim();
            name = main.substring(named + " named ".length()).trim();
        } else if (main.split("\\s+").length <= 2) {
            type = main;                      // e.g. "Dog" or "Golden retriever"
        } else {
            notes = notes.isEmpty() ? main : main + ". " + notes; // free text: keep it all as notes
        }
        return new String[] { name, type, notes };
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