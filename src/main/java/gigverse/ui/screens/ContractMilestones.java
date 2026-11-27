package gigverse.ui.screens;

import gigverse.bl.controller.ContractController;
import gigverse.bl.dto.ContractSummary;
import gigverse.bl.dto.MilestoneView;
import gigverse.bl.exception.BusinessRuleException;
import gigverse.bl.exception.GigVerseException;
import gigverse.ui.ErrorHandler;
import gigverse.ui.Navigator;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;

final class ContractMilestones extends VBox {
    private final ContractController controller;
    private final ComboBox<ContractSummary> contracts = new ComboBox<>();
    private final ListView<MilestoneView> milestones = new ListView<>();
    private final Label description = new Label();

    ContractMilestones(ContractController controller, Navigator nav) {
        super(6);
        this.controller = controller;
        contracts.setPromptText("Select your contract");
        milestones.setPrefHeight(145);
        description.setWrapText(true);
        milestones.setPlaceholder(new Label("No milestones for this contract."));
        milestones.getSelectionModel().selectedItemProperty().addListener((o, old, item) ->
                description.setText(item == null ? "" : item.description()));
        getChildren().addAll(new Label("Contract"), contracts, new Label("Milestones"), milestones, description);
        contracts.valueProperty().addListener((o, previous, current) -> {
            try {
                refresh();
            } catch (GigVerseException ex) {
                ErrorHandler.show(nav, ex);
            }
        });
        try {
            contracts.getItems().setAll(controller.myContracts());
            contracts.getSelectionModel().selectFirst();
            if (contracts.getItems().isEmpty()) milestones.setPlaceholder(new Label("Milestones appear here once you have a contract."));
        } catch (GigVerseException ex) {
            ErrorHandler.show(nav, ex);
        }
    }

    javafx.beans.binding.BooleanBinding noMilestone() {
        return milestones.getSelectionModel().selectedItemProperty().isNull();
    }

    void onMilestoneChange(Runnable action) {
        milestones.getSelectionModel().selectedItemProperty().addListener((o, previous, current) -> action.run());
    }

    void refresh() {
        milestones.getItems().clear();
        if (contracts.getValue() != null) milestones.getItems().setAll(controller.milestones(contractId()));
    }

    long contractId() {
        if (contracts.getValue() == null) throw new BusinessRuleException("Select a contract first.");
        return contracts.getValue().contractId();
    }

    long milestoneId() {
        MilestoneView item = milestones.getSelectionModel().getSelectedItem();
        if (item == null) throw new BusinessRuleException("Select a milestone first.");
        return item.id();
    }
}
