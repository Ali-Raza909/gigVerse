package gigverse.ui.screens;

import gigverse.bl.domain.FreelancerProfile;
import gigverse.bl.domain.PortfolioItem;
import gigverse.bl.domain.Skill;
import gigverse.bl.dto.PortfolioItemData;
import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

public class ProfileScreen extends Screen {

    private final AppConfig config;

    private final ListView<String> portfolioList = new ListView<>();
    private final ListView<Skill> skillsList = new ListView<>();
    private final Label payoutLabel = new Label();
    private final Label ratingLabel = new Label();
    private final javafx.scene.control.ComboBox<Skill> availableSkills = new javafx.scene.control.ComboBox<>();
    private final Label availableSkillsLabel = new Label();

    public ProfileScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    @Override
    protected void onShow() {
        refresh();
    }

    @Override
    protected Parent buildContent() {
        TextField itemIdField = gigverse.ui.Inputs.integer();
        itemIdField.setPromptText("Leave empty for a new project");
        TextField titleField = new TextField();
        TextArea descriptionField = new TextArea();
        descriptionField.setPrefRowCount(3);
        TextField categoryField = new TextField();
        TextField linkField = new TextField();
        TextField completionDateField = new TextField();
        completionDateField.setPromptText("YYYY-MM-DD");
        TextField itemSkillIdsField = gigverse.ui.Inputs.idList();
        itemSkillIdsField.setPromptText("e.g. 1,2");

        Button saveItemButton = new Button("Save project");
        saveItemButton.setOnAction(e -> run(() -> {
            PortfolioItemData data = new PortfolioItemData(
                    parseLong(itemIdField.getText()),
                    titleField.getText(),
                    descriptionField.getText(),
                    categoryField.getText(),
                    linkField.getText(),
                    parseDate(completionDateField.getText()),
                    parseSkillIds(itemSkillIdsField.getText())
            );
            config.profile().saveItem(data);
            nav.success("Portfolio item saved.");
            itemIdField.clear();
            titleField.clear();
            descriptionField.clear();
            categoryField.clear();
            linkField.clear();
            completionDateField.clear();
            itemSkillIdsField.clear();
            refresh();
        }));

        TextField deleteIdField = gigverse.ui.Inputs.integer();
        deleteIdField.setPromptText("Project number to delete");
        Button deleteButton = new Button("Delete project");
        deleteButton.setOnAction(e -> run(() -> {
            Long id = parseLong(deleteIdField.getText());
            if (id == null) {
                throw new IllegalArgumentException("Enter the number of the project to delete.");
            }
            config.profile().deleteItem(id);
            nav.success("Portfolio item deleted.");
            deleteIdField.clear();
            refresh();
        }));

        GridPane itemForm = new GridPane();
        itemForm.setHgap(8);
        itemForm.setVgap(8);
        itemForm.getStyleClass().add("form-panel");
        itemForm.addRow(0, new Label("Project number"), itemIdField);
        itemForm.addRow(1, new Label("Title"), titleField);
        itemForm.addRow(2, new Label("Description"), descriptionField);
        itemForm.addRow(3, new Label("Category"), categoryField);
        itemForm.addRow(4, new Label("Project link or file path"), linkField);
        itemForm.addRow(5, new Label("Completion date"), completionDateField);
        itemForm.addRow(6, new Label("Skill numbers"), itemSkillIdsField);

        availableSkills.setPromptText("Choose a skill");
        Button addSkillButton = new Button("Add skill");
        addSkillButton.disableProperty().bind(availableSkills.valueProperty().isNull());
        addSkillButton.setOnAction(e -> run(() -> {
            config.profile().addSkill(availableSkills.getValue().getSkillId());
            refresh();
            nav.success("Skill added.");
        }));
        Button removeSkillButton = new Button("Remove selected skill");
        removeSkillButton.getStyleClass().add("secondary");
        var selectedSkill = skillsList.getSelectionModel().selectedItemProperty();
        removeSkillButton.disableProperty().bind(selectedSkill.isNull());
        removeSkillButton.setOnAction(e -> run(() -> {
            config.profile().removeSkill(selectedSkill.get().getSkillId());
            refresh();
            nav.success("Skill removed.");
        }));

        TextField accountRefField = new TextField();
        TextField accountTitleField = new TextField();
        TextField providerField = new TextField();
        Button setPayoutButton = new Button("Save payout account");
        setPayoutButton.setOnAction(e -> run(() -> {
            config.profile().setPayoutAccount(
                    accountRefField.getText(),
                    accountTitleField.getText(),
                    providerField.getText()
            );
            nav.success("Payout account saved.");
            refresh();
        }));

        GridPane payoutForm = new GridPane();
        payoutForm.setHgap(8);
        payoutForm.setVgap(8);
        payoutForm.getStyleClass().add("form-panel");
        payoutForm.addRow(0, new Label("Account number or IBAN"), accountRefField);
        payoutForm.addRow(1, new Label("Account holder’s name"), accountTitleField);
        payoutForm.addRow(2, new Label("Bank or wallet provider"), providerField);


        portfolioList.setPrefHeight(140);
        skillsList.setPrefHeight(100);

        var choosePhoto = new Button("Change photo");
        choosePhoto.getStyleClass().add("secondary");
        choosePhoto.setOnAction(e -> run(nav::choosePhoto));
        var name = new Label(nav.accountName());
        name.getStyleClass().add("section-title");
        var identity = new HBox(14, nav.portrait(64), new VBox(3, name, ratingLabel), choosePhoto);
        identity.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        portfolioList.setPlaceholder(new Label("No projects yet. Add a finished project to your portfolio."));
        skillsList.setPlaceholder(new Label("Add a skill to discover matching gigs."));
        var editProject = new javafx.scene.control.TitledPane("Add or edit a project",
                new VBox(10, itemForm, availableSkillsLabel, saveItemButton, new HBox(8, deleteIdField, deleteButton)));
        editProject.setExpanded(false);
        var work = new VBox(12, portfolioList, editProject);
        var skills = new VBox(12, new HBox(8, availableSkills, addSkillButton), skillsList, removeSkillButton);
        var payout = new VBox(12, payoutLabel, payoutForm, setPayoutButton);
        var pages = java.util.List.of(work, skills, payout);
        var titles = java.util.List.of("Portfolio projects", "Skills", "Payout account");
        var group = new javafx.scene.control.ToggleGroup();
        var links = new HBox(6);
        var pane = new VBox(12, links, work);
        for (int i = 0; i < pages.size(); i++) {
            final VBox page = pages.get(i);
            var tab = new javafx.scene.control.ToggleButton(titles.get(i));
            tab.getStyleClass().add("portfolio-tab");
            tab.setToggleGroup(group);
            tab.setSelected(i == 0);
            tab.setOnAction(e -> {
                tab.setSelected(true);
                pane.getChildren().set(1, page);
            });
            links.getChildren().add(tab);
        }
        editProject.setAnimated(false);
        identity.getStyleClass().add("profile-identity");
        VBox root = new VBox(16, gigverse.ui.Theme.pageHeading("Freelancer profile", "My portfolio", "Keep your proof of work, skills, and payout details current."), identity, pane);
        root.setPadding(new Insets(16));
        root.getStyleClass().add("workspace-sheet");
        return root;
    }

