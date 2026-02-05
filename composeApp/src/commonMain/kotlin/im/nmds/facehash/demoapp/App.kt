package im.nmds.facehash.demoapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import im.nmds.facehash.Facehash
import im.nmds.facehash.FacehashDefaults
import im.nmds.facehash.Intensity3D
import im.nmds.facehash.Variant

@Composable
@Preview
fun App() {
    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Header
                Text(
                    text = "Facehash Demo",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                // Section 1: Different Names
                DemoSection(title = "Different Names") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("John", "Alice", "Bob", "Charlie", "Diana", "Eve").forEach { name ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Facehash(name = name)
                                Text(
                                    text = name,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Section 2: Size Variations
                DemoSection(title = "Size Variations") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        listOf(24.dp, 32.dp, 40.dp, 56.dp, 72.dp).forEach { size ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Facehash(name = "SizeTest", size = size)
                                Text(
                                    text = "${size.value.toInt()}dp",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Section 3: All Face Types
                DemoSection(title = "Face Types (hash-based selection)") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // These names produce different face types (verified against TypeScript)
                        // Alice: hash % 4 = 0 -> ROUND
                        // Bob: hash % 4 = 1 -> CROSS
                        // Charlie: hash % 4 = 2 -> LINE
                        // John: hash % 4 = 3 -> CURVED
                        listOf(
                            "Alice" to "Round",
                            "Bob" to "Cross",
                            "Charlie" to "Line",
                            "John" to "Curved"
                        ).forEach { (name, faceType) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Facehash(name = name, size = 56.dp)
                                Text(
                                    text = faceType,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Section 4: Variant Comparison
                DemoSection(title = "Variants") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Facehash(
                                name = "Gradient",
                                size = 56.dp,
                                variant = Variant.GRADIENT
                            )
                            Text(
                                text = "Gradient",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Facehash(
                                name = "Solid",
                                size = 56.dp,
                                variant = Variant.SOLID
                            )
                            Text(
                                text = "Solid",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Section 5: 3D Intensity Levels
                DemoSection(title = "3D Intensity Levels") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Intensity3D.entries.forEach { intensity ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Facehash(
                                    name = "3DTest",
                                    size = 48.dp,
                                    intensity3d = intensity
                                )
                                Text(
                                    text = intensity.name.lowercase().replaceFirstChar { it.uppercase() },
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Section 6: Custom Colors
                DemoSection(title = "Custom Colors") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Custom purple/cyan palette
                        val customColors = listOf(
                            Color(0xFF8B5CF6), // purple
                            Color(0xFF06B6D4), // cyan
                            Color(0xFFF43F5E), // rose
                            Color(0xFF84CC16)  // lime
                        )

                        listOf("Custom1", "Custom2", "Custom3", "Custom4").forEach { name ->
                            Facehash(
                                name = name,
                                size = 48.dp,
                                colors = customColors
                            )
                        }
                    }
                }

                // Section 7: No Initial
                DemoSection(title = "Without Initial") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("NoInit1", "NoInit2", "NoInit3").forEach { name ->
                            Facehash(
                                name = name,
                                size = 48.dp,
                                showInitial = false
                            )
                        }
                    }
                }

                // Section 8: Interactive Demo
                DemoSection(title = "Interactive (hover to see effect)") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Facehash(
                                name = "Interactive",
                                size = 64.dp,
                                interactive = true
                            )
                            Text(
                                text = "Interactive",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Facehash(
                                name = "Static",
                                size = 64.dp,
                                interactive = false
                            )
                            Text(
                                text = "Non-interactive",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Section 9: Grid of many faces
                DemoSection(title = "Avatar Grid") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (0..2).forEach { row ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                (0..5).forEach { col ->
                                    val index = row * 6 + col
                                    Facehash(
                                        name = "User$index",
                                        size = 40.dp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun DemoSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                )
                .padding(16.dp)
        ) {
            content()
        }
    }
}
