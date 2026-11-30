# Seba Blood Foundation — Android UI Design Rules

## Shared visual system
- Brand palette: Seba red `#B5121B`, deep red `#8E0E15`, white, and neutral surfaces.
- Light and dark color schemes are defined centrally in `Ui.kt`.
- Each screen exposes a theme switch in the app bar. The selection is saved in app preferences and restored at launch.
- Common Material 3 shapes, typography hierarchy, cards, fields, buttons, badges, status colors, and spacing are shared across the application.
- Content is centered and capped at 1080 dp on wider screens; it remains full-width on phones.
- Status/navigation bars follow the selected theme. Text using neutral gray has been switched to theme-aware surface text colors.
- Shared loading, empty, error/retry, and success components are available in `Ui.kt`.

## Typography / Hind Siliguri
- Official Hind Siliguri font files are bundled in `app/src/main/res/font/`.
- Registered weights: Light 300, Regular 400, Medium 500, SemiBold 600, and Bold 700.
- The shared `HindSiliguri` FontFamily is applied to the Material 3 typography hierarchy in `SebaTheme`, so screens using MaterialTheme typography inherit the family.
- Resource names use Android-safe lowercase filenames: `hind_siliguri_light`, `hind_siliguri_regular`, `hind_siliguri_medium`, `hind_siliguri_semibold`, and `hind_siliguri_bold`.
- Source: https://fonts.google.com/specimen/Hind+Siliguri

## Main implementation
- Shared theme and screen chrome: `app/src/main/java/com/sebafoundation/blood/Ui.kt`
- Persistent theme preference initialization: `MainActivity.kt`
- Public, member, applicant and admin pages inherit the shared system through `Screen`.
