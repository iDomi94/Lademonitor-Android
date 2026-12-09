# Lademonitor – Android

**Language:** English | [Deutsch](README.md)

[![License: AGPL v3](https://img.shields.io/badge/License-AGPL%20v3-blue.svg)](LICENSE)

Android app (Kotlin + Jetpack Compose) for [Lademonitor](https://github.com/iDomi94/Lademonitor-Server) –
the Android counterpart to the iOS app. It ports the SwiftUI app's
architecture and features 1:1: an **offline-capable local store** (Room)
plus a **server mode with bidirectional synchronization**.

## Features (same as the iOS app)

- **Two modes:** "Local only on this device" (all data in a local Room
  database) or "Connect to your own server" (login/registration, token
  stored encrypted, ongoing synchronization with the server).
- **Dashboard** with metrics and charts (donut charts per provider, AC/DC
  split, cost/kWh/consumption per month) – computed locally so it isn't
  empty even offline.
- **Charging sessions**: view, create, edit, confirm (needs_review),
  delete (swipe gesture). Consumption display (kWh/100km) using the same
  fallback chain as the iOS app.
- **Map** (OpenStreetMap via osmdroid, no API key needed) with all charging
  locations (incl. matching radius) and charging sessions, grouped into
  numbered clusters by zoom level (orange when one needs review); tapping opens
  detail/edit, zooms in, or lists the sessions at the same spot. "Zoom to
  current location" button.
- **Vehicles, providers, charging locations** management; address search
  (in local mode via OSM Nominatim, in server mode via the server proxy)
  and "current location".
- **Tools** tab with the calculator **"Is the tariff worth it?"**: the
  effective price per kWh including the base fee, whether that is cheaper than
  charging without the tariff, and from how many km per month it pays off.
  Tariff price, base fee, km per month and share on the tariff are sliders, and
  the result updates live while dragging. Prefilled from your own sessions; the
  price without tariff can be taken automatically from what you paid at public
  providers (choose which ones under Settings → Tools). Runs entirely on the
  device
- **Compared with a combustion car** (Tools): a switch at the top between
  "Period" (what the kilometres driven would have cost with petrol/diesel),
  "Per 100 km" (cost and CO₂ per 100 km) and "Lifecycle" (CO₂ including
  production of vehicle and battery plus the fuel upstream chain, with the
  mileage at which the production footprint is paid back). Runs on the device.
- **Battery and charging losses** (Tools, server mode only, server 0.28.0+):
  battery index per quarter and extra energy while charging by AC/DC and
  provider.
- **Range calculator** (Tools): how far you get from X to Y % at a given
  outside temperature. State of charge, temperature, consumption and (if not
  stored for the vehicle) battery capacity are sliders. In server mode (server
  0.34.0+) the consumption follows the temperature curve from your own drives
  (from the battery, charging loss removed), otherwise the yearly average. Plus
  the dashboard tile **"Real-world range (100 → 0 %)"** per temperature (server
  mode only, exactly one vehicle).
- **Home screen widget** with cost and kWh of the current month, from medium
  width also the last charging session.
- **App shortcuts** (long-press on the app icon): "Add charging session" opens
  the form directly, plus "Dashboard" and – as soon as a vehicle is marked as
  company car – "Reimbursement report".
- **Time-range filter** (presets + custom range), global across dashboard,
  charging sessions, and map.
- **Sign in with username or e-mail address**; an address can optionally be
  stored during registration.
- **Account settings:** store and confirm an e-mail address, change your own
  password, switch the server's notifications on/off (failed backup, MyŠkoda
  error, monthly report, digest of sessions that need a review), delete the
  account including all server data. Needs Lademonitor Server 0.14.0 or newer
  (account deletion: 0.16.0) – against an older server the section stays hidden.
- **"Forgot password":** the app requests the link, the new password is set
  through the link in the mail in the browser.
- **Question on sign-in:** if you sign in to an account this device has never
  synced with and data is already on the device, the app asks – upload or delete
  from the device. Nothing is ever deleted on the server.
- **Outside temperature** per charging session – the basis of the "consumption
  by outside temperature" analysis in the server dashboard (from
  Lademonitor-Server 0.23.0). It means the value **at the start of charging**,
  because a session's consumption comes from the drive before it. Works in
  local-only mode too.
- **Solar share of home charging:** optional "Of which from the grid (kWh)"
  per session – the rest came for free from solar panels or a home battery.
  Shown in the detail view ("☀ Sun/home battery 78 % (12.4 kWh) · Grid 22 %
  (3.5 kWh)"), as a small "☀ 78 %" badge in the list and as the solar share
  under "Total kWh" on the dashboard. Filled automatically with
  Lademonitor-Server 0.41.0 and the Home Assistant integration 0.7.0; manual
  entry also works in local-only mode.
- **Tires** (Settings → Tires): record every tire change with type, date, odometer reading,
  size (front and rear separately for a staggered fitment), brand and model.
  Plus the overview of how long a set was fitted, how many
  kilometres and drives are on it and how old it is since its first mounting,
  and the temperature-adjusted winter-versus-summer comparison. Requires
  Lademonitor-Server 0.26.1 or newer and is available **in server mode only**:
  attributing the drives and adjusting for temperature happens on the server,
  so app and web never show different numbers.
- **Vehicle costs and total costs:** store a purchase (price, date, first
  registration, odometer at purchase) or a lease (payment, term, down payment)
  on the vehicle – the app estimates today's value and suggests a monthly
  depreciation (a fixed amount is possible). Under Settings → Vehicles →
  vehicle → Costs, record other expenses such as insurance, tax, maintenance or
  repairs, one-off or recurring, with a per-year overview. The dashboard turns
  this into a "Total costs" section (including cost per km and charging
  share). Works in both modes; with server 0.32.0 or newer everything syncs.
- **Reminders:** under Settings → Vehicles → vehicle → Reminders, track the
  roadworthiness test, service, brake fluid, tyre changes, insurance, vehicle
  tax, GHG quota or anything custom – due by date and/or odometer, with repeat
  and lead time. The odometer comes from your charging sessions, which also
  drives the forecast "at your mileage around …". "Done" advances the next due
  date and offers to record the cost right away. Anything due soon appears at
  the top of the dashboard, plus local notifications (can be switched off).
  Works in both modes; with server 0.33.0 or newer everything syncs.
- **Company car reimbursement report** (Tools → Reimbursement report): mark a
  vehicle as a company car, choose the reimbursement type (flat rate per kWh
  with "valid from" rates, or actual cost, optionally including base fees) and
  store name, employee number and licence plate. The report lists all home
  charges (providers set to "Home") per month or custom period with kWh, kWh
  source (wallbox, vehicle or estimated), amount and monthly totals – shareable
  as PDF or CSV. Calculated locally in both modes; with server 0.35.0 or newer
  settings and rates sync, and a monthly e-mail is available there.
- **Yearly and monthly review** (Tools → Review): a calendar year or month at a
  glance – kWh, cost (incl. base fees), km, sessions, average price and average
  consumption with ± % versus the previous period, savings in euros and CO₂
  compared with a combustion car, records (cheapest/most expensive and biggest
  charge, longest distance, coldest/warmest charging day, most used location
  and provider, month with the lowest/highest consumption), the home/work/public
  and AC/DC split and kWh per month. Vehicle filter as on the dashboard.
  Calculated locally using the same rules as the server, so it also works in
  local-only mode.
- **Data quality** (Tools, at the top; server mode, Lademonitor-Server 0.59.0
  or newer): why numbers are missing or look off, like the web page – with
  opening the session, merging duplicates (with undo), discarding stuck
  sessions and "Mark as checked"
- **When you charge** (Tools): charging starts as a grid of weekday and hour,
  filterable by period, AC/DC and vehicle, plus the three most frequent times.
  Calculated locally, so it also works in local-only mode.
- **Charging curve** (server mode, Lademonitor-Server 0.60.0 or newer): power
  per session over time or over battery level; on the dashboard the curve by
  battery level from all charges as a scatter cloud with the mean per 5 %, AC
  and DC separate.
- **Comparison vehicle** (Settings): fuel type, consumption, price and grid mix
  for the savings in the review; the combustion comparison tool starts with
  these values and can save its own as the comparison vehicle. Syncs with
  server 0.36.0 or newer, which also offers the "Yearly review by e-mail" switch.
- **Server-side deletions arrive**: charging sessions, vehicles, providers and
  charging locations deleted on the server also disappear from the app on the
  next sync, instead of lingering as "ghost rows". Requires
  Lademonitor-Server 0.22.0 or newer; against an older server the app behaves
  as before. The app still deliberately infers NOTHING from an entry merely
  missing in the server's response - an incomplete response would otherwise
  silently destroy local data.
- With server 0.22.0 or newer **all** charging sessions arrive; before that the
  server silently capped the list at the 200 most recent ones.

## Deployment options

- **Standalone local:** runs entirely offline on the device, no server needed.
- **Self-hosted:** your own
  [Lademonitor Server](https://github.com/iDomi94/Lademonitor-Server), open
  source and run via Docker – full control over your own data.
- **Lademonitor Cloud** (`lademonitor.cloud`): no server operation of your own,
  updates and backups are handled for you. Selectable in the app right next to
  the server address via the hosting picker.

Server mode (self-hosted or cloud) additionally brings automatic charging-session
detection via Home Assistant and access from the web UI, with bidirectional
synchronization between app, web UI and further devices.

## Requirement

For server mode, a running
[Lademonitor-Server](https://github.com/iDomi94/Lademonitor-Server) – or the
Lademonitor Cloud. On first launch, enter the server address (domain, `https://`
is added automatically) or pick "Lademonitor Cloud", plus username or e-mail
address and the password. "Local only" mode works without a server.

**Note:** if the password is reset or changed, the server signs out all devices.
On a change in the account settings this app stays signed in (the server ships
the new access along, from server 0.14.1); after a reset via the mail link a new
sign-in is needed.

## Build & run

1. Open the `Lademonitor-Android/` folder in **Android Studio**
   (Meerkat Feature Drop or newer, with Android SDK 36).
2. Wait for the Gradle sync (downloads AGP 8.10, Kotlin 2.0, Compose BOM,
   Room, osmdroid, …). If Android Studio suggests newer plugin versions,
   you can accept them.
3. Run on a device/emulator (Android 8.0 / API 26 or newer) (Run ▶).

Alternatively via the command line (Android SDK required; `local.properties`
with `sdk.dir=` is created automatically by Android Studio):

```bash
./gradlew assembleDebug
```

The resulting APK is then located under `app/build/outputs/apk/debug/`.

GitHub builds signed release APKs for installing on a phone on every tag
`vX.Y` – setup (signing key, secrets) and installation (German):
[docs/RELEASE.md](docs/RELEASE.md).

## Project structure

```
app/src/main/java/com/dominiqueherbrigpersonalteam/lademonitor/
  data/
    model/       - DTOs, enums, payloads (counterpart to Models.swift)
    remote/      - ApiClient (OkHttp), Moshi setup, server date format
    local/       - Room entities, DAOs, database (counterpart to LocalModels/LocalStore)
    settings/    - AppSettings (mode/server URL), TokenStore (encrypted)
    session/     - SessionManager (auth state)
    net/         - NetworkMonitor (reachability)
    location/    - CurrentLocationProvider (GPS without Google Play Services)
    repo/        - AppRepository, LocalDataStore, SyncService,
                   LocalStats-/LocalConsumptionCalculator, LocalGeocoder
  ui/
    theme/       - Compose theme (light/dark)
    auth/        - Mode selection, login/registration
    dashboard/   - Dashboard + custom-drawn charts
    sessions/    - List, create/edit, detail
    map/         - osmdroid map + mini map in detail view
    settings/    - Settings, vehicles/providers/locations, connection,
                   account (e-mail, password, notifications)
    filter/      - Global time-range filter
    common/      - Formatting, reusable building blocks
tools/
  generate_icons.py - builds app icon and logo from the generator in the server repo
```

## App icon & logo

The app icon and the mark on the first-launch screen show the same brand as
the server and iOS apps (variant 17 "Angeschnitten"). The drawing lives in
exactly one place on purpose – `design/logo/` of the
[server repo](https://github.com/iDomi94/Lademonitor-Server) – since two
copies would drift apart sooner or later. To regenerate:

```bash
python3 tools/generate_icons.py --server ../Lademonitor-Server
```

This writes the adaptive icon (`mipmap-*dpi/ic_launcher_foreground.png` plus
`drawable/ic_launcher_background.xml`), the tile for the first-launch screen
(`drawable-nodpi/logo_mark.png`) and the store image
(`app/src/main/ic_launcher-playstore.png`, 512 px without an alpha channel).
Requirements: Pillow and a Chromium/Chrome for rasterizing (path via
`LADEMONITOR_CHROME` if needed).

The foreground is a PNG rather than a VectorDrawable: Android's
VectorDrawable has no `stroke-dasharray` – and that is exactly what the cable
is made of. The drawing sits at 78 % of the edge length, aligned to the right
edge of the safe zone, so the device mask may keep cropping the charging
station on the left without cutting off the car's nose.

## Differences from the iOS app (intentional)

- **Map:** OpenStreetMap (osmdroid) instead of Apple Maps – no API key
  needed. Charging sessions are clustered by zoom level, as in the iOS app.
- **Local address search:** instead of Apple `MKLocalSearch`, local mode
  queries OSM Nominatim directly (the same source the server proxies).
- **Token storage:** Android `EncryptedSharedPreferences` instead of the
  iOS Keychain.
- **Tablet layout:** the iPad master-detail view of the iOS app is not ported;
  on Android it stays list → detail.

## License

AGPL-3.0 – matching the server and iOS repos.
