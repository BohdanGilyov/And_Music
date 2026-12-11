## 1. Что уже сделано

- PostgreSQL, Docker, HikariCP, DAO на JdbcTemplate и единый `Factory`.
- Регистрация, вход, BCrypt, управление профилем и перевод аккаунта в роль ARTIST.
- Поиск треков по названию, исполнителю и альбому в PostgreSQL и Jamendo, объединение результатов без дубликатов; локальный поиск при недоступном API.
- Плеер: Play/Pause, Stop, громкость, перемотка, текущее время и длительность. Импорт треков Jamendo и запись истории с обновлением прогресса каждые 5 секунд.
- Плейлисты: создание, редактирование, удаление, видимость и добавление песен из поиска (Богдан подтвердил, что добавление работает).
- Сервисы избранного, истории, рекомендаций, Discover, исполнителей и альбомов уже существуют.
- В последнем архиве добавлены загрузка MP3, копирование файлов в `audio/uploads/`, проверка прав и метаданных, получение списка собственных песен, редактирование и удаление загруженной музыки.
- Последнее обновление загрузки не меняет FXML, CSS и контроллеры. Ранее элементы плеера добавлены программно в `MainController`; при изменении дизайна не создавай второй независимый плеер.

Статус проверки: ранее прошли 54 теста; с двумя последующими обновлениями ожидается 75. Полная сборка новой версии ещё не подтверждена. Перед работой убедись, что Богдан отправил последнее обновление в GitHub, сохрани свои изменения и обнови ветку.

## 2. Что делать по Frontend (в порядке приоритета)

### 1. Профиль музыканта и управление исполнителями

- [ ] Добавить кнопку «Стать музыкантом» в информацию об аккаунте.
- [ ] После смены роли обновить текущий объект `User` в контроллерах и отображение роли; не ограничиваться сменой надписи.
- [ ] Сделать экран управления исполнителями: список своих профилей, создание и редактирование имени и описания.
- [ ] Добавить управление альбомами выбранного исполнителя и возможность добавить другого музыканта в управляющие.
- [ ] Показывать функции редактирования только там, где пользователь имеет права. Backend дополнительно проверяет права доступа.

### 2. Загрузка и редактирование собственных песен

- [ ] Сделать форму загрузки: исполнитель, название, MP3-файл, альбом, жанр, настроение, обложка, длительность (если известна), публичная/приватная песня.
- [ ] Использовать `FileChooser` с фильтром `*.mp3` и не загружать файл, если выбор отменён.
- [ ] Альбомы загружать только для выбранного исполнителя; жанры и настроения брать из БД через сервисы.
- [ ] Сделать список собственных песен, включая приватные, с кнопками редактирования и удаления (с подтверждением).
- [ ] После успешной операции обновлять список, при ошибке показывать понятное сообщение.

### 3. Библиотека и плейлисты

- [ ] Сохранить уже работающую кнопку `Add to playlist` в поиске.
- [ ] Добавить удаление выбранной песни из плейлиста и обновление списка.
- [ ] Подключить воспроизведение выбранной песни к общему плееру вместе с Богданом.
- [ ] Добавить управление избранным: кнопка сердечка в результатах поиска и отдельный список Favorite Songs.
- [ ] После реализации очереди на backend подключить Play All, Next/Previous, Shuffle/Repeat и изменение порядка песен. Пока не придумывать отдельную очередь внутри контроллера.

### 4. Главная страница и история

- [ ] Recently played / History — список прослушанных песен, время, прогресс; очистка истории и удаление отдельных записей.
- [ ] Recommendations — список рекомендованных песен для текущего пользователя.
- [ ] Discover of the Day — ежедневная подборка.
- [ ] Music by Mood — выбор настроения и отображение соответствующих публичных песен.
- [ ] Подключить кнопки воспроизведения к общему плееру, когда Богдан предоставит удобный общий метод.

### 5. Финальная обработка интерфейса

- [ ] Сохранить светлую и тёмную темы во всех новых окнах и диалогах через существующий `ThemeManager`.
- [ ] Добавить локализацию (например, SK/EN) через `ResourceBundle`, в том числе для текстов, создаваемых в Java-коде.
- [ ] Предусмотреть состояния загрузки, пустые списки и ошибки; проверить размеры окон.
- [ ] Проверить, что работа с БД, сетью и файлами не блокирует JavaFX Application Thread.

## 3. Какие методы вызывать из контроллеров

Все сервисы получаем через `Factory.INSTANCE`. В примерах `userId` — ID вошедшего пользователя, а не произвольное значение.

