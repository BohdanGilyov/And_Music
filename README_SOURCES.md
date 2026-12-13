# &Music – knižnice a zdroje

Verzie priamych závislostí a doplnkov určuje [pom.xml](pom.xml). Pri každej knižnici je odkaz na jej projekt alebo dokumentáciu a príklad použitia v aplikácii.

## Používateľské rozhranie a prehrávanie

| Knižnica | Verzia | Použitie v projekte |
| --- | --- | --- |
| [JavaFX Controls](https://openjfx.io/javadoc/23/javafx.controls/module-summary.html) · `org.openjfx:javafx-controls` | 23.0.2 | [MainController](src/main/java/sk/upjs/ics/controller/MainController.java) vytvára ovládacie prvky prehrávača. [PlaylistController](src/main/java/sk/upjs/ics/controller/PlaylistController.java) zobrazuje zoznamy skladieb. |
| [JavaFX FXML](https://openjfx.io/javadoc/23/javafx.fxml/module-summary.html) · `org.openjfx:javafx-fxml` | 23.0.2 | [MusicApp](src/main/java/sk/upjs/ics/MusicApp.java) načíta [Login.fxml](src/main/resources/sk/upjs/ics/Login.fxml). Ďalšie [pohľady FXML](src/main/resources/sk/upjs/ics) sú prepojené s [kontrolérmi](src/main/java/sk/upjs/ics/controller). |
| [JavaFX Media](https://openjfx.io/javadoc/23/javafx.media/module-summary.html) · `org.openjfx:javafx-media` | 23.0.2 | [AudioPlayer](src/main/java/sk/upjs/ics/player/AudioPlayer.java) používa `Media` a `MediaPlayer`. [PlaybackSession](src/main/java/sk/upjs/ics/player/PlaybackSession.java) reaguje na udalosti prehrávania. |

JavaFX Controls poskytuje aj závislosti [JavaFX Base](https://openjfx.io/javadoc/23/javafx.base/module-summary.html) a [JavaFX Graphics](https://openjfx.io/javadoc/23/javafx.graphics/module-summary.html). [ThemeManager](src/main/java/sk/upjs/ics/ui/ThemeManager.java) prepína štýly z [theme.css](src/main/resources/sk/upjs/ics/theme.css). [Icons](src/main/java/sk/upjs/ics/ui/Icons.java) kreslí ikony pomocou `SVGPath`.

## Databáza, konfigurácia a účty

| Knižnica | Verzia | Použitie v projekte |
| --- | --- | --- |
| [dotenv-java](https://github.com/cdimascio/dotenv-java) · `io.github.cdimascio:dotenv-java` | 3.2.0 | [DatabaseConnection](src/main/java/sk/upjs/ics/DatabaseConnection.java) číta `DB_PASSWORD` a `DB_PORT` z prostredia alebo zo súboru `.env`. |
| [PostgreSQL JDBC](https://jdbc.postgresql.org/) · `org.postgresql:postgresql` | 42.7.5 | Ovládač JDBC pripája aplikáciu k PostgreSQL. [DatabaseTest](src/main/java/sk/upjs/ics/DatabaseTest.java) overuje spojenie a číta žánre. |
| [HikariCP](https://github.com/brettwooldridge/HikariCP) · `com.zaxxer:HikariCP` | 6.3.0 | [DatabaseConnection](src/main/java/sk/upjs/ics/DatabaseConnection.java) vytvára a zatvára fond databázových spojení. |
| [Spring JDBC](https://docs.spring.io/spring-framework/reference/data-access/jdbc.html) · `org.springframework:spring-jdbc` | 6.2.11 | [Implementácie DAO](src/main/java/sk/upjs/ics/DAO/postgresqlDAO) používajú `JdbcTemplate` na SQL operácie a mapovanie riadkov. [JamendoImportDAO](src/main/java/sk/upjs/ics/DAO/postgresqlDAO/JamendoImportDAO.java) ukladá údaje v transakcii. |
| [Spring Security Crypto](https://docs.spring.io/spring-security/reference/features/integrations/cryptography.html) · `org.springframework.security:spring-security-crypto` | 6.5.3 | [RegisterService](src/main/java/sk/upjs/ics/service/RegisterService.java) používa `BCryptPasswordEncoder` na hashovanie a overovanie hesiel. |
| [SLF4J JDK14](https://www.slf4j.org/) · `org.slf4j:slf4j-jdk14` | 1.7.36 | Adaptér pre správy SLF4J smerované do `java.util.logging`. V [pom.xml](pom.xml) má rozsah `runtime`. |

[Spring Transactions](https://docs.spring.io/spring-framework/reference/data-access/transaction.html) (`org.springframework:spring-tx`, 6.2.11) je tranzitívna závislosť Spring JDBC. [SongService](src/main/java/sk/upjs/ics/service/SongService.java) a [SongUploadService](src/main/java/sk/upjs/ics/service/SongUploadService.java) viažu odstránenie kópie súboru na výsledok transakcie. Transakcie používa aj [ArtistService](src/main/java/sk/upjs/ics/service/ArtistService.java).

[Docker Compose](https://docs.docker.com/compose/) spúšťa [PostgreSQL 17](https://www.postgresql.org/docs/17/) z [oficiálneho obrazu](https://hub.docker.com/_/postgres). [docker-compose.yml](docker-compose.yml) pripája [inicializačný skript](database/and_music_schema.sql) pri vytvorení novej databázy. V adresári migrácií je [doplnenie stĺpca active](database/migrations/001_add_user_active.sql).

## Jamendo a spracovanie odpovedí

| Zdroj | Použitie v projekte |
| --- | --- |
| [Jamendo API v3.0](https://developer.jamendo.com/v3.0/docs) · [skladby](https://developer.jamendo.com/v3.0/tracks) · [albumy](https://developer.jamendo.com/v3.0/albums) | [JamendoClient](src/main/java/sk/upjs/ics/api/JamendoClient.java) implementuje [JamendoDAO](src/main/java/sk/upjs/ics/DAO/JamendoDAO.java). Identifikátor `JAMENDO_CLIENT_ID` načíta cez `System.getenv` z prostredia procesu. |
| [Jackson Databind](https://github.com/FasterXML/jackson-databind) · `com.fasterxml.jackson.core:jackson-databind` 2.22.4 | [JamendoClient](src/main/java/sk/upjs/ics/api/JamendoClient.java) číta odpovede JSON cez `ObjectMapper` a `JsonNode` a vytvára záznamy [JamendoTrack](src/main/java/sk/upjs/ics/api/JamendoTrack.java). |

[SearchService](src/main/java/sk/upjs/ics/service/SearchService.java) kombinuje lokálne a vzdialené výsledky. [DiscoverService](src/main/java/sk/upjs/ics/service/DiscoverService.java) zostavuje denný výber. Údaje o skladbe vrátane odkazov na licenciu a stránku skladby pochádzajú z polí `license_ccurl` a `shareurl`. Podmienky použitia jednotlivých nahrávok a obalov sa môžu líšiť.

## Testovanie

| Knižnica | Verzia | Použitie v projekte |
| --- | --- | --- |
| [JUnit Jupiter](https://docs.junit.org/5.13.4/user-guide/) · `org.junit.jupiter:junit-jupiter` | 5.13.4 | [Testy](src/test/java/sk/upjs/ics) používajú anotácie, kontroly výsledkov a výnimiek. [JamendoClientTest](src/test/java/sk/upjs/ics/api/JamendoClientTest.java) overuje HTTP požiadavky cez lokálny server. |
| [Testcontainers PostgreSQL](https://java.testcontainers.org/modules/databases/postgres/) · `org.testcontainers:postgresql` | 1.21.4 | [TestDatabase](src/test/java/sk/upjs/ics/TestDatabase.java) vytvorí dočasný PostgreSQL 17. [DaoTestBase](src/test/java/sk/upjs/ics/DAO/postgresqlDAO/DaoTestBase.java) a [ServiceTestBase](src/test/java/sk/upjs/ics/service/ServiceTestBase.java) spravujú testovacie transakcie. |

## Zostavenie a štandardné API

Doplnky sú uvedené v [konfigurácii Maven](pom.xml).

| Doplnok | Verzia | Úloha |
| --- | --- | --- |
| [Maven Compiler Plugin](https://maven.apache.org/plugins/maven-compiler-plugin/) · `maven-compiler-plugin` | 3.13.0 | Kompilácia pre Java 21. |
| [JavaFX Maven Plugin](https://github.com/openjfx/javafx-maven-plugin) · `javafx-maven-plugin` | 0.0.8 | Spustenie [MusicApp](src/main/java/sk/upjs/ics/MusicApp.java) príkazom `mvn javafx:run`. |
| [Maven Surefire Plugin](https://maven.apache.org/surefire/maven-surefire-plugin/) · `maven-surefire-plugin` | 3.5.4 | Spustenie testov cez `mvn test`. |

Zo [štandardného API JDK 21](https://docs.oracle.com/en/java/javase/21/docs/api/) projekt používa napríklad `java.net.http` na komunikáciu s Jamendom, `java.sql` na prístup k databáze, `java.nio.file` v [AudioStorageService](src/main/java/sk/upjs/ics/service/AudioStorageService.java) a `java.util.prefs` na uloženie nastavení jazyka a témy.

## Pôvod kódu a obrázkov

Odkazy vyššie označujú použité knižnice, služby a ich dokumentáciu. V zdrojových súboroch sa nepodarilo identifikovať konkrétnu URL prevzatého úryvku kódu. Pri prevzatých úryvkoch a knižniciach [pravidlá PAZ1c](https://paz1c.ics.upjs.sk/zaverecny-projekt/) vyžadujú uvedenie zdroja v komentári.

Obrázok [easterEgg.jpg](src/main/resources/sk/upjs/ics/easterEgg.jpg) zobrazuje metóda `showEasterEgg()` v [MainController](src/main/java/sk/upjs/ics/controller/MainController.java). V repozitári sa objavil v [commite ac94601](https://github.com/BohdanGilyov/And_Music/commit/ac946018fefaf0f6791d62cc6f8bffc14ca67b7a). Pôvodný autor, zdroj obrázka a licencia zostávajú neoverené.
