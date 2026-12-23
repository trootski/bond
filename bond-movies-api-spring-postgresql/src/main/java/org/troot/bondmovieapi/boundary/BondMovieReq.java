package org.troot.bondmovieapi.boundary;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.*;

public class BondMovieReq {
    @Size(max = 255)
    private String title;
    public String getTitle() {
        return title;
    }
    public void setTitle(String title) {
        this.title = title;
    }

    @Size(max = 60)
    private String runtime;
    public String getRuntime() {
        return runtime;
    }
    public void setRuntime(String runtime) {
        this.runtime = runtime;
    }

    @Size(max = 60)
    @JsonAlias("imdb_id")
    private String imdbid;
    public String getImdbid() {
        return imdbid;
    }
    public void setImdbid(String imdbid) {
        this.imdbid = imdbid;
    }

    @Size(max = 10000)
    private String synopsis;
    public String getSynopsis() {
        return synopsis;
    }
    public void setSynopsis(String synopsis) {
        this.synopsis = synopsis;
    }

    @Size(max = 10000)
    private String review;
    public String getReview() {
        return review;
    }
    public void setReview(String review) {
        this.review = review;
    }

    @Size(max = 20)
    private String movie_type;
    public String getMovie_type() {
        return movie_type;
    }
    public void setMovie_type(String movie_type) {
        this.movie_type = movie_type;
    }

    private Integer year;
    public Integer getYear() {
        return year;
    }
    public void setYear(Integer year) {
        this.year = year;
    }

    @Size(max = 255)
    private String poster;
    public String getPoster() {
        return poster;
    }
    public void setPoster(String poster) {
        this.poster = poster;
    }

    private Integer catalog_order;
    public Integer getCatalog_order() {
        return catalog_order;
    }
    public void setCatalog_order(Integer catalog_order) {
        this.catalog_order = catalog_order;
    }

    private String actor;
    public String getActor() {
        return actor;
    }
    public void setActor(String actor) {
        this.actor = actor;
    }

    private String director;
    public String getDirector() {
        return director;
    }
    public void setDirector(String director) {
        this.director = director;
    }
}
