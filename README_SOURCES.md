# &Music – Použité knižnice a externé zdroje

Prehľad priamych závislostí, nástrojov a externých služieb projektu PAZ1c. Verzie zodpovedajú aktuálnemu súboru [pom.xml](pom.xml). Odkazy vedú na oficiálne stránky projektov alebo ich dokumentáciu. Uvedené sú konkrétne súbory s priamym použitím alebo konfiguráciou; pri rozsiahlych testovacích vrstvách sú uvedené príklady.

## 1. Knižnice deklarované v Maven

### OpenJFX – JavaFX Controls 23.0.2 (`org.openjfx:javafx-controls`)

- Zdroj: https://openjfx.io/javadoc/23/javafx.controls/module-summary.html
- Použitie: Grafické rozhranie, ovládacie prvky, zoznamy, dialógy a tlačidlá.
- Súbory:
  - [`src/main/java/sk/upjs/ics/controller/ArtistManagementController.java`](src/main/java/sk/upjs/ics/controller/ArtistManagementController.java)
  - [`src/main/java/sk/upjs/ics/controller/DiscoverController.java`](src/main/java/sk/upjs/ics/controller/DiscoverController.java)
  - [`src/main/java/sk/upjs/ics/controller/LoginController.java`](src/main/java/sk/upjs/ics/controller/LoginController.java)
  - [`src/main/java/sk/upjs/ics/controller/MainController.java`](src/main/java/sk/upjs/ics/controller/MainController.java)
  - [`src/main/java/sk/upjs/ics/controller/PlaylistController.java`](src/main/java/sk/upjs/ics/controller/PlaylistController.java)
  - [`src/main/java/sk/upjs/ics/controller/RegisterController.java`](src/main/java/sk/upjs/ics/controller/RegisterController.java)
  - [`src/main/java/sk/upjs/ics/controller/SearchController.java`](src/main/java/sk/upjs/ics/controller/SearchController.java)
  - [`src/main/java/sk/upjs/ics/controller/SongManagementController.java`](src/main/java/sk/upjs/ics/controller/SongManagementController.java)
  - [`src/main/java/sk/upjs/ics/controller/UserInfoController.java`](src/main/java/sk/upjs/ics/controller/UserInfoController.java)
  - [`src/main/java/sk/upjs/ics/SecretController.java`](src/main/java/sk/upjs/ics/SecretController.java)
  - [`src/main/java/sk/upjs/ics/ui/Icons.java`](src/main/java/sk/upjs/ics/ui/Icons.java)
  - [`src/main/java/sk/upjs/ics/ui/LanguageManager.java`](src/main/java/sk/upjs/ics/ui/LanguageManager.java)
  - [`src/main/java/sk/upjs/ics/ui/ThemeManager.java`](src/main/java/sk/upjs/ics/ui/ThemeManager.java)
  - [`src/main/java/sk/upjs/ics/ui/WindowFrame.java`](src/main/java/sk/upjs/ics/ui/WindowFrame.java)

### OpenJFX – JavaFX FXML 23.0.2 (`org.openjfx:javafx-fxml`)

