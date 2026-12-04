package sk.upjs.ics.model;

import java.time.LocalDate;

public class Album {

    private Long id;
    private Long jamendoId;
    private long artistId;
    private String title;
    private LocalDate releaseDate;
    private String coverUrl;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getJamendoId() {
        return jamendoId;
    }

    public void setJamendoId(Long jamendoId) {
        this.jamendoId = jamendoId;
    }

    public long getArtistId() {
        return artistId;
    }

    public void setArtistId(long artistId) {
        this.artistId = artistId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    public void setReleaseDate(LocalDate releaseDate) {
        this.releaseDate = releaseDate;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }
}