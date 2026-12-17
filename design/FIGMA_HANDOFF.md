# Motion Photo Studio — Figma handoff

This file is the implementation handoff specification. The UI is implemented with official
Jetpack Compose Material 3 components; no third-party UI kit or custom widget library is used.

## Figma frame

- Frame: Android phone, 393 × 852 dp reference layout
- Grid: 4 dp base spacing
- Horizontal page inset: 20 dp
- Main vertical rhythm: 16 dp
- Large card radius: 28–30 dp
- Primary action height: 58 dp
- Scroll behavior: one vertically scrolling content column beneath the top app bar

## Fixed brand color

The brand color is deliberately locked. Do not add a color picker or dynamic color option.

| Token | Light | Dark |
|---|---|---|
| Primary | `#2457D6` | `#B5C6FF` |
| On Primary | `#FFFFFF` | `#002A78` |
| Primary Container | `#DCE3FF` | `#173E9C` |
| On Primary Container | `#00164D` | `#DCE3FF` |

Dark mode changes tonal roles for contrast, not the selected brand hue.

## Screen anatomy

1. Top app bar
   - Product title: Motion Photo
   - Eyebrow: STUDIO / ANDROID
2. Hero copy
   - Headline: 让照片动起来。
   - Supporting text: 把 MP4 封装为单文件 Android Motion Photo。
3. Cover preview card
   - 30 dp rounded container
   - Extracted frame fills the card with crop behavior
   - Small bottom-left “封面预览” label
4. Source card
   - Step label: 01 / 视频来源
   - Select / replace action
   - Video filename, duration and cover timestamp
   - Material 3 Slider for cover-frame selection
5. Output card
   - Step label: 02 / 输出格式
   - Google Motion Photo
   - JPEG + XMP directory + original MP4 explanation
6. Status and progress
   - Material 3 LinearProgressIndicator
   - Inline success/error feedback
7. Primary action
   - Full-width Material 3 Button
   - Label: 生成动态照片

## Component inventory

Use only components from `androidx.compose.material3` for interactive and structural UI:
- `TopAppBar`
- `Card`
- `FilledTonalButton`
- `Slider`
- `LinearProgressIndicator`
- `Button`
- `Surface`
- `Text`

Use Figma components/variants for the handoff source of truth:
- `AppBar / Default`
- `Card / Preview`
- `Card / Step`
- `Button / Primary`
- `Button / Tonal`
- `Slider / Cover position`
- `Status / Progress`
- `Status / Error`

## Interaction states to prototype in Figma

- Empty: no video selected
- Selected: preview visible, slider active
- Processing: controls disabled, progress visible
- Success: export complete status
- Error: error message uses the theme error role

## Constraints

- No dynamic color.
- No user-facing theme color selector.
- No gradients, glassmorphism, external icon packs, or third-party UI component libraries.
- Use Material 3 color roles and typography roles rather than arbitrary per-component colors.
