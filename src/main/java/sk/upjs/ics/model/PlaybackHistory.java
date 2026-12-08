package sk.upjs.ics.model;
import java.time.OffsetDateTime;

public class PlaybackHistory {
    private Long id;
    private long userId;
    private long songId;
    private OffsetDateTime playedAt;
    private int progressSeconds;
    private boolean completed;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public long getSongId() { return songId; }
    public void setSongId(long songId) { this.songId = songId; }
    public OffsetDateTime getPlayedAt() { return playedAt; }
    public void setPlayedAt(OffsetDateTime playedAt) { this.playedAt = playedAt; }
    public int getProgressSeconds() { return progressSeconds; }
    public void setProgressSeconds(int progressSeconds) { this.progressSeconds = progressSeconds; }
    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }
}
