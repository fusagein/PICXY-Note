# PICXY Note

Part of the **PICXY Suite** (`Productivity`) — a 100% native minimalist Android notes app crafted with **Kotlin**, **Jetpack Compose**, and native **SQLite**.

## Features
- **Liquid Glass UI** powered by [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) + new PICXY color palette (`#080808` → `#F4F4F0`)
- Bundled **Inter** typography + 100% official **Tabler Icons**
- Native **SQLite** database with Folders, Tags, Pinning, Archive & Trash recovery
- Rich Editor with **Undo/Redo**, **Interactive Checklists**, quick formatting bar, auto-save, live word/char/reading stats
- **4-Digit Passcode Note Lock** (SHA-256 salted hash)
- **Export & Share** (`.md`, `.txt`) + **Full JSON Backup & Restore**
- Complete Settings Control Center
- **Duplicate note** — one-tap copy from the actions sheet

---

## 🎨 Color Palette

| Role | Hex |
| :--- | :--- |
| Main Background | `#080808` |
| Secondary Background | `#151515` |
| Cards & Panels | `#1B1B1B` |
| Inner Surface | `#202020` |
| Primary White | `#F4F4F0` |
| Secondary White | `#EDEDE8` |
| Soft White | `#E3E3DC` |

## 🏗 Architecture
Room (SQLite) persistence with a Compose editor/home; markdown & checklist serialization in `NoteUtils` (unit-tested).

## 🔐 Permissions
- `None (no sensitive permissions)`

All permissions are requested at runtime with an explanation; nothing is uploaded — every operation is local to the device.

## ✅ Testing
- `./gradlew testDebugUnitTest` — markdown serialization & checklist parsing — pure JVM, no device needed.
- CI on every push: debug + release assemble, `bundleRelease`, non-blocking osv-scanner dependency report, and SHA-256 checksums published with the GitHub release.

## Liquid Glass UI

Editorial identity: type-led hierarchy with liquid-glass toolbars, chips and dialogs.

- Shared design system in `ui/theme/` (`PicxyColors`, `PicxyTypography`, `PicxyShapes`, `PicxyDimensions`, `PicxyMotion`) and `ui/glass/PicxyGlass.kt` (`GlassSurface`, `GlassButton` variants, `GlassIconButton`, `GlassToggle`, `GlassChip`, `GlassProgress`, `GlassToolbar`, `GlassTabBar`, `GlassDialog`, `glassSheet`, `GlassScrim`).
- Real backdrop rendering via [Kyant0/AndroidLiquidGlass `backdrop` 1.0.0](https://github.com/Kyant0/AndroidLiquidGlass): one `rememberLayerBackdrop` host per activity, `drawBackdrop { vibrancy + blur + lens }` in every glass component — no fake translucency, no generic blur rectangles.
- Every control keeps a **functional opaque fallback** when no backdrop is present; 48dp touch targets, TalkBack roles, reduced-motion springs.
- Monochrome 9-hex palette, Inter typeface, Tabler Outline icons only (see `STANDARDS.md` in the suite).

## License

Licensed under the [GNU General Public License v3.0](LICENSE) — see [LICENSE](LICENSE) for the full text.
