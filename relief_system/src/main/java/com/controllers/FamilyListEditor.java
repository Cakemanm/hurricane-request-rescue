package com.controllers;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import com.model.FamilyMember;

/**
 * The "add family member" part of the Sign Up and Settings pages:
 * a name field, an age field, and a list of added members with Remove buttons.
 */
class FamilyListEditor {

    private final VBox listBox;
    private final TextField nameField;
    private final TextField ageField;
    private final Consumer<String> showError;
    private final ArrayList<FamilyMember> members = new ArrayList<>();

    /**
     * @param listBox where the added members are listed
     * @param nameField the family member name field
     * @param ageField the family member age field
     * @param showError called with a message when the input is invalid
     */
    FamilyListEditor(VBox listBox, TextField nameField, TextField ageField, Consumer<String> showError) {
        this.listBox = listBox;
        this.nameField = nameField;
        this.ageField = ageField;
        this.showError = showError;
    }

    /** Replaces the list (used by Settings to load the saved family). */
    void setMembers(List<FamilyMember> initial) {
        members.clear();
        if (initial != null) {
            members.addAll(initial);
        }
        refresh();
    }

    /**
     * Adds the member typed in the fields, then clears them.
     * @return false if the input was invalid (an error was shown)
     */
    boolean addFromFields() {
        FamilyMember member = readFields();
        if (member == null) {
            return false;
        }
        members.add(member);
        nameField.clear();
        ageField.clear();
        refresh();
        return true;
    }

    /**
     * The added members, plus one typed in the fields but never "Added"
     * (so it isn't silently lost).
     * @return the members, or null if the typed member is invalid (an error was shown)
     */
    ArrayList<FamilyMember> collectMembers() {
        ArrayList<FamilyMember> result = new ArrayList<>(members);
        boolean typedButNotAdded = !nameField.getText().isBlank() || !ageField.getText().isBlank();
        if (typedButNotAdded) {
            FamilyMember pending = readFields();
            if (pending == null) {
                return null;
            }
            result.add(pending);
        }
        return result;
    }

    /** @return a member built from the fields, or null (with an error shown) if invalid */
    private FamilyMember readFields() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            showError.accept("Enter the family member's name.");
            return null;
        }
        Integer age = FormHelper.parseAge(ageField.getText());
        if (age == null) {
            showError.accept("Enter " + name + "'s age as a whole number.");
            return null;
        }
        return new FamilyMember(name, age);
    }

    /** Redraws the list of added members, each with a Remove button. */
    private void refresh() {
        listBox.getChildren().clear();
        for (FamilyMember member : members) {
            Label label = new Label(member.getName() + ", age " + member.getAge());
            label.getStyleClass().add("member-label");
            label.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(label, Priority.ALWAYS);

            Button remove = new Button("Remove");
            remove.getStyleClass().add("secondary-button");
            remove.setMnemonicParsing(false);
            remove.setAccessibleText("Remove " + member.getName());
            remove.setOnAction(e -> {
                members.remove(member);
                refresh();
            });

            HBox row = new HBox(10, label, remove);
            row.setAlignment(Pos.CENTER_LEFT);
            listBox.getChildren().add(row);
        }
    }
}
