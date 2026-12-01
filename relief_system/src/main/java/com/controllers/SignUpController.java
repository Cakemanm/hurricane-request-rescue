package com.controllers;

import java.io.IOException;
import java.util.ArrayList;

import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import com.location.Address;
import com.model.FamilyMember;
import com.model.ReliefFacade;
import com.model.Skill;
import com.model.User;
import com.relief.App;

public class SignUpController {

    // The answer to the volunteer "background check" question (What's 9 + 10?)
    private static final String VOLUNTEER_ANSWER = "21";

    // Basic info
    @FXML private TextField txt_firstName;
    @FXML private TextField txt_lastName;
    @FXML private TextField txt_age;
    @FXML private TextField txt_username;
    @FXML private PasswordField txt_password;
    @FXML private TextField txt_phone_number;

    // Address (matches com.location.Address)
    @FXML private TextField txt_street;
    @FXML private TextField txt_city;
    @FXML private TextField txt_state;
    @FXML private TextField txt_zip;

    // Volunteer opt-in, verification question, and skills
    @FXML private VBox skillsBox;
    @FXML private CheckBox check_volunteer;
    @FXML private VBox volunteerQuizBox;
    @FXML private TextField txt_volunteer_answer;
    @FXML private Label volunteerMessage;
    @FXML private VBox volunteerSkillsBox;
    @FXML private FlowPane skillsPane;

    // Family info
    @FXML private CheckBox check_family;
    @FXML private VBox familyBox;
    @FXML private TextField txt_family_name;
    @FXML private TextField txt_family_age;
    @FXML private VBox familyList;

    // Pet info
    @FXML private CheckBox check_pet;
    @FXML private VBox petBox;
    @FXML private TextField txt_pet_name;
    @FXML private TextField txt_pet_type;
    @FXML private TextArea txt_pet_description;

    @FXML private Label errorLabel;

    // Handles the "Add Member" list (shared with the Settings page)
    private FamilyListEditor familyEditor;

    // True once the user has answered the volunteer question correctly.
    // A property (not a plain boolean) so the layout can bind to it.
    private final BooleanProperty volunteerVerified = new SimpleBooleanProperty(false);

    // Called automatically after the FXML fields are injected
    @FXML
    private void initialize() {
        // visible = draw it or not
        // managed = whether it takes up space in the layout
        // Binding both makes the section disappear completely (no blank gap) when unchecked
        familyBox.visibleProperty().bind(check_family.selectedProperty());
        familyBox.managedProperty().bind(check_family.selectedProperty());

        petBox.visibleProperty().bind(check_pet.selectedProperty());
        petBox.managedProperty().bind(check_pet.selectedProperty());

        // Volunteer flow:
        //   checked + not verified -> show the question
        //   checked + verified     -> show the skills
        //   unchecked              -> show neither
        BooleanBinding showQuiz = check_volunteer.selectedProperty().and(volunteerVerified.not());
        BooleanBinding showSkills = check_volunteer.selectedProperty().and(volunteerVerified);

        volunteerQuizBox.visibleProperty().bind(showQuiz);
        volunteerQuizBox.managedProperty().bind(showQuiz);
        volunteerSkillsBox.visibleProperty().bind(showSkills);
        volunteerSkillsBox.managedProperty().bind(showSkills);

        // One checkbox per skill, so a volunteer can pick more than one
        FormHelper.addSkillCheckboxes(skillsPane, null);

        familyEditor = new FamilyListEditor(familyList, txt_family_name, txt_family_age, this::showError);
    }

    @FXML
    void backWelcome(ActionEvent event) throws IOException {
        App.setRoot("welcome");
    }

    // "Already have an account? Log in" link
    @FXML
    void goToLogin(ActionEvent event) throws IOException {
        App.setRoot("login");
    }

    @FXML
    void addFamilyMember(ActionEvent event) {
        hideError();
        familyEditor.addFromFields();
    }