- Zdroj: https://openjfx.io/javadoc/23/javafx.fxml/module-summary.html
- Použitie: Načítanie FXML, prepojenie rozhrania s kontrolérmi prostredníctvom `FXMLLoader` a `@FXML`.
- Súbory:
  - [`src/main/java/sk/upjs/ics/MusicApp.java`](src/main/java/sk/upjs/ics/MusicApp.java)
  - [`src/main/java/sk/upjs/ics/SecretController.java`](src/main/java/sk/upjs/ics/SecretController.java)
  - [`src/main/java/sk/upjs/ics/controller/ArtistManagementController.java`](src/main/java/sk/upjs/ics/controller/ArtistManagementController.java)
  - [`src/main/java/sk/upjs/ics/controller/DiscoverController.java`](src/main/java/sk/upjs/ics/controller/DiscoverController.java)
  - [`src/main/java/sk/upjs/ics/controller/LoginController.java`](src/main/java/sk/upjs/ics/controller/LoginController.java)
  - [`src/main/java/sk/upjs/ics/controller/MainController.java`](src/main/java/sk/upjs/ics/controller/MainController.java)
  - [`src/main/java/sk/upjs/ics/controller/PlaylistController.java`](src/main/java/sk/upjs/ics/controller/PlaylistController.java)
  - [`src/main/java/sk/upjs/ics/controller/RegisterController.java`](src/main/java/sk/upjs/ics/controller/RegisterController.java)
  - [`src/main/java/sk/upjs/ics/controller/SearchController.java`](src/main/java/sk/upjs/ics/controller/SearchController.java)
  - [`src/main/java/sk/upjs/ics/controller/SongManagementController.java`](src/main/java/sk/upjs/ics/controller/SongManagementController.java)
  - [`src/main/java/sk/upjs/ics/controller/UserInfoController.java`](src/main/java/sk/upjs/ics/controller/UserInfoController.java)
  - [`src/main/resources/sk/upjs/ics/ArtistManagement.fxml`](src/main/resources/sk/upjs/ics/ArtistManagement.fxml)
  - [`src/main/resources/sk/upjs/ics/Discover.fxml`](src/main/resources/sk/upjs/ics/Discover.fxml)
  - [`src/main/resources/sk/upjs/ics/Login.fxml`](src/main/resources/sk/upjs/ics/Login.fxml)
  - [`src/main/resources/sk/upjs/ics/Main.fxml`](src/main/resources/sk/upjs/ics/Main.fxml)
  - [`src/main/resources/sk/upjs/ics/Playlist.fxml`](src/main/resources/sk/upjs/ics/Playlist.fxml)
  - [`src/main/resources/sk/upjs/ics/Register.fxml`](src/main/resources/sk/upjs/ics/Register.fxml)
  - [`src/main/resources/sk/upjs/ics/Search.fxml`](src/main/resources/sk/upjs/ics/Search.fxml)
  - [`src/main/resources/sk/upjs/ics/Secret.fxml`](src/main/resources/sk/upjs/ics/Secret.fxml)
  - [`src/main/resources/sk/upjs/ics/SongManagement.fxml`](src/main/resources/sk/upjs/ics/SongManagement.fxml)
  - [`src/main/resources/sk/upjs/ics/Userinfo.fxml`](src/main/resources/sk/upjs/ics/Userinfo.fxml)

### OpenJFX – JavaFX Media 23.0.2 (`org.openjfx:javafx-media`)

- Zdroj: https://openjfx.io/javadoc/23/javafx.media/module-summary.html
- Použitie: Prehrávanie lokálnych a vzdialených zvukových súborov pomocou `Media` a `MediaPlayer`.
- Súbory:
  - [`src/main/java/sk/upjs/ics/player/AudioPlayer.java`](src/main/java/sk/upjs/ics/player/AudioPlayer.java)
  - [`src/main/java/sk/upjs/ics/player/PlaybackSession.java`](src/main/java/sk/upjs/ics/player/PlaybackSession.java)

### dotenv-java 3.2.0 (`io.github.cdimascio:dotenv-java`)

