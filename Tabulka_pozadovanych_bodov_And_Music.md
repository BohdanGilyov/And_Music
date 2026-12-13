# Tabuľka požadovaných bodov – &music

## Požadované body

| Črta | Požadované body | Zdôvodnenie, ak nie je zrejmé |
| --- | ---: | --- |
| entity | 6 | 9 entít: `User`, `Artist`, `Album`, `Song`, `Playlist`, `Genre`, `Mood`, obľúbené skladby a história prehrávania. Databáza obsahuje 11 tabuliek vrátane prepojovacích tabuliek. Na získanie 6 bodov postačuje 7 entít. |
| okná | 6 | 7 samostatných okien/scén: `Login.fxml`, `Register.fxml`, `Main.fxml`, `Userinfo.fxml`, `Playlist.fxml`, `ArtistManagement.fxml`, `SongManagement.fxml`. Za 7 okien požadujeme 5 bodov a 1 dodatočný bod za komplexné hlavné okno (prehrávač, knižnica, odporúčania, vyhľadávanie s filtrami, front prehrávania). Vnorené pohľady Search a Discover nepočítame ako samostatné okná. |
| SQL | 4 | PostgreSQL 17 (2 + 2 body), Spring `JdbcTemplate`, connection pool `HikariCP`, Docker Compose. |
| NoSQL | 0 | NoSQL databázu nepoužívame. |
| DAO | 2 | Rozhrania `UserDAO`, `ArtistDAO`, `AlbumDAO`, `SongDAO`, `PlaylistDAO`, `GenreDAO`, `MoodDAO`, `FavoriteSongDAO`, `PlaybackHistoryDAO` a ich PostgreSQL implementácie. Väzby M:N sú obsluhované príslušnými DAO. |
| Factory | 1 | `Factory.INSTANCE` zabezpečuje vytváranie a poskytovanie DAO a servisných objektov. |
| REST DAO | 2 | `JamendoDAO` a jeho implementácia `JamendoClient` komunikujú s externým Jamendo REST API prostredníctvom HTTP a spracúvajú JSON odpovede. Vyhľadávanie skladieb, albumov a objavovanie hudby. |
| unit testy | 5 | JUnit 5 a Testcontainers: integračné testy všetkých 9 PostgreSQL DAO a `JamendoImportDAO`. Dodatočne testujeme napr. `RegisterService`, `RecommendationService`, `DiscoverService`, `AudioStorageService`, `PlaybackQueue` a `JamendoClient`. Požadujeme 3 + 2 body za pokrytie DAO a ďalších tried. |
| prispôsobivý layout | 1 | JavaFX `BorderPane`, `HBox`, `VBox`, `ScrollPane`, `hgrow` a `vgrow`; prispôsobovanie hlavného okna, playlistov a formulárov pri zmene veľkosti. |
| netradičná technológia | 2 | JavaFX Media – samostatne naštudovaná knižnica na prehrávanie lokálnych MP3 súborov a streamovanie hudby, ovládanie hlasitosti, posun v skladbe a spracovanie udalostí prehrávača. |
| dizajn | 2 | Vlastný vizuálny návrh hudobnej aplikácie, CSS, vektorové ikony a prehrávač; svetlý a tmavý mód prepínateľný cez GUI (`ThemeManager`). |
| viacjazyčnosť | 1 | Angličtina, slovenčina a ukrajinčina; `ResourceBundle`, `LanguageManager`, systémový jazyk pri prvom spustení, angličtina ako náhradný jazyk, uloženie preferencie a zmena jazyka bez reštartu aplikácie. |
| kreativita | 1 | Prepojenie lokálnej hudobnej knižnice s Jamendo, personalizované odporúčania, denný výber nepočúvaných skladieb a správa profilov interpretov viacerými používateľmi. |
| **Spolu** | **33** | **Požadované body za prvú obhajobu.** |
