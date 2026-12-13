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
- `facehash-core` - pure, UI-free logic (hashing, scene and projection maths, face geometry, SVG path parser). Usable from any UI toolkit, including SwiftUI through the `FacehashCore` XCFramework:

```bash
./gradlew :facehash-core:assembleFacehashCoreReleaseXCFramework
```

### SwiftUI

1. Build the XCFramework with the command above.
2. Add `facehash-core/build/XCFrameworks/release/FacehashCore.xcframework` to your app target under Frameworks, Libraries, and Embedded Content, set to "Do Not Embed" (it is a static framework).
3. Copy `FacehashView.swift` and `FacehashSupport.swift` from `iosApp/iosApp/Facehash/` into your app.

```swift
import SwiftUI

FacehashView(name: "Alice", size: 56)
```

## Installation

### Gradle (Version Catalog)

Add to your `libs.versions.toml`:

```toml
[versions]
facehash = "1.0.0"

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
    implementation("im.nmds.oss:facehash:1.0.0")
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
    enableBlink: Boolean = false
)
```

| Parameter       | Type                        | Default          | Description                                    |
| --------------- | --------------------------- | ---------------- | ---------------------------------------------- |
| `name`          | `String`                    | _required_       | Input string for deterministic face generation |
| `modifier`      | `Modifier`                  | `Modifier`       | Standard Compose modifier                      |
| `size`          | `Dp`                        | `40.dp`          | Avatar size                                    |
| `variant`       | `Variant`                   | `GRADIENT`       | Background style                               |
| `intensity3d`   | `Intensity3D`               | `DRAMATIC`       | 3D projection effect strength                  |
| `interactive`   | `Boolean`                   | `true`           | Enable hover interaction                       |
| `showInitial`   | `Boolean`                   | `true`           | Show first letter below face                   |
| `colors`        | `List<Color>`               | Tailwind palette | Custom color palette                           |
| `onRenderMouth` | `@Composable (() -> Unit)?` | `null`           | Custom mouth renderer                          |
| `enableBlink`   | `Boolean`                   | `false`          | Enable deterministic eye blinking              |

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
| Android  | `androidTarget`                 | SDK 24          |
| iOS      | `iosArm64`, `iosSimulatorArm64` | -               |
| Desktop  | `jvm`                           | JVM 11          |
| Web      | `js`, `wasmJs`                  | Modern browsers |

## Credits

This library is a Kotlin Multiplatform port of the facehash library from [Cossistant](https://github.com/cossistantcom/cossistant), originally implemented in React/TypeScript.