- Zdroj [dotenv-java](https://github.com/cdimascio/dotenv-java)
- Aplikácia číta lokálne nastavenia pripojenia k PostgreSQL. Premenné prostredia majú prednosť.
- Použitie v [DatabaseConnection.java](src/main/java/sk/upjs/ics/DatabaseConnection.java)

### PostgreSQL JDBC 42.7.5 (`org.postgresql:postgresql`)

- Zdroj: https://jdbc.postgresql.org/
- Použitie: JDBC ovládač pre PostgreSQL. Používa sa za behu prostredníctvom JDBC a HikariCP, nie priamym importom tried `org.postgresql` v uvedených súboroch.
- Súbory:
  - [`pom.xml`](pom.xml)
  - [`src/main/java/sk/upjs/ics/DatabaseConnection.java`](src/main/java/sk/upjs/ics/DatabaseConnection.java)
  - [`src/main/java/sk/upjs/ics/DatabaseTest.java`](src/main/java/sk/upjs/ics/DatabaseTest.java)

### Spring JDBC 6.2.11 (`org.springframework:spring-jdbc`)

- Zdroj: https://docs.spring.io/spring-framework/reference/data-access/jdbc.html
- Použitie: SQL operácie cez `JdbcTemplate`, mapovanie výsledkov a transakcie (`DataSourceTransactionManager`, `TransactionTemplate`).
- Súbory:
  - [`src/main/java/sk/upjs/ics/DatabaseConnection.java`](src/main/java/sk/upjs/ics/DatabaseConnection.java)
  - [`src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresAlbumDAO.java`](src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresAlbumDAO.java)
  - [`src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresArtistDAO.java`](src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresArtistDAO.java)
  - [`src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresFavoriteSongDAO.java`](src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresFavoriteSongDAO.java)
  - [`src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresGenreDAO.java`](src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresGenreDAO.java)
  - [`src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresMoodDAO.java`](src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresMoodDAO.java)
  - [`src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresPlaybackHistoryDAO.java`](src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresPlaybackHistoryDAO.java)
  - [`src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresPlaylistDAO.java`](src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresPlaylistDAO.java)
  - [`src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresSongDAO.java`](src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresSongDAO.java)
  - [`src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresUserDAO.java`](src/main/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresUserDAO.java)
  - [`src/main/java/sk/upjs/ics/DAO/postgresqlDAO/JamendoImportDAO.java`](src/main/java/sk/upjs/ics/DAO/postgresqlDAO/JamendoImportDAO.java)
  - [`src/test/java/sk/upjs/ics/DAO/postgresqlDAO/DaoTestBase.java`](src/test/java/sk/upjs/ics/DAO/postgresqlDAO/DaoTestBase.java)
  - [`src/test/java/sk/upjs/ics/service/ServiceTestBase.java`](src/test/java/sk/upjs/ics/service/ServiceTestBase.java)

### HikariCP 6.3.0 (`com.zaxxer:HikariCP`)

- Zdroj: https://github.com/brettwooldridge/HikariCP
- Použitie: Pool databázových spojení (`HikariConfig`, `HikariDataSource`).
- Súbory:
  - [`src/main/java/sk/upjs/ics/DatabaseConnection.java`](src/main/java/sk/upjs/ics/DatabaseConnection.java)

### Spring Security Crypto 6.5.3 (`org.springframework.security:spring-security-crypto`)

- Zdroj: https://docs.spring.io/spring-security/reference/features/integrations/cryptography.html
- Použitie: Hashovanie a overovanie hesiel pomocou `BCryptPasswordEncoder` a `PasswordEncoder`.
- Súbory:
  - [`src/main/java/sk/upjs/ics/service/RegisterService.java`](src/main/java/sk/upjs/ics/service/RegisterService.java)

### Jackson Databind 2.22.4 (`com.fasterxml.jackson.core:jackson-databind`)

- Zdroj: https://github.com/FasterXML/jackson-databind
- Použitie: Spracovanie JSON odpovedí Jamendo API pomocou `ObjectMapper` a `JsonNode`.
- Súbory:
  - [`src/main/java/sk/upjs/ics/api/JamendoClient.java`](src/main/java/sk/upjs/ics/api/JamendoClient.java)

### Project Lombok 1.18.46 (`org.projectlombok:lombok`)

- Zdroj: https://projectlombok.org/
- Použitie: Deklarovaná závislosť s rozsahom `compile`. V skontrolovaných modeloch ani ďalších skontrolovaných triedach sa nenašiel priamy import Lomboku; nejde o potvrdené použitie anotácií.
- Súbory:
  - [`pom.xml`](pom.xml)

### SLF4J JDK14 1.7.36 (`org.slf4j:slf4j-jdk14`)

- Zdroj: https://www.slf4j.org/
- Použitie: Deklarovaná runtime väzba pre logovanie cez `java.util.logging`. Priame použitie SLF4J v skontrolovaných aplikačných triedach nebolo zistené. Java loggery nie sú samy osebe SLF4J.
- Súbory:
  - [`pom.xml`](pom.xml)

### JUnit Jupiter 5.13.4 (`org.junit.jupiter:junit-jupiter`)

- Zdroj: https://junit.org/
- Použitie: Automatizované jednotkové a integračné testy, anotácie `@Test`, `@BeforeEach`, `@AfterEach` a assertions.
- Súbory:
  - [`src/test/java/sk/upjs/ics/api/JamendoClientTest.java`](src/test/java/sk/upjs/ics/api/JamendoClientTest.java)
  - [`src/test/java/sk/upjs/ics/player/PlaybackQueueTest.java`](src/test/java/sk/upjs/ics/player/PlaybackQueueTest.java)
  - [`src/test/java/sk/upjs/ics/DAO/postgresqlDAO/JamendoImportDAOTest.java`](src/test/java/sk/upjs/ics/DAO/postgresqlDAO/JamendoImportDAOTest.java)
  - [`src/test/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresSongDAOTest.java`](src/test/java/sk/upjs/ics/DAO/postgresqlDAO/PostgresSongDAOTest.java)
  - [`src/test/java/sk/upjs/ics/service/DiscoverServiceTest.java`](src/test/java/sk/upjs/ics/service/DiscoverServiceTest.java)
  - [`src/test/java/sk/upjs/ics/service/DiscoverOnlineTest.java`](src/test/java/sk/upjs/ics/service/DiscoverOnlineTest.java)
  - [`src/test/java/sk/upjs/ics/service/RecommendationServiceTest.java`](src/test/java/sk/upjs/ics/service/RecommendationServiceTest.java)
  - [`src/test/java/sk/upjs/ics/service/PlaybackServiceTest.java`](src/test/java/sk/upjs/ics/service/PlaybackServiceTest.java)
  - [`src/test/java/sk/upjs/ics/service/RegisterServiceTest.java`](src/test/java/sk/upjs/ics/service/RegisterServiceTest.java)
  - [`src/test/java/sk/upjs/ics/service/ServiceTestBase.java`](src/test/java/sk/upjs/ics/service/ServiceTestBase.java)

### Testcontainers PostgreSQL 1.21.4 (`org.testcontainers:postgresql`)

- Zdroj: https://java.testcontainers.org/modules/databases/postgres/
- Použitie: Dočasný PostgreSQL kontajner pre integračné testy. Priame použitie `PostgreSQLContainer` v TestDatabase; základné triedy testov ho využívajú nepriamo.
- Súbory:
  - [`src/test/java/sk/upjs/ics/TestDatabase.java`](src/test/java/sk/upjs/ics/TestDatabase.java)
  - [`src/test/java/sk/upjs/ics/DAO/postgresqlDAO/DaoTestBase.java`](src/test/java/sk/upjs/ics/DAO/postgresqlDAO/DaoTestBase.java)
  - [`src/test/java/sk/upjs/ics/service/ServiceTestBase.java`](src/test/java/sk/upjs/ics/service/ServiceTestBase.java)

## 2. Externé služby a nástroje

### Jamendo REST API v3.0

- Zdroj: https://developer.jamendo.com/v3.0/docs
- Použitie: Vyhľadávanie skladieb a albumov, denný výber, streamovanie a import metadát vrátane licenčných údajov. Jamendo nie je samostatná Maven knižnica.
- Súbory:
  - [`src/main/java/sk/upjs/ics/api/JamendoClient.java`](src/main/java/sk/upjs/ics/api/JamendoClient.java)
  - [`src/main/java/sk/upjs/ics/api/JamendoTrack.java`](src/main/java/sk/upjs/ics/api/JamendoTrack.java)
  - [`src/main/java/sk/upjs/ics/api/MusicTags.java`](src/main/java/sk/upjs/ics/api/MusicTags.java)
  - [`src/main/java/sk/upjs/ics/DAO/JamendoDAO.java`](src/main/java/sk/upjs/ics/DAO/JamendoDAO.java)
  - [`src/main/java/sk/upjs/ics/DAO/postgresqlDAO/JamendoImportDAO.java`](src/main/java/sk/upjs/ics/DAO/postgresqlDAO/JamendoImportDAO.java)
  - [`src/main/java/sk/upjs/ics/service/DiscoverService.java`](src/main/java/sk/upjs/ics/service/DiscoverService.java)
  - [`src/main/java/sk/upjs/ics/service/SearchService.java`](src/main/java/sk/upjs/ics/service/SearchService.java)
  - [`src/main/java/sk/upjs/ics/service/MusicService.java`](src/main/java/sk/upjs/ics/service/MusicService.java)
  - [`src/main/java/sk/upjs/ics/service/PlaybackService.java`](src/main/java/sk/upjs/ics/service/PlaybackService.java)
  - [`src/main/java/sk/upjs/ics/Factory.java`](src/main/java/sk/upjs/ics/Factory.java)
  - [`src/test/java/sk/upjs/ics/api/JamendoClientTest.java`](src/test/java/sk/upjs/ics/api/JamendoClientTest.java)
  - [`src/test/java/sk/upjs/ics/service/DiscoverOnlineTest.java`](src/test/java/sk/upjs/ics/service/DiscoverOnlineTest.java)

### PostgreSQL 17

- Zdroj: https://www.postgresql.org/ — https://hub.docker.com/_/postgres
- Použitie: Databázový server a SQL schéma.
- Súbory:
  - [`docker-compose.yml`](docker-compose.yml)
  - [`database/and_music_schema.sql`](database/and_music_schema.sql)
  - [`database/migrations/001_add_user_active.sql`](database/migrations/001_add_user_active.sql)
  - [`src/main/java/sk/upjs/ics/DatabaseConnection.java`](src/main/java/sk/upjs/ics/DatabaseConnection.java)
  - [`src/test/java/sk/upjs/ics/TestDatabase.java`](src/test/java/sk/upjs/ics/TestDatabase.java)

### Docker a Docker Compose

- Zdroj: https://docs.docker.com/compose/
- Použitie: Spustenie databázového kontajnera; Docker využívajú aj integračné testy.
- Súbory:
  - [`docker-compose.yml`](docker-compose.yml)
  - [`README.md`](README.md)
  - [`src/test/java/sk/upjs/ics/TestDatabase.java`](src/test/java/sk/upjs/ics/TestDatabase.java)

### Apache Maven Compiler Plugin 3.13.0

- Zdroj: https://maven.apache.org/plugins/maven-compiler-plugin/
- Použitie: Kompilácia zdrojového kódu pre Java 21.
- Súbory:
  - [`pom.xml`](pom.xml)

### JavaFX Maven Plugin 0.0.8

- Zdroj: https://github.com/openjfx/javafx-maven-plugin
- Použitie: Spustenie aplikácie cez `mvn javafx:run`.
- Súbory:
  - [`pom.xml`](pom.xml)
  - [`src/main/java/sk/upjs/ics/MusicApp.java`](src/main/java/sk/upjs/ics/MusicApp.java)

### Apache Maven Surefire Plugin 3.5.4

- Zdroj: https://maven.apache.org/surefire/maven-surefire-plugin/
- Použitie: Spúšťanie automatizovaných testov pri `mvn test`.
- Súbory:
  - [`pom.xml`](pom.xml)
  - [`.github/workflows/test.yml`](.github/workflows/test.yml)

### GitHub Actions – checkout v4, setup-java v4

- Zdroj: https://github.com/actions/checkout — https://github.com/actions/setup-java
- Použitie: Automatické zostavenie a testovanie projektu, príprava JDK 21.
- Súbory:
  - [`.github/workflows/test.yml`](.github/workflows/test.yml)

## 3. Štandardné API Java 21 (bez ďalšej knižnice)

Zdroj: https://docs.oracle.com/en/java/javase/21/docs/api/

- `java.net.http.HttpClient`: [`src/main/java/sk/upjs/ics/api/JamendoClient.java`](src/main/java/sk/upjs/ics/api/JamendoClient.java) – HTTP komunikácia.
- `java.sql`: [`src/main/java/sk/upjs/ics/DatabaseConnection.java`](src/main/java/sk/upjs/ics/DatabaseConnection.java) – JDBC rozhranie.
- `java.nio.file`: [`src/main/java/sk/upjs/ics/service/AudioStorageService.java`](src/main/java/sk/upjs/ics/service/AudioStorageService.java) – súborové operácie.
- `java.util.prefs`: [`src/main/java/sk/upjs/ics/ui/ThemeManager.java`](src/main/java/sk/upjs/ics/ui/ThemeManager.java) – uloženie nastavení témy.

## 4. Poznámka k zdrojom

Tento súbor eviduje knižnice, nástroje a dokumentáciu. Odkazy neznamenajú, že bol aplikačný kód z uvedených stránok doslovne prevzatý. Ak bol konkrétny úsek kódu prevzatý z internetu, podľa pravidiel PAZ1c musí byť jeho skutočná URL uvedená aj v komentári pri danom úseku. Pôvod vlastných obrázkov `easterEgg.jpg` a `maxresdefault.jpg` nebol overený; prípadný externý zdroj je potrebné doplniť. Licencie skladieb a obalov získaných z Jamendo sa riadia podmienkami príslušných diel.
