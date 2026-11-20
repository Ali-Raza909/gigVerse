package gigverse.bl.domain;

import gigverse.bl.exception.ValidationException;

import java.util.UUID;

public abstract class Profile {

    private double averageRating;
    private int ratingCount;

    protected Profile() {
        this.averageRating = 0;
        this.ratingCount = 0;
    }

    protected Profile(double averageRating, int ratingCount) {
        this.averageRating = averageRating;
        this.ratingCount = ratingCount;
    }

    public final void addRating(int rating) {
        if (rating < 1 || rating > 5) {
            throw new ValidationException("rating", "Rating must be between 1 and 5.");
        }
        averageRating = (averageRating * ratingCount + rating) / (ratingCount + 1);
        ratingCount++;
    }

    public double getAverageRating() {
        return averageRating;
    }

    public int getRatingCount() {
        return ratingCount;
    }

    public abstract UUID getUserId();

    public abstract String roleName();
}
