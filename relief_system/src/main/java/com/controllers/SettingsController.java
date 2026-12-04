package com.controllers;

import java.io.IOException;
import java.util.ArrayList;

import javafx.application.Platform;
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
import com.model.UserList;
import com.relief.App;

/**
 * Lets the logged-in user edit their profile, address, skills, household
 * and password. Changes are written to Users.json when they press Save.
 */
public class SettingsController {

    @FXML private Label usernameLabel;
    @FXML private TextField txt_firstName;
    @FXML private TextField txt_lastName;
    @FXML private TextField txt_age;
    @FXML private TextField txt_phone_number;

    @FXML private TextField txt_street;
    @FXML private TextField txt_city;
    @FXML private TextField txt_state;
    @FXML private TextField txt_zip;

    // Volunteer opt-in, question and skills (same section as Sign Up)
    @FXML private VBox skillsBox;
    @FXML private CheckBox check_volunteer;
    @FXML private VBox volunteerQuizBox;
    @FXML private TextField txt_volunteer_answer;
    @FXML private Label volunteerMessage;
    @FXML private VBox volunteerSkillsBox;
    @FXML private FlowPane skillsPane;

    @FXML private CheckBox check_family;
    @FXML private VBox familyBox;
    @FXML private TextField txt_family_name;
    @FXML private TextField txt_family_age;
    @FXML private VBox familyList;

    @FXML private CheckBox check_pet;
    @FXML private VBox petBox;
    @FXML private TextField txt_pet_name;
    @FXML private TextField txt_pet_type;
    @FXML private TextArea txt_pet_description;

    @FXML private PasswordField txt_current_password;
    @FXML private PasswordField txt_new_password;
    @FXML private PasswordField txt_confirm_password;

    @FXML private Label messageLabel;

    private final ReliefFacade facade = ReliefFacade.getInstance();
    private User user;
    private FamilyListEditor familyEditor;
    private VolunteerSection volunteer;

