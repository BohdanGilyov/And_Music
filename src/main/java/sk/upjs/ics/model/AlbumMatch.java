package sk.upjs.ics.model;

/** Catalog entry with independent database and Jamendo identifiers. */
public record AlbumMatch(Long localId, Long jamendoId, String title, String artist) {}
