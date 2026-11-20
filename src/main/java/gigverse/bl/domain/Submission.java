package gigverse.bl.domain;

import java.time.LocalDateTime;

public class Submission {

    private Long submissionId;
    private final String deliverable;
    private final String notes;
    private final LocalDateTime submittedAt;
    private final boolean late;

    Submission(Long submissionId, String deliverable, String notes, LocalDateTime submittedAt, boolean late) {
        this.submissionId = submissionId;
        this.deliverable = deliverable;
        this.notes = notes;
        this.submittedAt = submittedAt;
        this.late = late;
    }

    public static Submission restore(Long submissionId, String deliverable, String notes,
                                     LocalDateTime submittedAt, boolean late) {
        return new Submission(submissionId, deliverable, notes, submittedAt, late);
    }

    public void assignId(Long submissionId) {
        if (this.submissionId == null) {
            this.submissionId = submissionId;
        }
    }

    public Long getSubmissionId() {
        return submissionId;
    }

    public String getDeliverable() {
        return deliverable;
    }

    public String getNotes() {
        return notes;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public boolean isLate() {
        return late;
    }
}
