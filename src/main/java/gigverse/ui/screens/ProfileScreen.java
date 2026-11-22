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
    private final ListView<String> skillsList = new ListView<>();
    private final Label payoutLabel = new Label();
    private final Label ratingLabel = new Label();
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
        TextField itemIdField = new TextField();
        TextField titleField = new TextField();
        TextArea descriptionField = new TextArea();
        descriptionField.setPrefRowCount(3);
        TextField categoryField = new TextField();
        TextField linkField = new TextField();
        TextField completionDateField = new TextField();
        completionDateField.setPromptText("YYYY-MM-DD");
        TextField itemSkillIdsField = new TextField();
        itemSkillIdsField.setPromptText("e.g. 1,2");

        Button saveItemButton = new Button("Save item");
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

        TextField deleteIdField = new TextField();
        deleteIdField.setPromptText("Item ID");
        Button deleteButton = new Button("Delete item");
        deleteButton.setOnAction(e -> run(() -> {
            Long id = parseLong(deleteIdField.getText());
            if (id == null) {
                throw new IllegalArgumentException("Item ID is required.");
            }
            config.profile().deleteItem(id);
            nav.success("Portfolio item deleted.");
            deleteIdField.clear();
            refresh();
        }));

        GridPane itemForm = new GridPane();
        itemForm.setHgap(8);
        itemForm.setVgap(8);
        itemForm.addRow(0, new Label("Item ID (blank=new)"), itemIdField);
        itemForm.addRow(1, new Label("Title"), titleField);
        itemForm.addRow(2, new Label("Description"), descriptionField);
        itemForm.addRow(3, new Label("Category"), categoryField);
        itemForm.addRow(4, new Label("Link/File"), linkField);
        itemForm.addRow(5, new Label("Completion date"), completionDateField);
        itemForm.addRow(6, new Label("Skill IDs"), itemSkillIdsField);

        TextField skillIdField = new TextField();
        skillIdField.setPromptText("Skill ID");
        Button addSkillButton = new Button("Add skill");
        addSkillButton.setOnAction(e -> run(() -> {
            config.profile().addSkill(parseLong(skillIdField.getText()));
            nav.success("Skill added.");
            skillIdField.clear();
            refresh();
        }));
        Button removeSkillButton = new Button("Remove skill");
        removeSkillButton.setOnAction(e -> run(() -> {
            config.profile().removeSkill(parseLong(skillIdField.getText()));
            nav.success("Skill removed.");
            skillIdField.clear();
            refresh();
        }));

        TextField accountRefField = new TextField();
        TextField accountTitleField = new TextField();
        TextField providerField = new TextField();
        Button setPayoutButton = new Button("Set payout account");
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
        payoutForm.addRow(0, new Label("Account ref"), accountRefField);
        payoutForm.addRow(1, new Label("Account title"), accountTitleField);
        payoutForm.addRow(2, new Label("Provider"), providerField);

        Button backButton = new Button("Back");
        backButton.getStyleClass().add("secondary");
        backButton.setOnAction(e -> nav.go(new DashboardScreen(nav, config)));

        portfolioList.setPrefHeight(140);
        skillsList.setPrefHeight(100);

        VBox root = new VBox(10,
                new Label("Freelancer Profile / Portfolio"),
                ratingLabel,
                new Label("Portfolio items"), portfolioList,
                itemForm, saveItemButton,
                new HBox(8, deleteIdField, deleteButton),
                new Label("Skills"), skillsList,
                availableSkillsLabel,
                new HBox(8, skillIdField, addSkillButton, removeSkillButton),
                new Label("Payout account"), payoutLabel, payoutForm, setPayoutButton,
                backButton
        );
        root.setPadding(new Insets(16));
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

            skillsList.getItems().setAll(profile.getSkills().stream()
                    .map(s -> s.getSkillId() + ": " + s.getName())
                    .collect(Collectors.toList()));

            String available = config.profile().availableSkills().stream()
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
