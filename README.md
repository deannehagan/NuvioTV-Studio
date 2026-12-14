<div align="center">

  <img src="assets/brand/app_logo_wordmark.png" alt="Nuvio" width="300" />

  <p>
    A free, open-source media app for your phone, your desktop, and the TV you already own.
    <br />
    Bring your own sources. Nuvio turns them into a library with artwork, ratings, subtitles, and your place saved on every screen.
  </p>

  [Website](https://nuvio.tv) · [GitHub releases](https://github.com/NuvioMedia/NuvioTV/releases/latest) · [Support Nuvio](https://nuvio.tv/support)

</div>

## About this fork

NuvioTV Studio is an unofficial fork of [NuvioTV](https://github.com/NuvioMedia/NuvioTV) with the additions below. The download links further down are for the official app, not this fork.

### Screenshots

Taken on the Android TV emulator with TMDB Enrichment turned on (Settings → Integrations → TMDB).

| Library sections | Status on each title |
| --- | --- |
| ![Library with section filters](assets/screenshots/library.jpg) | ![Library cards labelled with their status](assets/screenshots/library-status.jpg) |

| Move a title between sections | Cast with photos and character names |
| --- | --- |
| ![Move to menu](assets/screenshots/move-to.jpg) | ![Cast row on a title page](assets/screenshots/cast.jpg) |

**Episodes an actor appears in**

![Actor page listing the episodes for a focused series](assets/screenshots/actor-episodes.jpg)

| Player controls | Pause screen with X-Ray |
| --- | --- |
| ![Player control bar](assets/screenshots/player-controls.jpg) | ![Pause screen naming the two actors in the frame](assets/screenshots/pause.jpg) |

**Subtitle side drawer**

![Compact subtitle drawer over the video](assets/screenshots/subtitles.jpg)

Player shots show *His Girl Friday* (1940), which is in the public domain.

### Player
- Playback starts after a smaller buffer, and next-episode sources are preloaded by default.
- A gradient pause screen and side drawers for audio and subtitles replace the full-screen overlays, with a refined control bar.
- A subtitle sync status pill sits at the top and can be turned off.
- **X-Ray:** on pause, matches faces in the frame against the episode's credited cast. It needs a one-time download and a TMDB API key in the build.
- The actor page lists the episodes of the current series that the actor appears in.

### Library
- Sections for Planning to Watch, Watching, Completed, On Hold and Dropped, with search and a grid or list view.
- Hold OK on a title and choose **Move to…**.
- A finished film moves to Completed. A series moves to Watching, then to Completed once every episode is seen.
- Status changes and watched marks that a tracking service rejects are sent again later. Live tracking during playback is not retried.

| Service | What it receives |
|---|---|
| Simkl | All five sections for series. Films get Planning, Completed and Dropped. |
| Trakt | Planning is the watchlist; moving a title elsewhere removes it. Dropped series are also hidden from progress. |
| MDBList | Watchlist and watched marks. |
| Nuvio sync | Saved titles and watched history. Sections are not synced between devices. |

### From NuvioTV-Reshaped
Ported from [NuvioTV-Reshaped](https://github.com/DavidVamaiotu/nuviotv-reshaped) (GPL-3.0): seek previews, connection-aware stream ordering, pill menu, Netflix-style Home, Live TV, Google sync and additional surround and ARC format handling.

Some of these need your own setup:
- **Seek previews from Seekr:** your own API key, entered in the app.
- **Google sync:** your own Google OAuth client of type "TVs and Limited Input devices", set at build time.
- **Live TV:** your own channel sources.

### Building this fork

```bash
git clone -b reshaped-features https://github.com/deannehagan/NuvioTV-Studio.git
cd NuvioTV-Studio
./gradlew :app:assembleFullDebug
```

Optional entries in `local.properties`:

```properties
TMDB_API_KEY=
RESHAPED_GOOGLE_TV_CLIENT_ID=
RESHAPED_GOOGLE_TV_CLIENT_SECRET=
NUVIO_SUPABASE_URL=
NUVIO_SUPABASE_ANON_KEY=
```

Signing in (QR code or email) needs `NUVIO_SUPABASE_URL` and `NUVIO_SUPABASE_ANON_KEY`. Without them the app runs, but cannot sign in. For GitHub Actions builds, add both as repository secrets.

The build writes a universal APK and smaller per-device APKs to `app/build/outputs/apk/full/debug/`. For most Android TVs and sticks, `armeabi-v7a` or `arm64-v8a` is enough.

## Get Nuvio TV (official)

- [Android TV on Google Play](https://play.google.com/store/apps/details?id=com.nuvio.app)
- [Android TV APK](https://github.com/NuvioMedia/NuvioTV/releases/latest)

## Build the official app from source

```bash
git clone https://github.com/NuvioMedia/NuvioTV.git
cd NuvioTV
./gradlew :app:assembleFullDebug
```

Nuvio TV is built with Kotlin, Jetpack Compose, TV Material 3, and Media3. Development requires Android Studio, a JDK, and the Android SDK.

## License

[GNU General Public License v3.0](./LICENSE)