    @FXML
    private void initialize() {
        user = facade.getCurrentUser();
        if (user == null) {
            // runLater: the scene root can't be swapped while this page is still loading
            Platform.runLater(() -> {
                try {
                    App.setRoot("welcome");
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
            return;
        }

        // Same show/hide behaviour as the Sign Up page
        familyBox.visibleProperty().bind(check_family.selectedProperty());
        familyBox.managedProperty().bind(check_family.selectedProperty());
        petBox.visibleProperty().bind(check_pet.selectedProperty());
        petBox.managedProperty().bind(check_pet.selectedProperty());

        familyEditor = new FamilyListEditor(familyList, txt_family_name, txt_family_age, this::showError);

        // Same volunteer question + skills as Sign Up (see VolunteerSection)
        volunteer = new VolunteerSection(check_volunteer, volunteerQuizBox, txt_volunteer_answer,
                volunteerMessage, volunteerSkillsBox, skillsPane);

        loadUser();
    }

    /** Fills every field with the user's saved values. */
    private void loadUser() {
        usernameLabel.setText("@" + user.getUsername());
        txt_firstName.setText(user.getFirstName());
        txt_lastName.setText(user.getLastName());
        txt_age.setText(String.valueOf(user.getAge()));
        txt_phone_number.setText(user.getPhoneNumber());

        Address address = user.getAddress();
        if (address != null) {
            txt_street.setText(address.getStreet());
            txt_city.setText(address.getCity());
            txt_state.setText(address.getState());
            txt_zip.setText(address.getZip());
        }

        // Volunteers (anyone with skills) start checked and verified, with their skills ticked
        volunteer.load(user.getSkills());

        familyEditor.setMembers(user.getFamilyMembers());
        check_family.setSelected(!user.getFamilyMembers().isEmpty());

        // Split "Dog named Buddy. Scared of storms" back into the Sign Up pet fields
        check_pet.setSelected(user.hasPet());
        String[] pet = FormHelper.parsePetDescription(user.getPetDescription());
        txt_pet_name.setText(pet[0]);
        txt_pet_type.setText(pet[1]);
        txt_pet_description.setText(pet[2]);
    }

    @FXML
    void addFamilyMember(ActionEvent event) {
        hideMessage();
        familyEditor.addFromFields();
    }

    /** Verify button / Enter in the answer field (same as Sign Up). */
    @FXML
    void verifyVolunteer(ActionEvent event) {
        volunteer.verify();
    }

    @FXML
    void save(ActionEvent event) {
        hideMessage();

        // ---------- Read and validate everything first ----------
        String firstName = txt_firstName.getText().trim();
        String lastName = txt_lastName.getText().trim();
        String phone = txt_phone_number.getText().trim();
        String street = txt_street.getText().trim();
        String city = txt_city.getText().trim();
        String state = txt_state.getText().trim().toUpperCase();
        String zip = txt_zip.getText().trim();

        if (firstName.isEmpty() || lastName.isEmpty() || phone.isEmpty()
                || street.isEmpty() || city.isEmpty() || state.isEmpty() || zip.isEmpty()) {
            showError("Please fill in every profile and address field.");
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

        ArrayList<FamilyMember> family = new ArrayList<>();
        if (check_family.isSelected()) {
            family = familyEditor.collectMembers();
            if (family == null) {
                return; // a typed-in member was invalid; error already shown
            }
        }

        // Skills: same rules as Sign Up (opted in AND verified AND at least one skill)
        ArrayList<Skill> skills = volunteer.collectSkills(this::showError);
        if (skills == null) {
            return; // error already shown
        }

        // Pet: same fields and same saved format as Sign Up
        boolean hasPet = check_pet.isSelected();
        String petDescription = null;
        if (hasPet) {
            petDescription = FormHelper.buildPetDescription(
                    txt_pet_name.getText(), txt_pet_type.getText(), txt_pet_description.getText());
            if (petDescription == null) {
                showError("Tell us your pet's name, type, or a short description.");
                return;
            }
        }

        String newPassword = null;
        if (wantsPasswordChange()) {
            newPassword = validatePasswordChange();
            if (newPassword == null) {
                return; // error already shown
            }
        }

        // ---------- Everything is valid: apply and save ----------
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setAge(age);
        user.setPhoneNumber(phone);
        user.setAddress(new Address(street, city, state, zip));
        user.setSkills(skills);
        user.setFamilyMembers(family);
        user.setPet(hasPet, petDescription);
        if (newPassword != null) {
            user.setPassword(newPassword);
        }

        UserList.getInstance().save();

        // Show the saved state (e.g. a typed-in family member now appears in the list,
        // and someone who stopped volunteering will have to answer the question again)
        familyEditor.setMembers(user.getFamilyMembers());
        volunteer.load(user.getSkills());
        txt_family_name.clear();
        txt_family_age.clear();
        txt_current_password.clear();
        txt_new_password.clear();
        txt_confirm_password.clear();

        FormHelper.showMessage(messageLabel,
                newPassword != null ? "Your changes and new password have been saved." : "Your changes have been saved.",
                "success-label");
    }

    private boolean wantsPasswordChange() {
        return !txt_current_password.getText().isEmpty()
                || !txt_new_password.getText().isEmpty()
                || !txt_confirm_password.getText().isEmpty();
    }

    /** @return the new password, or null (with an error shown) if the change isn't valid */
    private String validatePasswordChange() {
        if (!txt_current_password.getText().equals(user.getPassword())) {
            showError("Your current password is incorrect.");
            return null;
        }
        String newPassword = txt_new_password.getText();
        if (newPassword.isEmpty()) {
            showError("Enter a new password.");
            return null;
        }
        if (!newPassword.equals(txt_confirm_password.getText())) {
            showError("The new passwords don't match.");
            return null;
        }
        return newPassword;
    }

    @FXML
    void backHome(ActionEvent event) throws IOException {
        App.setRoot("home");
    }

    @FXML
    void logout(ActionEvent event) throws IOException {
        facade.logout(); // also saves users, shelters and requests
        App.setRoot("welcome");
    }

    private void showError(String message) {
        FormHelper.showMessage(messageLabel, message, "error-label");
    }

    private void hideMessage() {
        FormHelper.hideMessage(messageLabel);
    }
}