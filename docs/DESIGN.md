# Lipi — design tokens

The app follows the Figma file [FOSS Document Scanner – App Design](https://www.figma.com/design/7BVcimN4rnR0zgMLh78RXF). The **Screens** page has every screen in a light row and a dark row (camera screens are dark in both). The **Spec · v0.1** page has the foundations, 28 icons and the components with their states: Button, Icon button, Chip, Search field, Document card, Switch, Slider, Snackbar, Banner, List row, Dialog and Spinner.

Colours are the variable collection **Lipi tokens** with a Light and a Dark mode; text uses 11 text styles. The code is in [`android/app/src/main/java/in/commandlinecoding/lipi/ui/theme/`](../android/app/src/main/java/in/commandlinecoding/lipi/ui/theme/). A value changes in both places or in neither.

## Colours

| Figma variable | Light | Dark | In the app |
|---|---|---|---|
| `color/background` | `#F5F6FA` | `#0E1117` | `background` |
| `color/surface` | `#FFFFFF` | `#171B24` | `surface`, `surfaceVariant`, `surfaceContainerLowest` … `surfaceContainerHighest` (dialogs, sheets, menus) |
| `color/outline` | `#E6E8EF` | `#2A303C` | `outline`, `outlineVariant` |
| `color/text` | `#10131A` | `#E8EAF0` | `onBackground`, `onSurface` |
| `color/text-muted` | `#6B7280` | `#9AA3B2` | `onSurfaceVariant` (also the border of text fields) |
| `color/primary` | `#3D5AFE` | `#8C9EFF` | `primary` |
| `color/on-primary` | `#FFFFFF` | `#0B1030` | `onPrimary` |
| `color/primary-tint` | `#E8ECFF` | `#1B2133` | `LipiColors.primaryTint` |
| `color/success`, `color/success-tint` | `#12B76A`, `#E7F7EF` | `#34D399`, `#14291F` | `LipiColors.success`, `successTint` |
| `color/danger`, `color/danger-tint` | `#D92D20`, `#FDECEA` | `#FF7A70`, `#2E1A1C` | `LipiColors.danger`, `dangerTint` |
| `color/warning`, `color/warning-tint` | `#B45309`, `#FFF4DB` | `#FBBF24`, `#2E2615` | not used yet |
| `color/scrim` (at 72%) | `#10131A` | `#000000` | `LipiColors.scrim` (page-count pills) |
| `color/paper-title`, `color/paper-line` | `#C3C9D8`, `#E3E6EE` | `#3A4152`, `#2B3140` | `LipiColors.paperTitle`, `paperLine` |
| `color/thumb-blue` … `color/thumb-rose` | `#E6EAF7` `#E5F0E8` `#F3EADF` `#ECE6F5` `#E4F0F3` `#F2E7E7` | `#1B2133` `#1B2A22` `#2E271D` `#262033` `#1B2A2F` `#2E2323` | `LipiColors.thumbTints` |

The camera screens use their own values in both themes (`color/camera-*`, `CameraPalette` in the code): background `#0B0D12`, muted text `#9AA0AE`, accent `#2DD4A0` on `#04261B`, hint yellow `#FFD54A`, and the indigo `#3D5AFE` for handles and the outline.

Material 3 roles the app does not set (secondary, tertiary and their containers) keep Material's defaults; no screen uses them.

## Type

Inter (SIL Open Font License, see [`third_party/fonts/inter/`](../third_party/fonts/inter/)), one variable font file.

| Use | Size and weight |
|---|---|
| Screen title ("Library") | 30 bold |
| Section heading ("Recent") | 15 semibold |
| Body, search placeholder | 15 regular |
| Chip, tab label | 13 medium |
| Card title | 14 semibold |
| Meta text ("6 pages · Today") | 12 regular |
| Pill, bottom-bar label | 11 medium |

## Shape and spacing

Screen side padding 20 dp; grid gap 14 dp; cards, search field 16 dp radius; chips and pills fully rounded; round icon buttons 40 dp; scan button 64 dp with an indigo shadow at 35%; bottom bar 84 dp.

## States

Besides the happy path, the design covers the empty, no-match and selecting Library, Adjust looking for the page and finding none, Enhance preparing and failing, export saving, saved and failed, the camera hints and the camera permission screen.
