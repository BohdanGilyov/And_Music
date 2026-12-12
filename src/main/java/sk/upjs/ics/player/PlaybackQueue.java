package sk.upjs.ics.player;

import sk.upjs.ics.model.SearchResult;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.HashSet;
import java.util.Set;

/** Playback order independent of JavaFX. A queue is a snapshot of the selected playlist. */
public final class PlaybackQueue {
    public enum Mode { OFF, ONE, ALL, SHUFFLE }
    private final Random random;
    private List<SearchResult> original = List.of();
    private final List<SearchResult> order = new ArrayList<>();
    // A chain of failures must terminate even when the playlist is repeating.
    private final Set<SearchResult> failed = new HashSet<>();
    private int index = -1;
    private boolean playlist;
    private Mode mode = Mode.OFF;

    public PlaybackQueue() { this(new Random()); }
    PlaybackQueue(Random random) { this.random = Objects.requireNonNull(random); }

    public void start(SearchResult selected, List<SearchResult> tracks, boolean playlist) {
        Objects.requireNonNull(selected);
        failed.clear();
        this.playlist = playlist;
        original = tracks.stream().filter(SearchResult::playable).distinct().toList();
        if (!original.contains(selected)) original = List.of(selected);
        if (!playlist && (mode == Mode.ALL || mode == Mode.SHUFFLE)) mode = Mode.OFF;
        rebuild(selected);
    }

    private void rebuild(SearchResult selected) {
        order.clear();
        order.addAll(original);
        if (mode == Mode.SHUFFLE && selected != null) {
            order.remove(selected);
            Collections.shuffle(order, random);
            order.add(0, selected);
        }
        index = order.indexOf(selected);
    }

    public Mode cycleMode() {
        SearchResult selected = current();
        Mode previous = mode;
        mode = switch (mode) {
            case OFF -> Mode.ONE;
            case ONE -> playlist ? Mode.ALL : Mode.OFF;
            case ALL -> Mode.SHUFFLE;
            case SHUFFLE -> Mode.OFF;
        };
        if (mode == Mode.SHUFFLE || previous == Mode.SHUFFLE) rebuild(selected);
        return mode;
    }
    public Mode mode() { return mode; }
    public List<SearchResult> tracks() { return List.copyOf(order); }
    public int index() { return index; }
    public SearchResult current() { return index < 0 || index >= order.size() ? null : order.get(index); }
    public SearchResult select(int position) {
        if (position < 0 || position >= order.size()) return null;
        failed.clear();
        index = position;
        return current();
    }
    public boolean hasNext() { return index >= 0 && (index + 1 < order.size() || loops()); }
    public boolean hasPrevious() { return index > 0 || (index == 0 && loops()); }
    private boolean loops() { return !order.isEmpty() && (mode == Mode.ALL || mode == Mode.SHUFFLE); }
    /** Skip broken tracks once each, including in repeat-one mode. Do not reshuffle mid-recovery. */
    public SearchResult afterFailure() {
        if (current() == null) return null;
        failed.add(current());
        int count = loops() ? order.size() - 1 : order.size() - index - 1;
        for (int step = 1; step <= count; step++) {
            int candidate = (index + step) % order.size();
            if (!failed.contains(order.get(candidate))) {
                index = candidate;
                return current();
            }
        }
        failed.clear();
        return null;
    }

    public SearchResult next(boolean automatic) {
        failed.clear();
        if (automatic && mode == Mode.ONE) return current();
        if (index < 0) return null;
        if (index + 1 < order.size()) return select(index + 1);
        if (!loops()) return null;
        if (mode == Mode.SHUFFLE && order.size() > 1) {
            SearchResult last = current();
            Collections.shuffle(order, random);
            if (order.getFirst().equals(last)) Collections.swap(order, 0, 1);
        }
        return select(0);
    }
    public SearchResult previous() {
        if (index > 0) return select(index - 1);
        return index == 0 && loops() ? select(order.size() - 1) : null;
    }
}
