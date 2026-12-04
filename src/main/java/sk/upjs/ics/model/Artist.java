package sk.upjs.ics.model;

public class Artist {

    private Long id;
    private Long jamendoId;
    private String name;
    private String description;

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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}