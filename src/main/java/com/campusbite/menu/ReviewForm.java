package com.campusbite.menu;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * M3 Menu Catalogue (owner: Pasha).
 * The review form (business rule 8): rating 1-5, comment at most 500 characters.
 */
public class ReviewForm {

    @NotNull(message = "Please choose a rating")
    @Min(value = 1, message = "Rating must be 1 to 5")
    @Max(value = 5, message = "Rating must be 1 to 5")
    private Integer rating;

    @Size(max = 500, message = "The comment can be at most 500 characters")
    private String comment;

    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