| Действие | Вызов через `Factory.INSTANCE` |
|---|---|
| Стать музыкантом | `getUserService().becomeArtist(userId)` |
| Изменить имя/email | `getUserService().updateProfile(userId, username, email)` |
| Свои исполнители | `getArtistService().getManagedArtists(userId)` |
| Создать исполнителя | `getArtistService().createArtist(userId, name, description)` |
| Редактировать исполнителя | `getArtistService().updateArtist(userId, artistId, name, description)` |
| Добавить управляющего | `getArtistService().addManager(userId, artistId, newManagerId)` |
| Альбомы исполнителя | `getAlbumService().getArtistAlbums(artistId)` |
| Создать альбом | `getAlbumService().createAlbum(userId, artistId, title, releaseDate, coverUrl)` |
| Редактировать альбом | `getAlbumService().updateAlbum(userId, albumId, title, releaseDate, coverUrl)` |
| Удалить альбом | `getAlbumService().deleteAlbum(userId, albumId)` |
| Жанры / настроения | `getSongService().getGenres()` / `getSongService().getMoods()` |
| Свои песни | `getSongService().getManagedSongs(userId, artistId)` |
| Редактировать песню | `getSongService().updateSong(userId, songId, title, albumId, genreId, moodId, coverUrl, isPublic)` |
| Удалить песню | `getSongService().deleteSong(userId, songId)` |
| Песни плейлиста | `getPlaylistService().getPlaylistSongs(userId, playlistId)` |
| Удалить песню из плейлиста | `getPlaylistService().removeSong(userId, playlistId, songId)` |
| Избранное | `getFavoriteSongService().getFavorites(userId)` |
| Проверить / добавить / убрать избранное | `getFavoriteSongService().isFavorite(userId, songId)` / `addFavorite(userId, songId)` / `removeFavorite(userId, songId)` (на том же сервисе) |
| История | `getPlaybackHistoryService().getHistory(userId)` |
| Удалить запись / очистить историю | `getPlaybackHistoryService().deleteEntry(userId, historyId)` / `clearHistory(userId)` |
| Рекомендации | `getRecommendationService().getRecommendations(userId, 20)` |
| Discover | `getDiscoverService().getDailySongs(userId, 20)` |
| Музыка по настроению | `getSongService().findByMood(moodName)` |

`getHistory()` возвращает `List<PlaybackHistory>`, а не `List<Song>`; данные песни можно получить через `getSongService().getSongById(userId, entry.getSongId())`, обработав недоступные песни. `getRecommendations()` и `getDailySongs()` возвращают список `Song`. Для нового трека Jamendo, у которого ещё нет локального `songId`, перед добавлением в избранное получи его через `getPlaybackService().resolveSong(userId, searchResult).getId()`; выполнять в фоновом потоке.

## 4. Пример подключения загрузки MP3

Пример фрагмента контроллера (предполагается, что `window`, `userId`, `artistId`, `uploadButton`, `statusLabel` и `refreshSongs()` уже определены в твоём окне). Нужны импорты `javafx.stage.FileChooser`, `javafx.concurrent.Task`, `java.io.File`, `sk.upjs.ics.Factory` и `sk.upjs.ics.model.Song`.

```java
FileChooser chooser = new FileChooser();
chooser.setTitle("Select MP3");
chooser.getExtensionFilters().add(
        new FileChooser.ExtensionFilter("MP3 files", "*.mp3"));
File file = chooser.showOpenDialog(window);
if (file == null) return;

// Считать данные формы в FX-потоке до создания Task.
String title = titleField.getText();
boolean visible = publicCheckBox.isSelected();
// userId и artistId — выбранные заранее ID.
Task<Song> task = new Task<>() {
    @Override
    protected Song call() throws Exception {
        return Factory.INSTANCE.getSongUploadService().upload(
                userId, artistId, file.toPath(), title,
                null, // albumId
                null, // genreId
                null, // moodId
                null, // durationSeconds
                null, // coverUrl
                visible);
    }
};
uploadButton.setDisable(true);
task.setOnSucceeded(event -> {
    uploadButton.setDisable(false);
    statusLabel.setText("Track uploaded.");
    refreshSongs(); // обновление списка, запрос к БД тоже в Task
});
task.setOnFailed(event -> {
    uploadButton.setDisable(false);
    statusLabel.setText("Upload failed: " + task.getException().getMessage());
});
Thread thread = new Thread(task, "song-upload");
thread.setDaemon(true);
thread.start();
```

В готовой форме вместо `null` передавай выбранные значения. `coverUrl` — строка ссылки на обложку, отдельное хранилище картинок не добавлено. Не используй `createLocalSong()` вместо `upload()` — первый метод сохраняет только метаданные. При удалении воспроизводимой песни сначала останови плеер.

<p align="center">
    <img src="TO_BE_DELETED/images/cat.jpg" width="300">
    <br>
    <b>Удачки все дела, кит это типа ты</b>
</p>