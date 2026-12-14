# Family Home

A reproducible Google TV setup: a custom home screen, a weather app, parent notes, a travel tracker, and a sports score ticker. One config file holds the family name, home location, units, clock, ntfy topic, favorite teams, and which apps sit on the top row.

The home screen is a fork of [Luma TV](https://github.com/0xProbabillity/luma-tv) **v2.4** (MIT, Copyright 2026 0xProbability). Package id `app.familytv.launcher`. The upstream project is credited in Settings → About. This build does not show upstream tip addresses.

![Home](docs/screenshots/home.png)

![Weather](docs/screenshots/now_clear_day.png)

The weather app renders above are from the instrumented preview test, using the example city. More states (night, rain, snow, hourly, 7-day) are in `docs/screenshots/`.

## What you get

- **Home screen.** Greeting, glass widget cards (dark tint, light frosted, or automatic), a wide Continue watching card, weather, a note, and a fact. D-pad down opens an A–Z All apps grid. A top row of apps and a hidden-app list come from config.
- **Live weather wallpaper.** Illustrated scenes by condition and time of day (day, dusk, night), with rain, snow, and wind overlays. A CC0 photo set is optional. In the Christmas season the home screen turns festive. See [Holiday theme](#holiday-theme).
- **Weather app** (`app.familytv.weather`). Now, hourly, and 7-day, with a sky that follows the time of day. The weather card opens it.
- **Notes** (`app.familytv.notes`). A corkboard of the last 50 notes. The phone posts to ntfy; the TV shows a popup for about 20 seconds. Kids send stickers back on `<topic>-replies`. Optional photo frames. See [Notes from Dad](#notes-from-dad).
- **Travel** (`app.familytv.where`). A world map, a traveler along the trip, stays, and a home celebration. Optional corner chip. Santa mode in December.
- **Score ticker** (`app.familytv.ticker`). A bottom overlay. Live games first, with a LIVE tag. Favorite teams get a star. A score banner plays a short original sound. NFL and NBA from the public ESPN scoreboard. Logos are downloaded at runtime and are not bundled. Family Home is not affiliated with ESPN, the NFL, or the NBA.
- **Fact of the day.** Offline packs in `launcher/res/raw/facts_general.txt` and `facts_space.txt`. Set `launcher.factPack` to switch. Add `facts_NAME.txt` for another pack. No trademarked fiction is included.
- **Gift spinner.** A Christmas-morning wheel on the TV remote. See [Gift spinner](#gift-spinner).
- **TCL debloat** with restore. See [debloat/README.md](debloat/README.md).

![Notes](docs/screenshots/notes.png)

![Travel](docs/screenshots/travel.png)

![Ticker](docs/screenshots/ticker.png)

## Notes from Dad

A corkboard app for parents who travel. The parent sends a note from a phone, it pops up on the TV, and the kids send a sticker back. The title and the button text use `parent.name` from the config, so with the example config it reads "Notes from Alex". The screenshots below come from a build where that name is "Dad", and the notes in them are sample text.

![Notes board](docs/screenshots/notes-board.jpg)

- **Notes.** The board keeps the last 50 notes, four to a page. Press OK on a note and hold to delete it.
- **Pop-up.** A new note appears over whatever is on screen for about 20 seconds, with a chime, a "Love it!" button and a "Reply" button. This needs the overlay permission (`appops set app.familytv.notes SYSTEM_ALERT_WINDOW allow`, see Install).
- **Replies.** "Love it!", "Reply" (opens the sticker picker) and the "Send love back" button on the board publish to `<topic>-replies`. Subscribe to that topic in ntfy on the phone to see them.
- **Home countdown.** `/home 2026-12-24` from the phone shows a "Home in N days" chip.
- **Home screen card.** The launcher's note card shows the latest note.

![Pop-up](docs/screenshots/notes-popup.jpg)

![Sticker picker](docs/screenshots/notes-stickers.jpg)

Phone side setup (ntfy app, iOS Shortcut, commands) is in [docs/phone.md](docs/phone.md).

### Photo frames

The corkboard has four polaroid-style frames, two on each side. They fill from two places, in this order:

1. **Photos attached to notes.** If a note has an image attached (publish it to your ntfy topic with an attachment), the newest attachments take the frames first and stay put. The same image also shows on the note card and in the pop-up.
2. **A Google Photos shared album.** Any frames left over show random photos from an album you choose. The TV reads the album from its shared link. The app fetches the link every 30 minutes while the screen is open, keeps the list on the TV, and picks a new random set every 2 hours. The picks are tied to the 2-hour window, so restarting the app keeps the same photos until the window changes. Videos in the album are skipped. With no album and no attachments, the frames show a drawn placeholder.

To set it up:

1. In Google Photos, create an album with the photos you want and share it with a link ("Create link"). Anyone with the link can see the album, so only put photos in it that you are fine sharing that way.
2. Choose one:
   - **Before you build:** in `config/family.json` set `"photos": { "enabled": true, "albumUrl": "YOUR_SHARED_ALBUM_LINK" }`, then rebuild and reinstall.
   - **On the TV:** open Notes, pick **Settings**, turn on **Photo frames**, paste the album link, and press **Save**. This overrides the config.
3. Open the Notes screen. The first photos load within a few seconds once the TV can reach the album.

Photo frames are off until you turn them on. Google does not offer a supported way to read a shared album like this: the app reads the album's public web page, whose format is undocumented and can change without notice, and doing so may conflict with Google's terms. If it stops working, the frames fall back to the last list the TV saved. Read the terms before enabling it. Family Home is not affiliated with Google.

## Holiday theme

From late November to the day after Christmas the home screen dresses up. It is on by default (`launcher.seasonal`), follows the date on its own, and turns off in **Settings, Holiday mode** at any time. Nothing is hard-coded to one family: the greeting uses the name from `family.name`, or the name set in Settings.

![Holiday home screen](docs/screenshots/holiday-home.jpg)

What changes, and when:

| Dates | What you see |
|---|---|
| Nov 25 to Dec 26 | Greeting becomes "Happy Holidays, `family.name`" (on Dec 25, "Merry Christmas, `family.name`"). A string of colored lights runs under the greeting, with a holly sprig at the left. Cards get a thin snow cap and a quiet gold edge. Focus rings turn gold with a red outer ring. Seven winter wallpapers rotate in place of the normal weather scene (when the wallpaper is Live Weather, the default), and still follow the real weather and the time of day. |
| Nov 25 to Dec 25 | Christmas countdown badge: "24 days until Christmas", then "1 day until Christmas", then "Merry Christmas". |
| Dec 1 to Dec 26 | Twinkling lights and snow overlays run over the wallpaper. |

The seven wallpapers are a snowy village, a cozy cabin, a pine forest, a frozen lake (with an aurora at dusk and night), a town square, village rooftops (with a sleigh in the sky at dusk and night), and a snowy starfield. Under **Settings, Holiday wallpapers** pick how often the scene changes: daily (default), every 8 hours, each time you come back to Home, or hold the current scene.

![Seven scenes by time of day](docs/screenshots/holiday-scenes.jpg)

| Cozy cabin | Frozen lake | Village rooftops |
|---|---|---|
| ![Cabin](docs/screenshots/holiday-cabin.jpg) | ![Frozen lake](docs/screenshots/holiday-frozen-lake.jpg) | ![Rooftops](docs/screenshots/holiday-rooftops.jpg) |

These are stills rendered from the launcher's layout with the example household, not photos of a TV. To preview a date on a real TV without waiting for December:

```bash
adb shell am start -n app.familytv.launcher/.MainActivity --es luma.date 2026-12-20
adb shell am start -n app.familytv.launcher/.MainActivity --ei luma.holiday_scene 3   # scene 0-6
```

The holiday artwork is original, generated for this project. See `launcher/WALLPAPER_CREDITS.txt`.

## Gift spinner

On Christmas morning the family takes turns unwrapping gifts. A full-screen wheel fills the TV: gold rim, chasing bulbs, a present in the hub, and a pointer that ticks as it slows. It lands on one player, their name slams in, and a present pops open. With **Fair turns** on (the default), the turns follow each player's odds, nobody waits long, and the same player is not picked twice in a row unless they are the only one the balance still owes. Turn it off for a pure random spin that uses the same odds. With four players the wheel draws eight slices, two each, and those slices add up to that player's odds. A tally of gifts opened, shown as little stacks on stockings, stays on the TV when the app closes or the screen sleeps. **Settings → Reset gift tally** clears the counts and the fair-turn balance.

![Gift spinner](docs/screenshots/gift-spinner.jpg)

The wheel is operated with the remote: **OK** spins, **Back** closes. Trivia answers are four big tiles; **Up**, **Down**, **Left** and **Right** move between them.

**When it appears.** From Christmas Eve through December 26, Home shows a **Gifts** tile in the top row of apps. Any other day, open it from the **Apps** tab (the Gifts tile is first) or from **Settings → Open gift spinner**, so you can try it before the morning.

**Players and odds.** **Settings → Players** edits the names on this TV. **Left** and **Right** set that player's odds to Low, Normal, High, or Extra (relative weights 1, 2, 3, and 5). A build can also set `launcher.giftPlayers` in `config/family.json`. A list of names gives everyone equal odds:

```json
"giftPlayers": ["Player 1", "Player 2"]
```

Objects set a relative weight. These four add up to 100, so the wheel is about 32%, 28%, 20%, and 20%:

```json
"giftPlayers": [
  {"name": "Player 1", "weight": 32},
  {"name": "Player 2", "weight": 28},
  {"name": "Player 3", "weight": 20},
  {"name": "Player 4", "weight": 20}
]
```

Settings on the TV overrides the file. If neither is set, the wheel uses Player 1 and Player 2 at equal odds. Names are not baked into the app.

**Trivia.** **Settings → Trivia questions** turns it on. After the wheel stops, that player gets a Christmas or winter question on a 20-second ring. **OK** answers. A right answer celebrates. A miss, or the clock running out, shows the answer, and they still unwrap a gift. **Trivia level** is Easy, Medium, or Mixed. The bank has more than 60 questions in `launcher/res/raw/gift_trivia.txt`. A question is not repeated until the others at that level have been asked. The questions are secular and checked against ordinary reference facts.

**Sound.** The wheel ticks as it turns and plays a small chord when it lands. That follows **Settings → Navigation sounds**. Turn navigation sounds off to mute the spinner.

![Trivia](docs/screenshots/gift-trivia.jpg)

![Winner](docs/screenshots/gift-reveal.jpg)

The stills are frames of the same drawing the TV uses, with Player 1–4 and the example odds above.

These stills are rendered with placeholder names, the same way as the holiday pictures. To preview Christmas morning, or to open the spinner on any date:

```bash
adb shell am start -n app.familytv.launcher/.MainActivity --es luma.date 2026-12-25
adb shell am start -n app.familytv.launcher/.MainActivity --es luma.gift open
```

`luma.date` is not saved. `luma.gift open` opens the spinner immediately.

## Requirements

- A Google TV or Android TV device, Android 8 or newer (the apps target SDK 34, min SDK 26). Tested against TCL Google TV.
- A computer with JDK 17 or newer, Python 3, and `adb`.
- Android SDK platform 34 and build-tools 36. The launcher build looks at `$ANDROID_SDK_ROOT` or `$HOME/android-sdk`.
- Network access for Open-Meteo, ntfy, and (for the ticker) ESPN. No API keys.

## Configure

```bash
python3 scripts/configure.sh
```

That copies `config/family.example.json` to `config/family.json` (gitignored) and fills a random ntfy topic when the topic is blank. Edit `config/family.json` before you build:

| Field | Meaning |
|---|---|
| `family.name` | Greeting and the Christmas line. Example: `Example family`. |
| `parent.name` | "Notes from Alex", "Where's Alex". |
| `home.name`, `latitude`, `longitude`, `timezone` | Weather, wallpaper, and sunrise. The example is Example City at 39.9526, -75.1652, `America/New_York`. |
| `home.airport` | Home pin for trips. Example: `PHL`. |
| `home.units` | `fahrenheit` (default) or `celsius`. Each app can still switch. |
| `home.clock` | `12` (default) or `24`. Each app can still switch. |
| `ntfy.server` | Default `https://ntfy.sh`. |
| `ntfy.topic` | Generated by `configure.sh`. Blank means each app invents its own on first launch, so generate one and rebuild. |
| `ntfy.token` | Optional bearer token. |
| `photos.enabled`, `photos.albumUrl` | Photo frames in Notes, from a Google Photos shared album link. **Off** by default. Can also be set on the TV in the Notes settings. See [Notes from Dad](#notes-from-dad). |
| `flights.enabled` | FlightAware page lookup. **Off.** |
| `ticker.leagues` | `BOTH`, `NFL`, or `NBA`. |
| `ticker.favorites` | `[]`, or codes such as `["NFL:GB","NBA:BOS"]`. Nothing is favorited until you set this or pick teams on the TV. |
| `launcher.topRowApps` | Package names for the top row. |
| `launcher.hiddenApps` | Filtered out of the row and the All apps grid. Not disabled. |
| `launcher.factPack` | `general` or `space`. |
| `launcher.seasonal` | Holiday theme default: `true` turns it on in season, `false` leaves it off until you switch Holiday mode on in Settings. See [Holiday theme](#holiday-theme). |
| `launcher.giftPlayers` | Names on the gift wheel, or objects `{"name","weight"}`. Weights are relative (32, 28, 20, 20 is about 32%). A list of strings keeps everyone equal. Settings on the TV overrides this. If the list is missing, the wheel uses Player 1 and Player 2. See [Gift spinner](#gift-spinner). |
| `tv.address` | `adb` host:port. The example `192.0.2.10:5555` is a documentation placeholder. |

The example names (Example family, Alex, Sam, Riley, Example City) are placeholders.

## Build

```bash
bash scripts/build-all.sh
```

That configures, writes the original UI sounds, builds the launcher, and builds the four Gradle apps.

Launcher only:

```bash
bash launcher/build.sh
# dist/family-home.apk
```

The first launcher build creates `.signing/local.keystore` (password `android`, alias `family-home`). It is gitignored. Set `FAMILY_KEYSTORE` to use another key.

Gradle apps (debug keystore):

```bash
echo "sdk.dir=$ANDROID_SDK_ROOT" > local.properties
./gradlew assembleDebug
```

## Install

Turn on network debugging on the TV, then:

```bash
bash scripts/install.sh 192.0.2.10:5555
launcher/family-home.sh -s 192.0.2.10:5555 home
launcher/family-home.sh -s 192.0.2.10:5555 widgets
```

Replace the address with the TV. `home` sets Family Home as the launcher and, only if the stock Google TV launcher still wins, disables that stock launcher. `restore` turns it back on. `widgets` grants Continue watching and notification access for Now Playing.

```bash
adb install -r launcher/dist/family-home.apk
adb install -r weather/app/build/outputs/apk/debug/weather-debug.apk
adb install -r notes/app/build/outputs/apk/debug/notes-debug.apk
adb install -r where/app/build/outputs/apk/debug/where-debug.apk
adb install -r ticker/app/build/outputs/apk/debug/ticker-debug.apk
adb shell appops set app.familytv.notes SYSTEM_ALERT_WINDOW allow
adb shell appops set app.familytv.where SYSTEM_ALERT_WINDOW allow
adb shell appops set app.familytv.ticker SYSTEM_ALERT_WINDOW allow
```

Open Notes, Travel, and Score Ticker once. They start on boot after that.

Score ticker broadcasts: `app.familytv.ticker.TOGGLE`, `SET_MODE`, `SET_TEAMS`, `SET_ALERTS`.

## Phone

Notes go phone → ntfy → TV. Replies go back to `<topic>-replies`. Travel commands go to `<topic>-where`. Steps for the ntfy app and an iOS Shortcut are in [docs/phone.md](docs/phone.md).

## Debloat

`debloat/debloat.sh` disables a short TCL list with `pm disable-user` and can restore it. It asks you to type YES. Read [debloat/README.md](debloat/README.md) first. Do not disable the stock launcher until Family Home is already the home screen. Do not disable packages marked `keep`.

## Optional lookups

**Google Photos** and **FlightAware** scraping are off. Both read undocumented public pages. Enabling them may conflict with those services' terms. Family Home is not affiliated with Google or FlightAware. Turn photos on in the notes settings, or flights in the travel settings, only after you have read those terms. A shared album link lets anyone with the link see the photos.

Schedule-based trips (`/trip`, `/flight`, `/where`) work with the lookup off. They use the times you send.

## Checks

```bash
python3 scripts/check_personal_data.py
```

The script fails if strings from the private setup that this repo was cleaned from show up in the tree. The needles live only inside that script, split so the secrets are not stored in one piece.

## Credits

- **Luma TV** by 0xProbability, MIT. https://github.com/0xProbabillity/luma-tv tag v2.4, commit `8ce68387cb690786445ffde8d1d1776d07fb6997`. Launcher changes on top of that tag: glass cards, one-page widgets, live weather wallpaper, note and fact cards, all-apps grid, configurable top row and hidden apps. Upstream license: `launcher/LICENSE`.
- **Wallpapers.** Photo set: CC0, listed in `launcher/WALLPAPER_CREDITS.txt`. Illustrated live-weather and holiday art: original generated images for this project.
- **Launcher earcons** `soft_step.wav` and `soft_open.wav`: original sounds from upstream Luma (`launcher/tools/generate_sounds.py`). `gift_tick.wav` and `gift_chime.wav` are original tones in the same file, for the gift wheel.
- **Notes and ticker sounds:** original synthesized tones from `scripts/make_sounds.py`, CC0. The cheer is a chord, not a stadium recording.
- **Fonts.** Patrick Hand and Caveat, SIL Open Font License (`notes/OFL-*.txt`). Permanent Marker, Apache-2.0 (`notes/LICENSE-PermanentMarker.txt`). Bangers, SIL Open Font License (`ticker/OFL-Bangers.txt`). Lilita One, SIL Open Font License (`launcher/OFL-LilitaOne.txt`), used on the gift wheel.
- **Santa route fixture:** Apache-2.0, Copyright Google LLC. See `where/SANTA_NOTES.md`.
- **Land outline** in the travel app is a simplified coastline for the map.
- **Weather data:** [Open-Meteo](https://open-meteo.com/).
- **Scores:** ESPN's public scoreboard API. Logos are not bundled.

## Layout

```
config/family.example.json   household config
launcher/                    Family Home (Luma TV fork)
notes/  weather/  where/  ticker/
debloat/                     TCL disable and restore
docs/phone.md                ntfy and iOS Shortcut
scripts/                     configure, build, install, checks
```
