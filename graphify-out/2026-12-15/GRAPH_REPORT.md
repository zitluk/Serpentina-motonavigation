# Graph Report - Serpentina-motonavigation  (2026-12-15)

## Corpus Check
- 80 files · ~51,846 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 77 file(s) not represented in the graph (top: .xml 70, (none) 2, .properties 2)
- WARNING: 77 of 198 files seen (39%) have no supported extractor and are missing from this graph entirely. It may look complete while representing only part of the codebase.

## Summary
- 1445 nodes · 3150 edges · 66 communities (41 shown, 25 thin omitted)
- Extraction: 96% EXTRACTED · 4% INFERRED · 0% AMBIGUOUS · INFERRED: 139 edges (avg confidence: 0.85)
- Token cost: 400,125 input · 0 output

## Graph Freshness
- Built from commit: `64d59f91`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Generátor 3D motorek (Python)
- Hledání cíle a POI
- Měření náklonu
- TrackLibrary
- Nastavení a aktualizace
- Navigátor a hlasové pokyny
- Ikony značek na mapě
- Stahování map
- RoutePlanner.kt
- Funkce v README
- Gesta na mapě
- Aliasy ikon spouštěče
- Rozvržení hlavní obrazovky
- BikeActivity
- TracksActivity.kt
- MainActivity
- Screenshoty: mapa a navigace
- LeanStats
- Route
- RecordingService.kt
- SpeedCameras.kt
- Loga výrobců
- Kategorie POI
- Screenshoty: jízda a náklon
- DiagActivity
- Síťové a IO operace
- assertequals
- Seznam regionů
- RoundaboutIcon.kt
- CaponordEcu
- LeanGaugeView.kt
- .forManeuver
- LaneHint
- Režimy pohledu mapy
- Výrobci a systémové služby
- Jazyk a motiv aplikace
- Úložiště souborů
- Fulltextový index hledání
- Typy cest
- Inicializace nastavení
- Režim noční mapy
- Skript vydání
- Sprite: adventure
- Pravidla graphify
- Screenshot: stahování map
- MapController
- Třída aplikace
- Sprite: cruiser
- Sprite: naked
- Sprite: scooter
- Sprite: sport
- Sprite: touring
- QR kódy

## God Nodes (most connected - your core abstractions)
1. `MainActivity` - 115 edges
2. `MapController` - 58 edges
3. `CaponordEcu` - 29 edges
4. `BikeActivity` - 25 edges
5. `StartActivity` - 24 edges
6. `SettingsActivity` - 24 edges
7. `Route` - 23 edges
8. `LeanMeter` - 23 edges
9. `RecordingService` - 21 edges
10. `TrackLibrary` - 21 edges

## Surprising Connections (you probably didn't know these)
- `Ovládání v rukavicích` --references--> `GloveMenu`  [INFERRED]
  README.md → app/src/main/java/cz/motonavigace/GloveMenu.kt
- `Search Bar 'Kam jedeme?'` --conceptually_related_to--> `Destination Search Screen (02-hledani)`  [INFERRED]
  docs/screenshots/01-mapa.jpg → docs/screenshots/02-hledani.jpg
- `Menu Entries (search, nearby ride, ride record, saved rides, lean angle, GPX import, map download, settings)` --conceptually_related_to--> `Destination Search Screen (02-hledani)`  [INFERRED]
  docs/screenshots/05-menu.jpg → docs/screenshots/02-hledani.jpg
- `BMW logo (blue-white roundel, grey ring)` --conceptually_related_to--> `Motorcycle brand logo icon set`  [INFERRED]
  app/src/main/res/drawable-nodpi/ic_brand_bmw.png → app/src/main/res/drawable-nodpi/ic_brand_aprilia.png