    /**
     * Checks the answer to the volunteer question. Runs from the Verify
     * button and from pressing Enter in the answer field.
     */
    @FXML
    void verifyVolunteer(ActionEvent event) {
        String answer = txt_volunteer_answer.getText().trim();

        if (answer.equals(VOLUNTEER_ANSWER)) {
            FormHelper.hideMessage(volunteerMessage);
            volunteerVerified.set(true); // the bindings swap the question for the skills
        } else {
            FormHelper.showMessage(volunteerMessage, "That's not right. Try again.", "error-label");
            txt_volunteer_answer.requestFocus();
            txt_volunteer_answer.selectAll();
        }
    }

    @FXML
    void signup(ActionEvent event) throws IOException {
        hideError();

        String firstName = txt_firstName.getText().trim();
        String lastName = txt_lastName.getText().trim();
        String username = txt_username.getText().trim();
        String password = txt_password.getText();
        String phone = txt_phone_number.getText().trim();
        String street = txt_street.getText().trim();
        String city = txt_city.getText().trim();
        String state = txt_state.getText().trim().toUpperCase();
        String zip = txt_zip.getText().trim();

        if (firstName.isEmpty() || lastName.isEmpty() || username.isEmpty() || password.isEmpty()
                || phone.isEmpty() || street.isEmpty() || city.isEmpty() || state.isEmpty() || zip.isEmpty()) {
            showError("Please fill in every field in Basic Information.");
            return;
        }

        Integer age = FormHelper.parseAge(txt_age.getText());
        if (age == null) {
            showError("Enter your age as a whole number.");
            return;
        }

        if (!zip.matches("\\d{5}")) {
            showError("ZIP code should be 5 digits.");
            return;
        }

        ReliefFacade facade = ReliefFacade.getInstance();
        if (facade.getUser(username) != null) {
            showError("That username is already taken.");
            return;
        }

        // Skills: only counted if the user opted in AND passed the question
        // (skill boxes can still be checked if the user ticked some, then unchecked "volunteer")
        ArrayList<Skill> skills = new ArrayList<>();
        if (check_volunteer.isSelected()) {
            if (!volunteerVerified.get()) {
                showError("Answer the volunteer question, or uncheck \"I wish to volunteer\".");
                return;
            }
            skills = FormHelper.selectedSkills(skillsPane);
            if (skills.isEmpty()) {
                showError("Pick at least one skill you can help with.");
                return;
            }
        }

        // Family: only counted if the box is checked
        // (hidden fields can still hold text if the user typed, then unchecked)
        ArrayList<FamilyMember> family = new ArrayList<>();
        if (check_family.isSelected()) {
            family = familyEditor.collectMembers();
            if (family == null) {
                return; // a typed-in member was invalid; error already shown
            }
        }

        // Pet: User only stores hasPet + one description string
        boolean hasPet = check_pet.isSelected();
        String petDescription = null;
        if (hasPet) {
            petDescription = buildPetDescription();
            if (petDescription == null) {
                showError("Tell us your pet's name, type, or a short description.");
                return;
            }
        }

        Address address = new Address(street, city, state, zip);

        // createAccount also logs the new user in, so Home has a current user
        User newUser = facade.createAccount(username, firstName, lastName, phone, address, password,
                null, family, skills, hasPet, age, petDescription);

        if (newUser == null) {
            showError("That username is already taken.");
            return;
        }

        System.out.println("New user created: " + newUser.getUsername() + ", household of "
                + newUser.getHouseholdSize() + (newUser.isVolunteer() ? ", volunteer" : ""));

        App.setRoot("home");
    }

    /**
     * Combines the pet fields into one string, in the same style as the
     * existing data ("Dog named Buddy").
     * @return the description, or null if every pet field is empty
     */
    private String buildPetDescription() {
        String name = txt_pet_name.getText().trim();
        String type = txt_pet_type.getText().trim();
        String notes = txt_pet_description.getText().trim();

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

    private void showError(String message) {
        FormHelper.showMessage(errorLabel, message, "error-label");
    }

    private void hideError() {
        FormHelper.hideMessage(errorLabel);
    }
}