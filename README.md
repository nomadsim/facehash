# Facehash

**Deterministic avatar generation for Kotlin Multiplatform**

[![Android](https://img.shields.io/badge/Android-SDK%2024+-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![iOS](https://img.shields.io/badge/iOS-arm64-000000?logo=apple&logoColor=white)](https://developer.apple.com)
[![Desktop](https://img.shields.io/badge/Desktop-JVM%2011+-007396?logo=openjdk&logoColor=white)](https://openjdk.org)
[![Web](https://img.shields.io/badge/Web-JS%20%7C%20WASM-F7DF1E?logo=javascript&logoColor=black)](https://kotlinlang.org/docs/wasm-overview.html)

Generate unique, deterministic avatar faces from any string. The same input always produces the same face, making it perfect for user avatars, identicons, or any scenario requiring consistent visual identifiers.

## Features

- **Deterministic generation** - Same string always produces the same face
- **4 face types** - Round, Cross, Line, and Curved eye styles
- **Projected 3D effect** - Seeded translate/skew/compress projection with configurable intensity
- **Eye blinking** - Optional deterministic blink animation per eye
- **Background variants** - Gradient overlay or solid color
- **Interactive hover** - Face "looks straight" on mouse hover
- **Initial letter display** - Optional first letter below the face
- **Custom color palettes** - Use your own colors or the default Tailwind palette
- **Custom mouth renderer** - Replace the initial with any composable

## Modules

- `facehash` - Compose Multiplatform UI (`Facehash` composable). Depends on `facehash-core` via `api`.
- `facehash-core` - pure, UI-free logic (hashing, scene and projection maths, continuous rotation and glances, face geometry, SVG path parser, and a flat `FacehashRenderModel` for non-Kotlin renderers). See [Core API](#core-api). Usable from any UI toolkit, including SwiftUI through the `FacehashCore` XCFramework:

```bash
./gradlew :facehash-core:assembleFacehashCoreReleaseXCFramework
```

### SwiftUI

`FacehashSwiftUI` is a Swift package (iOS 17+) with a SwiftUI renderer. It draws only from the flat `FacehashRenderModel` of the core (numbers, strings and float arrays), with the same options as the Compose `Facehash`.

1. Add the package. In Xcode choose File > Add Package Dependencies and enter `https://github.com/nomadsim/facehash`, or in `Package.swift`:

   ```swift
   .package(url: "https://github.com/nomadsim/facehash", from: "2.2.0")
   // then, on your target:
   .product(name: "FacehashSwiftUI", package: "facehash")  // the SwiftUI renderer (includes the core)
   .product(name: "FacehashCore", package: "facehash")     // only the core XCFramework
   ```

   Remote installation is supported from the first release after 2.1.0 (2.2.0); each release pins a prebuilt `FacehashCore.xcframework.zip` attached to its GitHub release.
2. Contributors working on a checkout of `main` (or any branch) get a package that uses their own build at `facehash-core/build/XCFrameworks/release/FacehashCore.xcframework`; only release tags pin the prebuilt zip. Build it first with `./gradlew :facehash-core:assembleFacehashCoreReleaseXCFramework`.
3. Do not also link another Kotlin framework that embeds the Kotlin runtime (such as a Compose `ComposeApp`) next to it; export `facehash-core` from that one instead (the demo `iosApp` does this and compiles the same sources via symlinks).

```swift
import FacehashCore
import FacehashSwiftUI
import SwiftUI

FacehashView(name: "Alice", size: 56)

FacehashView(
    name: "Alice",
    size: 64,
    interaction: .lookAtTouch,      // follow a touch, spring back on release
    idleGlances: true,              // occasional glances while at rest
    restPose: .seedAvoidFront,
    mouthLetter: "A"
)

// Caller-driven pose (x tips up, y turns right, [-1, 1]); no internal animation.
FacehashView(name: "Alice", size: 80, rotation: FacehashRotation(x: 0.5, y: -0.3))
```

Options besides `name`, `size`, `variant`, `intensity3d`, `interactive`, `showInitial`, `colors` and `enableBlink`:

- `rotation: FacehashRotation?`: pose the face yourself; hover, touch and glances are off. Use `withAnimation` to animate it.
- `restPose`: `.seed` or `.seedAvoidFront`.
- `interaction`: `.hover` (look straight while hovered or pressed) or `.lookAtTouch`.
- `idleGlances`: loops `FacehashGlances.next()` (wait, turn, hold, back) until the view disappears.
- `reduceMotion`: snap instead of animating and skip glances. Defaults to the system Reduce Motion setting.
- `mouthLetter`: a letter drawn like the initial; only on the initializer without a custom mouth. A custom mouth view goes through the trailing `mouth:` view builder instead.

Touches are observed passively: a `UIGestureRecognizer` on the avatar's window (installed through a hidden anchor view) never cancels or delays touches, allows simultaneous recognition, and fails at once for touches outside the avatar. `List` scrolling and `NavigationLink` taps keep working; if a scroll takes over the touch, the face is released and springs back.

## Core API

`facehash-core` is plain Kotlin Multiplatform (JVM, Android, iOS, ...). Everything below lives in `im.nmds.oss.facehash.core`.

### Continuous pose

A face is posed by a `FacehashRotation(x, y)`: `x` tips the face up (positive) or down, `y` turns it right (positive) or left. Both axes are clamped to [-1, 1] when projected, so spring overshoot is harmless. The seeded positions of a name are the integer corners of that square, and `(0, 0)` is straight ahead.

```kotlin
val scene = createFacehashScene("Alice", colorsLength = 5, intensity3d = Intensity3D.DRAMATIC)

// Re-pose without re-hashing or re-parsing (cheap enough for every animation frame)
val turned = scene.posedAt(FacehashRotation(x = 0.3f, y = -0.8f))

// Or create a scene at a rotation directly
val sameScene = createFacehashScene("Alice", rotation = FacehashRotation(0.3f, -0.8f))

// Just the maths
val projection = facehashProjection(FacehashRotation.FRONT, Intensity3D.MEDIUM) // identity
val preset = Intensity3D.MEDIUM.preset // translate, compress, skewX, skewY, gradientShift at a full turn
```

| Function | Purpose |
|----------|---------|
| `facehashProjection(rotation, intensity)` | translate, scale and skew of the face group (view-box units, degrees) |
| `facehashGradientCenter(rotation, intensity)` | highlight centre in percent of the avatar |
| `FacehashScene.posedAt(rotation)` | the same scene at another rotation |
| `FacehashScene.lerpToFront(progress)` | same as `posedAt(rotation * (1 - progress))` |
| `FacehashScene.eyeTransform(side, originX, originY)` | one affine transform from eye-path coordinates to pixels (face box and projection included) |
| `FacehashScene.eyeTransform(side, originX, originY, eye, blinkScale)` | the same with a vertical blink of `FacehashEye.LEFT` / `RIGHT` |

`FacehashAffineTransform(a, b, c, d, tx, ty)` uses the CoreGraphics convention, `(x, y) -> (a*x + c*y + tx, b*x + d*y + ty)`, with `map`, `then` (apply this, then the other), `IDENTITY`, `translation` and `scale`.

### Look at a point

`FacehashRotation.lookAt(x, y)` takes a point in fractions of the avatar side (`(0, 0)` top-left, `(0.5, 0.5)` centre). The centre gives `FRONT`, a point 0.5 away gives a full turn, and anything farther is clamped to the unit disc with its direction kept.

```kotlin
val gaze = FacehashRotation.lookAt(pointerX / side, pointerY / side)
val frame = scene.posedAt(gaze)
```

### Rest pose

`FacehashRestPose` decides where the face rests when nothing drives it:

| Value | Rest rotation |
|-------|---------------|
| `SEED` | the seeded rotation (straight ahead for one name in nine) |
| `SEED_AVOID_FRONT` | the seeded rotation, but a straight-ahead seed is replaced by one of the 8 other positions, picked from the name's hash |

```kotlin
val rest = facehashRestRotation("Alice", FacehashRestPose.SEED_AVOID_FRONT)
val scene = createFacehashScene("Alice", restPose = FacehashRestPose.SEED_AVOID_FRONT)
scene.restRotation // where it rests; scene.rotation is where it is posed now
```

The result only depends on the name's hash, so it is the same on every platform.

### Glances

`FacehashGlances` schedules idle glances. A renderer loops: wait, turn to the target, hold, return to the rest rotation.

```kotlin
val glance = FacehashGlances.next() // or next(seed = 7L) / next(random)
delay(glance.waitMillis)            // 4 to 10 s at rest
animateTo(glance.target)            // magnitude 0.55 to 1.0, random direction
delay(glance.holdMillis)            // 0.7 to 1.6 s
animateTo(scene.restRotation)
```

`FacehashStyle` holds the matching constants (`GLANCE_TRANSITION_MILLIS`, `RELEASE_SPRING_*`, `FOLLOW_SPRING_*`) so every renderer animates the same way.

### Using facehash-core from Swift

`FacehashRenderModel` is a flat snapshot of one frame, in pixels, made of numbers, strings and `FloatArray`s only. Build one per frame and draw it with CoreGraphics.

```swift
import FacehashCore

let model = FacehashRenderModel.companion.build(
    name: "Alice",
    colorsLength: 5,
    intensity3d: .dramatic,
    restPose: .seedAvoidFront,
    rotationX: 0.3,
    rotationY: -0.8,
    side: 56,
    leftBlink: 1,
    rightBlink: 1,
    showInitial: true,
    mouth: nil
)
```

| Fields | Meaning |
|--------|---------|
| `side`, `originX`, `originY`, `cornerRadius` | square to draw in; the radius is in points and does not scale with `side` |
| `backgroundArgb`, `colorIndex` | default-palette colour as `0xAARRGGBB`; with a custom palette use `colorIndex` |
| `highlightCenterX/Y`, `highlightRadius`, `highlightAlpha`, `highlightFadeStop` | white radial highlight, alpha fading linearly to 0 at `highlightFadeStop` of the radius |
| `leftEyeCommands` / `rightEyeCommands` | eye path as `[op, args...]*` (see below) |
| `leftEyeSvg` / `rightEyeSvg` | the same path as absolute `M L C Z` SVG data |
| `leftEyeA..Ty`, `rightEyeA..Ty` | eye transform including blink, face box and projection |
| `text`, `textX/Y`, `textFontSize`, `textA..Ty` | initial or custom mouth letter (empty for none), bold monospaced black, with its own projection |
| `mouthX/Y` | centre for a custom mouth view (not projected) |
| `rotationX/Y`, `restRotationX/Y` | pose of this frame and the rest pose |
| `blinkDelaySeconds`, `blinkDurationSeconds` | blink timing for this name |

Command op codes: `OP_MOVE` 0 `(x, y)`, `OP_LINE` 1 `(x, y)`, `OP_CUBIC` 2 `(x1, y1, x2, y2, x, y)`, `OP_CLOSE` 3 (no arguments). Coordinates are in the face's own view-box. Transforms are `CGAffineTransform(a:b:c:d:tx:ty:)` values, so draw each eye by building the path, transforming it, and filling it:

```swift
func eyePath(_ cmds: KotlinFloatArray) -> CGMutablePath {
    let path = CGMutablePath()
    var i = 0
    func f(_ k: Int) -> CGFloat { CGFloat(cmds.get(index: Int32(k))) }
    while i < Int(cmds.size) {
        let op = Int(cmds.get(index: Int32(i))); i += 1
        switch op {
        case 0: path.move(to: CGPoint(x: f(i), y: f(i + 1))); i += 2
        case 1: path.addLine(to: CGPoint(x: f(i), y: f(i + 1))); i += 2
        case 2:
            path.addCurve(to: CGPoint(x: f(i + 4), y: f(i + 5)),
                          control1: CGPoint(x: f(i), y: f(i + 1)),
                          control2: CGPoint(x: f(i + 2), y: f(i + 3)))
            i += 6
        default: path.closeSubpath()
        }
    }
    return path
}

var left = CGAffineTransform(a: CGFloat(model.leftEyeA), b: CGFloat(model.leftEyeB),
                             c: CGFloat(model.leftEyeC), d: CGFloat(model.leftEyeD),
                             tx: CGFloat(model.leftEyeTx), ty: CGFloat(model.leftEyeTy))
let leftEye = eyePath(model.leftEyeCommands).copy(using: &left)
```

Draw order: rounded-rect background, white radial highlight, both eyes, then `text` at `(textX, textY)` under the `textA..Ty` transform. The reference implementation is `iosApp/iosApp/Facehash/FacehashView.swift`.

#### When your framework cannot export facehash-core

If your app already has its own Kotlin Multiplatform framework (for example an umbrella framework), do not add the `FacehashCore` XCFramework next to it. Each Kotlin/Native framework carries its own runtime and heap, so two of them in one app cannot share objects and the duplicated runtime symbols are a source of problems. Put `facehash-core` inside your framework instead, in one of two ways.

**Option A: export it.** Make the dependency `api` and export it from the framework binary, so its types appear in your Swift API:

```kotlin
// shared/build.gradle.kts
kotlin {
    sourceSets.commonMain.dependencies {
        api("im.nmds.oss:facehash-core:2.1.0")
    }
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "Shared"
            export("im.nmds.oss:facehash-core:2.1.0")
        }
    }
}
```

Then call `FacehashRenderModel.companion.build(...)` from `import Shared`.

**Option B: wrap it.** Keep the dependency `implementation` and expose a small function in your shared module that takes and returns types you own:

```kotlin
class AvatarFrame(val side: Float, val backgroundArgb: Long, val leftEyeCommands: FloatArray, /* ... */)

fun avatarFrame(name: String, rotationX: Float, rotationY: Float, side: Float): AvatarFrame {
    val m = FacehashRenderModel.build(
        name, 5, Intensity3D.DRAMATIC, FacehashRestPose.SEED_AVOID_FRONT,
        rotationX, rotationY, side, 1f, 1f, true, null
    )
    return AvatarFrame(m.side, m.backgroundArgb, m.leftEyeCommands /* ... */)
}
```

Copying the fields you need into your own class is the dependable route. Returning `FacehashRenderModel` itself from public API without exporting the module is not recommended: Kotlin/Native generally does not expose the members of types from non-exported dependencies, and where a type is still referenced it gets the dependency's module name as a prefix in Objective-C and Swift (something like `Facehash_coreFacehashRenderModel`) or falls back to a supertype. Check the generated `<Framework>.h` before relying on it.

## Installation

### Gradle (Version Catalog)

Add to your `libs.versions.toml`:

```toml
[versions]
facehash = "2.1.0"

[libraries]
facehash = { module = "im.nmds.oss:facehash", version.ref = "facehash" }
```

Then in your module's `build.gradle.kts`:

```kotlin
dependencies {
    implementation(libs.facehash)
}
```

### Direct Dependency

```kotlin
dependencies {
    implementation("im.nmds.oss:facehash:2.1.0")
}
```

> **Note:** Maven coordinates are placeholders. Update with actual published coordinates when available.

## Quick Start

```kotlin
import im.nmds.oss.facehash.Facehash

@Composable
fun UserAvatar() {
    Facehash(name = "Alice")
}
```

Different names generate different faces:

```kotlin
Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Facehash(name = "Alice")
    Facehash(name = "Bob")
    Facehash(name = "Charlie")
}
```

## API Reference

### Facehash Composable

```kotlin
@Composable
fun Facehash(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = FacehashDefaults.DEFAULT_SIZE,
    variant: Variant = FacehashDefaults.DEFAULT_VARIANT,
    intensity3d: Intensity3D = FacehashDefaults.DEFAULT_INTENSITY,
    interactive: Boolean = true,
    showInitial: Boolean = true,
    colors: List<Color> = FacehashDefaults.DEFAULT_COLORS,
    onRenderMouth: (@Composable () -> Unit)? = null,
    enableBlink: Boolean = false,
    rotation: FacehashRotation? = null,
    restPose: FacehashRestPose = FacehashRestPose.SEED,
    interaction: FacehashInteraction = FacehashInteraction.HOVER,
    idleGlances: Boolean = false,
    reduceMotion: Boolean = false,
    mouth: String? = null
)
```

| Parameter       | Type                        | Default          | Description                                    |
| --------------- | --------------------------- | ---------------- | ---------------------------------------------- |
| `name`          | `String`                    | _required_       | Input string for deterministic face generation |
| `modifier`      | `Modifier`                  | `Modifier`       | Standard Compose modifier                      |
| `size`          | `Dp`                        | `40.dp`          | Avatar size                                    |
| `variant`       | `Variant`                   | `GRADIENT`       | Background style                               |
| `intensity3d`   | `Intensity3D`               | `DRAMATIC`       | 3D projection effect strength                  |
| `interactive`   | `Boolean`                   | `true`           | Enable the pointer interaction chosen by `interaction` |
| `showInitial`   | `Boolean`                   | `true`           | Show first letter below face                   |
| `colors`        | `List<Color>`               | Tailwind palette | Custom color palette                           |
| `onRenderMouth` | `@Composable (() -> Unit)?` | `null`           | Custom mouth renderer; wins over `showInitial` and `mouth` |
| `enableBlink`   | `Boolean`                   | `false`          | Enable deterministic eye blinking (not affected by `reduceMotion`) |
| `rotation`      | `FacehashRotation?`         | `null`           | Drives the pose every frame (you animate it); bypasses hover, touch and glance animation |
| `restPose`      | `FacehashRestPose`          | `SEED`           | Rest rotation: the seed, or `SEED_AVOID_FRONT` to replace a straight-ahead seed |
| `interaction`   | `FacehashInteraction`       | `HOVER`          | `HOVER` looks straight on hover; `LOOK_AT_TOUCH` looks toward a pressed pointer and springs back on release |
| `idleGlances`   | `Boolean`                   | `false`          | While resting, occasionally glance in a random direction and back |
| `reduceMotion`  | `Boolean`                   | `false`          | Snap every pose change and disable idle glances |
| `mouth`         | `String?`                   | `null`           | Custom letter drawn like the initial; shown even if `showInitial` is false |

`LOOK_AT_TOUCH` only observes pointer events (it never consumes them), so a parent `Modifier.clickable` still
receives taps and `LazyColumn`/`LazyRow` still scroll; when a scroll takes over, the face springs back to rest.

```kotlin
// Face follows a finger or mouse button held on it, with an occasional idle glance
Facehash(
    name = "Alice",
    interaction = FacehashInteraction.LOOK_AT_TOUCH,
    idleGlances = true,
    restPose = FacehashRestPose.SEED_AVOID_FRONT
)

// Drive the pose yourself
Facehash(name = "Bob", rotation = FacehashRotation.lookAt(0.9f, 0.2f))
```

## Configuration Options

### Intensity3D

Controls the strength of the projected 3D effect (translation, skew, and scale compression of the face, plus a gradient shift):

| Value      | Description                             |
| ---------- | --------------------------------------- |
| `NONE`     | No 3D effect, face is flat              |
| `SUBTLE`   | Slight projection (translate 2.25, skew 1.5°/0.75°) |
| `MEDIUM`   | Moderate projection (translate 3.5, skew 2.5°/1.25°) |
| `DRAMATIC` | Strong projection (translate 5, skew 3.5°/1.75°) - _default_ |

### Variant

Controls the background style:

| Value      | Description                                |
| ---------- | ------------------------------------------ |
| `GRADIENT` | Adds a radial gradient overlay - _default_ |
| `SOLID`    | Plain background color                     |

### FacehashDefaults

Access default values programmatically:

```kotlin
FacehashDefaults.DEFAULT_SIZE      // 40.dp
FacehashDefaults.DEFAULT_INTENSITY // Intensity3D.DRAMATIC
FacehashDefaults.DEFAULT_VARIANT   // Variant.GRADIENT
FacehashDefaults.DEFAULT_COLORS    // Tailwind color palette
FacehashDefaults.FALLBACK_COLOR    // Pink fallback
```

## Examples

### Size Variations

```kotlin
Facehash(name = "Alice", size = 32.dp)
Facehash(name = "Alice", size = 48.dp)
Facehash(name = "Alice", size = 64.dp)
```

### 3D Intensity Levels

```kotlin
Facehash(name = "Bob", intensity3d = Intensity3D.NONE)
Facehash(name = "Bob", intensity3d = Intensity3D.SUBTLE)
Facehash(name = "Bob", intensity3d = Intensity3D.MEDIUM)
Facehash(name = "Bob", intensity3d = Intensity3D.DRAMATIC)
```

### Custom Colors

```kotlin
Facehash(
    name = "Charlie",
    colors = listOf(
        Color(0xFF6366F1), // Indigo
        Color(0xFF8B5CF6), // Violet
        Color(0xFFEC4899)  // Pink
    )
)
```

### Solid Background

```kotlin
Facehash(
    name = "Diana",
    variant = Variant.SOLID
)
```

### Avatar Grid

```kotlin
val names = listOf("Alice", "Bob", "Charlie", "Diana", "Eve", "Frank")

LazyVerticalGrid(columns = GridCells.Fixed(3)) {
    items(names) { name ->
        Facehash(name = name, size = 56.dp)
    }
}
```

### Custom Mouth Renderer

```kotlin
Facehash(
    name = "Eve",
    showInitial = false,
    onRenderMouth = {
        Icon(
            imageVector = Icons.Default.Verified,
            contentDescription = null,
            tint = Color.Black,
            modifier = Modifier.size(12.dp)
        )
    }
)
```

## Platform Support

| Platform | Target                          | Minimum Version |
| -------- | ------------------------------- | --------------- |
| Android  | `androidLibrary`                | SDK 24          |
| iOS      | `iosArm64`, `iosSimulatorArm64` | -               |
| Desktop  | `jvm`                           | JVM 11          |
| Web      | `js`, `wasmJs`                  | Modern browsers |

## Credits

This library is a Kotlin Multiplatform port of the facehash library from [Cossistant](https://github.com/cossistantcom/cossistant), originally implemented in React/TypeScript.