- `CFMOTO logo (black monochrome wordmark with circle emblem)` --conceptually_related_to--> `Motorcycle brand logo icon set`  [INFERRED]
  app/src/main/res/drawable-nodpi/ic_brand_cfmoto.png → app/src/main/res/drawable-nodpi/ic_brand_aprilia.png

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Brand icon pipeline** — logos_wikimedia_commons, tools_download_logos, tools_compose_icons, logos_brand_logos [EXTRACTED 1.00]
- **bike3d lean-angle sprite strips (body + colour per bike type)** — app_src_main_res_drawable_nodpi_bike3d_adventure_body_image, app_src_main_res_drawable_nodpi_bike3d_adventure_fixed_image, app_src_main_res_drawable_nodpi_bike3d_cruiser_body_image, app_src_main_res_drawable_nodpi_bike3d_cruiser_fixed_image, app_src_main_res_drawable_nodpi_bike3d_naked_body_image, app_src_main_res_drawable_nodpi_bike3d_naked_fixed_image, app_src_main_res_drawable_nodpi_bike3d_scooter_body_image, app_src_main_res_drawable_nodpi_bike3d_scooter_fixed_image, app_src_main_res_drawable_nodpi_bike3d_sport_body_image, app_src_main_res_drawable_nodpi_bike3d_sport_fixed_image, app_src_main_res_drawable_nodpi_bike3d_touring_body_image, app_src_main_res_drawable_nodpi_bike3d_touring_fixed_image [INFERRED 0.85]
- **Offline data stack (maps, POI, routing data)** — readme_mapsforge, readme_openstreetmap, readme_brouter, readme_map_download [INFERRED 0.85]
- **Ride data capture (recording, lean angle, GPX, saved rides)** — readme_ride_recording, readme_lean_angle, readme_gpx, readme_saved_rides [INFERRED 0.85]

## Communities (66 total, 25 thin omitted)

### Community 0 - "Generátor 3D motorek (Python)"
Cohesion: 0.06
Nodes (33): adventure(), box(), cruiser(), curved_shield(), cylinder(), ellipsoid(), fender(), grid() (+25 more)

### Community 1 - "Hledání cíle a POI"
Cohesion: 0.06
Nodes (12): DestinationHistory, Entry, Place, PoiCategory, FOOD, FUEL, PARKING, PoiSearch (+4 more)

### Community 2 - "Měření náklonu"
Cohesion: 0.07
Nodes (4): LeanActivity, LeanMeter, LeanSensors, LeanMeterTest

### Community 3 - "TrackLibrary"
Cohesion: 0.18
Nodes (3): TrackDetailActivity, TrackLibrary, Entry

### Community 4 - "Nastavení a aktualizace"
Cohesion: 0.07
Nodes (4): Feedback, NavVoice, SettingsActivity, UpdateCheck

### Community 5 - "Navigátor a hlasové pokyny"
Cohesion: 0.23
Nodes (3): Navigator, NavState, Maneuver

### Community 6 - "Ikony značek na mapě"
Cohesion: 0.06
Nodes (32): body(), dark(), glass(), Layer, limb(), line(), MarkerIcons, MarkerShape (+24 more)

### Community 7 - "Stahování map"
Cohesion: 0.09
Nodes (9): Downloads, Job, Progress, DownloadsActivity, Row, Header, Item, Catalog (+1 more)

### Community 8 - "RoutePlanner.kt"
Cohesion: 0.06
Nodes (14): TrackAccess, Hint, RoundTrip, RoundTripPlanner, RouteOptions, RoutePlanner, RouteType, CURVY (+6 more)

### Community 9 - "Funkce v README"
Cohesion: 0.07
Nodes (31): GloveMenu, Item, Loga výrobců, Zástupné ikony (Benelli, Jawa, Moto Guzzi), Wikimedia Commons (zdroj log, public domain), Serpentina-latest.apk (GitHub Releases), Sdílení aplikace QR kódem, Výrobce motocyklu a typ cest (+23 more)

### Community 10 - "Gesta na mapě"
Cohesion: 0.05
Nodes (3): LongPressLayer, MotoThemeMenu, NightThemeCallback

### Community 11 - "Aliasy ikon spouštěče"
Cohesion: 0.15
Nodes (22): StartActivity, StartAprilia, StartBenelli, StartBmw, StartCfmoto, StartDefault, StartDucati, StartHarleyDavidson (+14 more)

