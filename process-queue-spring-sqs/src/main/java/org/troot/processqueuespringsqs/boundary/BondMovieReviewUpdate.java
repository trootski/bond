package org.troot.processqueuespringsqs.boundary;

import com.fasterxml.jackson.annotation.JsonProperty;

public class BondMovieReviewUpdate {

    @JsonProperty("catalog_order")
    private Integer catalogOrder;
    private String title;
    private String review;

    public Integer getCatalogOrder() {
        return catalogOrder;
    }

    public void setCatalogOrder(Integer catalogOrder) {
        this.catalogOrder = catalogOrder;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getReview() {
        return review;
    }

    public void setReview(String review) {
        this.review = review;
    }
}