    private void refresh() {
        run(() -> {
            FreelancerProfile profile = config.profile().openPortfolio();
            ratingLabel.setText(profile.getRatingCount() == 0 ? "No freelancer reviews yet."
                    : String.format("Freelancer rating: %.2f / 5 (%d reviews)", profile.getAverageRating(), profile.getRatingCount()));

            portfolioList.getItems().setAll(profile.getPortfolio().stream()
                    .map(this::formatPortfolioItem)
                    .collect(Collectors.toList()));

            skillsList.getItems().setAll(profile.getSkills());
            var catalog = config.profile().availableSkills();
            availableSkills.setValue(null);
            availableSkills.getItems().setAll(catalog.stream().filter(skill -> !profile.getSkills().contains(skill)).toList());
            String available = catalog.stream()
                    .map(s -> s.getSkillId() + "=" + s.getName())
                    .collect(Collectors.joining(", "));
            availableSkillsLabel.setText("Available skills: " + (available.isBlank() ? "(none)" : available));

            if (profile.getPayoutAccount() == null) {
                payoutLabel.setText("No payout account set.");
            } else {
                payoutLabel.setText("Current: " + profile.getPayoutAccount().getMaskedAccountRef()
                        + " (" + profile.getPayoutAccount().getProvider() + ")");
            }
        });
    }

    private String formatPortfolioItem(PortfolioItem item) {
        String skills = item.getSkills() == null ? "" : item.getSkills().stream()
                .map(Skill::getName).collect(Collectors.joining(", "));
        return "#" + item.getItemId() + " | " + item.getTitle() + " | " + item.getCategory()
                + " | " + item.getCompletionDate() + " | " + item.getLinkOrFile()
                + (skills.isBlank() ? "" : " | skills: " + skills);
    }

    private Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Long.parseLong(value.trim());
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return LocalDate.parse(value.trim());
    }

    private Set<Long> parseSkillIds(String value) {
        if (value == null || value.isBlank()) {
            return Set.of();
        }
        Set<Long> ids = new LinkedHashSet<>();
        for (String part : value.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                ids.add(Long.parseLong(trimmed));
            }
        }
        return ids;
    }
}