### Community 13 - "BikeActivity"
Cohesion: 0.10
Nodes (3): BikeActivity, BikeInfo, Maintenance

### Community 14 - "TracksActivity.kt"
Cohesion: 0.14
Nodes (3): TracksActivity, Adapter, Holder

### Community 16 - "Screenshoty: mapa a navigace"
Cohesion: 0.10
Nodes (22): Red Hamburger Menu Button, Right-side Map Control Buttons (download, 3D, locate, zoom), Offline Dark Vector Map with POIs and Rider Marker, Map Screen (01-mapa), Search Bar 'Kam jedeme?', Back Arrow in Fullscreen Menu, Quick POI Chips (fuel, parking, refreshment), Search Results with Type and Distance (+14 more)

### Community 17 - "LeanStats"
Cohesion: 0.19
Nodes (5): LeanStats, RideSummary, RideTracker, LeanStatsFileTest, RideTrackerTest

### Community 18 - "Route"
Cohesion: 0.17
Nodes (3): formatDistance(), formatDuration(), Route

### Community 19 - "RecordingService.kt"
Cohesion: 0.05
Nodes (8): Gpx, GpxTrack, TrackPoint, TrackStats, Recording, State, RecordingService, GpxStatsTest

### Community 20 - "SpeedCameras.kt"
Cohesion: 0.24
Nodes (4): CameraOnRoute, SpeedCamera, SpeedCameras, SpeedCamerasTest

### Community 21 - "Loga výrobců"
Cohesion: 0.11
Nodes (18): Motorcycle brand logo icon set, Aprilia logo (red rectangle, white wordmark), BMW logo (blue-white roundel, grey ring), CFMOTO logo (black monochrome wordmark with circle emblem), Ducati logo (red shield with white wordmark), Harley-Davidson logo (black monochrome bar-and-shield), Honda logo (red wing with wordmark), Husqvarna logo (blue crown-H emblem) (+10 more)

### Community 22 - "Kategorie POI"
Cohesion: 0.12
Nodes (17): MapPoi, ACCOMMODATION, ATTRACTION, CHARGING, EMERGENCY, ENTERTAINMENT, FOOD, FUEL (+9 more)

### Community 23 - "Screenshoty: jízda a náklon"
Cohesion: 0.12
Nodes (17): Lean angle gauge (semicircle dial), Max left/right lean readout (L 38, P 42), Jizda (ride detail) screen, Ride statistics tile grid, Kalibrovat and Vynulovat buttons, Live lean gauge with current angle readout, Phone mounting and calibration instructions (max recorded above 11 km/h), Naklon motocyklu (live lean) screen (+9 more)

### Community 24 - "DiagActivity"
Cohesion: 0.06
Nodes (18): Pid, ADVANCE, AIR, BATTERY, COOLANT, FAN, LOAD, NEUTRAL (+10 more)

### Community 27 - "assertequals"
Cohesion: 0.05
Nodes (12): NightColors, Kind, AREA, LINE, TEXT, Sun, CatalogTest, MarkerAnchorTest (+4 more)

### Community 28 - "Seznam regionů"
Cohesion: 0.15
Nodes (3): RegionAdapter, HeaderHolder, Holder

### Community 30 - "CaponordEcu"
Cohesion: 0.06
Nodes (24): CaponordEcu, DtcProbe, KWP_BY_STATUS_ALL, KWP_BY_STATUS_STORED, KWP_READ_DTC, KWP_STATUS_OF_DTC, OBD_FREEZE_FRAME, OBD_PENDING (+16 more)

### Community 37 - "LaneHint"
Cohesion: 0.29
Nodes (5): LaneHint, Side, ANY, LEFT, RIGHT

### Community 38 - "Režimy pohledu mapy"
Cohesion: 0.25
Nodes (4): MapViewMode, HEADING_2D, NORTH_UP, PERSPECTIVE_3D

### Community 41 - "Jazyk a motiv aplikace"
Cohesion: 0.22
Nodes (8): AppLanguage, CZECH, ENGLISH, SYSTEM, AppTheme, DARK, LIGHT, SYSTEM

