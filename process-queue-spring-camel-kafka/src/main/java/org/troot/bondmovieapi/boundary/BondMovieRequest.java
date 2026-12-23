package org.troot.bondmovieapi.boundary;


import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

public class BondMovieRequest {

    @JsonAlias("order")
    private Integer catalogOrder;
    private String review;
    private String title;

    @JsonProperty("catalog_order")
    public Integer getCatalogOrder() {
        return catalogOrder;
    }
    public void setCatalogOrder(Integer catalogOrder) {
        this.catalogOrder = catalogOrder;
    }

    public String getReview() {
        return review;
    }
    public void setReview(String review) {
        this.review = review;
    }

    public String getTitle() {
        return title;
    }
    public void setTitle(String title) {
        this.title = title;
    }

    @Override
    public String toString() {
        return "Catalog order: " + this.catalogOrder + ", Review: " + this.review + ", Title: " + this.title;
    }
}
