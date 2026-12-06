package com.controllers;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import com.model.Skill;

/**
 * The "I wish to volunteer" part of the Sign Up and Settings pages:
 * the opt-in checkbox, the verification question, and the skill checkboxes.
 * Both pages use this class, so the rules are always the same.
 *
 *   checked + not verified -> show the question
 *   checked + verified     -> show the skills
 *   unchecked              -> show neither
 */
class VolunteerSection {

    // The answer to the volunteer "background check" question (What's 9 + 10?)
    private static final String VOLUNTEER_ANSWER = "21";

    private final CheckBox volunteerCheck;
    private final TextField answerField;
    private final Label message;
    private final FlowPane skillsPane;

    // True once the user has answered the question correctly.
    // A property (not a plain boolean) so the layout can bind to it.
    private final BooleanProperty verified = new SimpleBooleanProperty(false);

    VolunteerSection(CheckBox volunteerCheck, VBox quizBox, TextField answerField, Label message,
                     VBox skillsBox, FlowPane skillsPane) {
        this.volunteerCheck = volunteerCheck;
        this.answerField = answerField;
        this.message = message;
        this.skillsPane = skillsPane;

        BooleanBinding showQuiz = volunteerCheck.selectedProperty().and(verified.not());
        BooleanBinding showSkills = volunteerCheck.selectedProperty().and(verified);

        quizBox.visibleProperty().bind(showQuiz);
        quizBox.managedProperty().bind(showQuiz);
        skillsBox.visibleProperty().bind(showSkills);
        skillsBox.managedProperty().bind(showSkills);

        // One checkbox per skill, so a volunteer can pick more than one
        FormHelper.addSkillCheckboxes(skillsPane, null);
    }

    /**
     * Settings: fill in a saved user. Someone with skills already passed the
     * question when they signed up (Sign Up won't save a volunteer without it),
     * so they start out verified and go straight to their skills.
     * @param savedSkills the user's saved skills
     */
    void load(List<Skill> savedSkills) {
        boolean isVolunteer = savedSkills != null && !savedSkills.isEmpty();
        verified.set(isVolunteer);
        volunteerCheck.setSelected(isVolunteer);
        FormHelper.addSkillCheckboxes(skillsPane, savedSkills);
    }

    /**
     * Checks the answer to the volunteer question. Runs from the Verify
     * button and from pressing Enter in the answer field.
     */
    void verify() {
        String answer = answerField.getText().trim();

        if (answer.equals(VOLUNTEER_ANSWER)) {
            FormHelper.hideMessage(message);
            verified.set(true); // the bindings swap the question for the skills
        } else {
            FormHelper.showMessage(message, "That's not right. Try again.", "error-label");
            answerField.requestFocus();
            answerField.selectAll();
        }
    }

    /**
     * The skills to save. Only counted if the user opted in AND passed the question
     * (skill boxes can still be checked if the user ticked some, then unchecked "volunteer").
     * @param showError called with a message if the section isn't complete
     * @return the skills (empty if not volunteering), or null if there's a problem (error shown)
     */
    ArrayList<Skill> collectSkills(Consumer<String> showError) {
        if (!volunteerCheck.isSelected()) {
            return new ArrayList<>();
        }
        if (!verified.get()) {
            showError.accept("Answer the volunteer question, or uncheck \"I wish to volunteer\".");
            return null;
        }
        ArrayList<Skill> skills = FormHelper.selectedSkills(skillsPane);
        if (skills.isEmpty()) {
            showError.accept("Pick at least one skill you can help with.");
            return null;
        }
        return skills;
    }
}