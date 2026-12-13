# &Music / And_Music

JavaFX 23.0.2 music player and catalog for OpenJDK 21 with PostgreSQL 17 and the Jamendo REST API.

## Requirements

- Linux (or Windows), OpenJDK 21, Maven, Docker Engine and Docker Compose.
- A graphical desktop and the operating system audio/media support for JavaFX Media.
- A Jamendo client ID for online search and streaming; the local catalog does not need it.

## Run on Linux

```sh
# Keep any existing local configuration.
test -f .env || cp .env.example .env
# For a new setup, edit .env and set DB_PASSWORD before starting Compose.
# Optional for online search, streaming and Discover
# export JAMENDO_CLIENT_ID='your-client-id'
docker compose up -d
# Wait until PostgreSQL accepts connections:
docker compose exec postgres pg_isready -U postgres -d and_music
mvn clean javafx:run
```

Run the readiness command again if the database is still starting. The application reads `DB_PASSWORD` and `DB_PORT` from the local `.env` file when these variables are absent from the process environment. The default database port is 5433.

## Recommendations and Discover Daily

Home suggests up to five playable public songs from the database, excluding favorites.
It uses all known genres of public favorites. With no known genre, any eligible song can appear.

Discover requests one page of up to 100 Jamendo tracks for the most frequent genre in
public favorites. The most recent favorite breaks a tie. Without a known genre it asks for
popular tracks. Home shows the first five of up to 20 results. Both views exclude favorites,
played tracks, duplicates and private songs. A short page may yield fewer than 20 results.
Refresh requests another page when available. With no Jamendo client ID or on a network
failure, Discover offers readable local files and retries Jamendo on the next visit.

The app calls its services sequentially on the JavaFX application thread. A slow HTTP
request may briefly block the interface. The normal Jamendo request timeout is five seconds.
JavaFX closes the database pool through MusicApp.stop() on exit.

Docker initializes the schema on the first startup of an empty volume. Existing databases from older commits may need `database/migrations/001_add_user_active.sql` (inspect the schema before applying a migration). Do not remove the data volume unless you deliberately want to delete all application data.

On Windows, start Maven from the project directory. For online features, set the `JAMENDO_CLIENT_ID` environment variable in PowerShell first.

## Linux desktop / WSLg audio

JavaFX Media needs the operating system audio libraries. JavaFX 23.0.2 supports the
FFmpeg 7 libraries on Debian 13 (`libavcodec61` and `libavformat61`). Use the matching
packages for your distribution. On Ubuntu 24.04, install
`libgtk-3-0t64`, `libavcodec60`, `libavformat60`, `libasound2t64`, `libasound2-plugins`,
`pulseaudio-utils` and `alsa-utils` as needed. If WSLg has no ALSA card, verify
`pactl info` and `speaker-test -D pulse -t sine -f 440 -c 2` (Ctrl+C to stop).
If PulseAudio works but the default ALSA device does not, back up any existing
`~/.asoundrc` and configure the default PCM and control devices as `type pulse`.
Do not overwrite a working native Linux audio configuration. Keep `.env` local.
Uploaded MP3 files use machine-local paths: a database copied from Windows may
reference files that must be migrated or uploaded again on Linux.

The queue opens inside the main window (queue button, close button or Escape).
Linux uses native window decorations; all player controls use vector graphics.

## Tests

```sh
mvn clean test
```

Docker must be running; Testcontainers creates an independent PostgreSQL test database. Queue tests do not require JavaFX or Docker.

## Playback

Double-click a song in a personal playlist or select it and press Play to start the queue. Switching languages keeps the current track, playback position and queue. Previous/next navigate that queue. The list button displays the queue and lets you select a song. The repeat button cycles normal playback, repeat one, repeat playlist and shuffle playlist (only normal and repeat one are available outside a playlist). Shuffle visits all tracks in random order before starting another shuffled cycle. The queue is a snapshot of the playlist when playback starts; reopen the playlist and select a track to refresh it after edits. The heart in the player adds/removes the current song from the private Favorite Songs collection after the track has been resolved in the database. It works for Jamendo tracks too. Removing a song from a playlist does not delete the song from the catalog.

## Architecture

JavaFX/FXML/CSS → controllers → services → DAO → PostgreSQL / Jamendo REST.
Spring JdbcTemplate and HikariCP manage database connections. Factory supplies services and DAO instances. The application stores settings with Java Preferences and supports English, Slovak and Ukrainian. JUnit and Testcontainers exercise the persistence and service layers.

## Security

Never commit `.env` or real credentials. If `.env` is already tracked, run `git rm --cached .env` (this keeps the local file), then commit the removal. Rotate any credentials that were previously committed; removing the file from the latest commit does not erase Git history.