### Community 49 - "Typy cest"
Cohesion: 0.29
Nodes (6): RoadType, CURVY, GRAVEL, LOCAL, LONG, RELAXED

### Community 56 - "Režim noční mapy"
Cohesion: 0.40
Nodes (5): NightMap, ALWAYS, APP_THEME, AUTO, NEVER

### Community 57 - "Skript vydání"
Cohesion: 0.60
Nodes (4): fail(), JAVA_HOME, run(), release.sh script

### Community 58 - "Sprite: adventure"
Cohesion: 0.83
Nodes (4): Adventure motorcycle type, Adventure rider body lean strip (grey render), Lean-angle bike sprite strip pattern (23 frames, 4608x192), Adventure motorcycle colour strip

### Community 59 - "Pravidla graphify"
Cohesion: 0.50
Nodes (3): GRAPH_REPORT.md, graphify query/path/explain commands, graphify update after code changes

### Community 60 - "Screenshot: stahování map"
Cohesion: 0.50
Nodes (4): Country search field (Hledat zemi), Data sources: Mapsforge/OpenStreetMap and BRouter routing, Regional offline map list with Stahnout buttons and sizes, Stazeni map (map download) screen

### Community 66 - "Sprite: cruiser"
Cohesion: 1.00
Nodes (3): Cruiser motorcycle type, Cruiser body lean strip (grey render), Cruiser motorcycle colour strip

### Community 67 - "Sprite: naked"
Cohesion: 1.00
Nodes (3): Naked bike body lean strip (grey render), Naked motorcycle type, Naked motorcycle colour strip

### Community 68 - "Sprite: scooter"
Cohesion: 1.00
Nodes (3): Scooter body lean strip (grey render), Scooter motorcycle type, Scooter colour strip

### Community 69 - "Sprite: sport"
Cohesion: 1.00
Nodes (3): Sport bike body lean strip (grey render), Sport motorcycle type, Sport motorcycle colour strip

### Community 70 - "Sprite: touring"
Cohesion: 1.00
Nodes (3): Touring bike body lean strip (grey render), Touring motorcycle type, Touring motorcycle colour strip

### Community 71 - "QR kódy"
Cohesion: 1.00
Nodes (3): Donate QR code, QR code, Share QR code

## Knowledge Gaps
- **148 isolated node(s):** `UNKNOWN`, `OK`, `SOON`, `OVERDUE`, `Connecting` (+143 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 348 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **25 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MainActivity` connect `MainActivity` to `MapController`, `LatLong`, `Měření náklonu`, `TrackLibrary`, `GloveMenu (UI)`, `Navigátor a hlasové pokyny`, `Režimy pohledu mapy`, `Stahování map`, `Pauza aktivit`, `Rozvržení hlavní obrazovky`, `.loadTheme`, `LeanStats`, `Route`, `RecordingService.kt`, `SpeedCameras.kt`, `.generateRoundTrip`, `TrackDetailActivity.kt`, `Location`?**
  _High betweenness centrality (0.266) - this node is a cross-community bridge._
- **Are the 7 inferred relationships involving `CaponordEcu` (e.g. with `.clearingCodesIsStillRefused()` and `.connectsUnlocksAndDecodes()`) actually correct?**
  _`CaponordEcu` has 7 INFERRED edges - model-reasoned connections that need verification._
- **What connects `UNKNOWN`, `OK`, `SOON` to the rest of the system?**
  _148 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Generátor 3D motorek (Python)` be split into smaller, more focused modules?**
  _Cohesion score 0.05777345017851347 - nodes in this community are weakly interconnected._
- **Why does `GloveMenu` connect `Funkce v README` to `GloveMenu (UI)`, `Route`?**
  _High betweenness centrality (0.141) - this node is a cross-community bridge._
- **Should `Hledání cíle a POI` be split into smaller, more focused modules?**
  _Cohesion score 0.06025039123630673 - nodes in this community are weakly interconnected._
- **Should `Měření náklonu` be split into smaller, more focused modules?**
  _Cohesion score 0.06512890094979647 - nodes in this community are weakly interconnected._