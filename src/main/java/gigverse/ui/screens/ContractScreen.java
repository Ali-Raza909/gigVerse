package gigverse.ui.screens;

import gigverse.bl.domain.ContractStatus;
import gigverse.bl.dto.ContractSummary;
import gigverse.bl.dto.MilestoneView;
import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.List;

public class ContractScreen extends Screen {
    private final AppConfig config;
    private final Long initial;
    private final ComboBox<ContractSummary> picker = new ComboBox<>();
    private final VBox content = new VBox(16);

    public ContractScreen(Navigator nav, AppConfig config) {
        this(nav, config, null);
    }

    ContractScreen(Navigator nav, AppConfig config, Long initial) {
        super(nav);
        this.config = config;
        this.initial = initial;
    }

    @Override protected Parent buildContent() {
        picker.setPromptText("Select a contract");
        picker.setMaxWidth(Double.MAX_VALUE);
        picker.valueProperty().addListener((obs, old, selected) -> {
            if (selected != null) run(() -> display(selected));
        });
        run(() -> {
            picker.getItems().setAll(config.contracts().myContracts());
            picker.getItems().stream().filter(c -> c.contractId().equals(initial)).findFirst()
                    .ifPresentOrElse(picker::setValue, () -> picker.getSelectionModel().selectFirst());
            if (picker.getItems().isEmpty()) {
                content.getChildren().setAll(DeskLayout.text("Your contracts will appear here once a bid is accepted.", "page-copy"));
                picker.setDisable(true);
            }
        });
        return new VBox(16, DeskLayout.field("Your contracts", picker), content);
    }

    private void display(ContractSummary c) {
        boolean freelancer = config.session().currentUserId().equals(c.freelancerId());
        var heading = DeskLayout.text(c.title(), "page-title");
        var meta = DeskLayout.text("Contract #" + c.contractId() + "   /   Accepted bid #" + c.bidId(), "muted");
        var parties = config.contracts().parties(c.contractId());
        var terms = new FlowPane(28, 10, fact("Client", parties.client() + (freelancer ? "" : " (you)")),
                fact("Freelancer", parties.freelancer() + (freelancer ? " (you)" : "")),
                fact("Agreed amount", DeskLayout.money(c.agreedAmount())), fact("Deadline", c.deadline().toString()),
                fact("Status", readable(c.status().name())));
        terms.getStyleClass().add("panel");
        VBox schedule = DeskLayout.panel("Milestones");
        VBox review = DeskLayout.panel("Submission and payment");
        List<MilestoneView> milestones = config.contracts().milestones(c.contractId());
        var allocated = milestones.stream().map(MilestoneView::amount).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        schedule.getChildren().add(DeskLayout.text(DeskLayout.money(allocated) + " of " + DeskLayout.money(c.agreedAmount()) + " allocated", "muted"));
        var group = new ToggleGroup();
        for (var m : milestones) {
            var row = new RadioButton();
            row.setToggleGroup(group);
            var card = DeskLayout.choice(row, m.title(), DeskLayout.text("Due " + m.due() + "   /   "
                    + DeskLayout.money(m.amount()), "muted"), DeskLayout.text(readable(m.status().name()), "status-pill"));
            row.selectedProperty().addListener((obs, old, chosen) -> {
                if (chosen) detail(review, c, m, freelancer);
            });
            schedule.getChildren().add(card);
            if (group.getSelectedToggle() == null) row.setSelected(true);
        }
        if (milestones.isEmpty()) review.getChildren().add(DeskLayout.text("Submitted work and payment status appear here as milestones progress.", "muted"));
        var manage = new Button("Manage milestones");
        manage.getStyleClass().add("secondary");
        manage.setOnAction(e -> nav.go(new MilestonesScreen(nav, config, c.contractId(), null)));
        schedule.getChildren().add(manage);
        content.getChildren().setAll(heading, meta, terms, DeskLayout.columns(schedule, review, 55, 660));
        if (freelancer && c.status() == ContractStatus.PENDING_AGREEMENT) {
            var confirm = new Button("Confirm contract");
            confirm.setOnAction(e -> run(() -> {
                config.contracts().confirmContract(c.contractId());
                nav.go(new ContractScreen(nav, config, c.contractId()));
                nav.success("Contract confirmed.");
            }));
            content.getChildren().add(confirm);
        }
    }

    private void detail(VBox panel, ContractSummary c, MilestoneView m, boolean freelancer) {
        panel.getChildren().setAll(DeskLayout.text("Submission and payment", "section-title"), fact("Milestone", m.title()));
        if (m.deliverable() == null) panel.getChildren().add(DeskLayout.text("No submission yet.", "muted"));
        else {
            var link = new TextField(m.deliverable());
            link.setEditable(false);
            panel.getChildren().add(DeskLayout.field("Submitted work", link));
            if (m.notes() != null && !m.notes().isBlank()) panel.getChildren().add(fact("Freelancer notes", m.notes()));
        }
        panel.getChildren().add(fact("Payment status", m.paymentStatus() == null ? "No payment recorded" : readable(m.paymentStatus())));
        var open = new Button(freelancer ? "Open work submission" : "Review work and payment");
        open.setOnAction(e -> nav.go(freelancer ? new SubmitWorkScreen(nav, config, c.contractId(), m.id())
                : new PaymentScreen(nav, config, c.contractId(), m.id())));
        panel.getChildren().add(open);
    }

    private VBox fact(String name, String value) {
        return new VBox(4, DeskLayout.text(name, "muted"), DeskLayout.text(value, "field-caption"));
    }

    private String readable(String status) {
        return status.substring(0, 1) + status.substring(1).toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
    }
}
