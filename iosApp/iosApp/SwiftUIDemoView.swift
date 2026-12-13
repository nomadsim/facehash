#if canImport(FacehashCore)
import FacehashCore
#else
import ComposeApp
#endif
import SwiftUI

struct SwiftUIDemoView: View {
    @State private var typedName = "Your name"
    private let names = ["Alice", "Bob", "Charlie", "Dana"]
    private let sizes: [CGFloat] = [40, 56, 80]
    private let intensities: [(String, Intensity3D)] = [
        ("none", .none), ("subtle", .subtle), ("medium", .medium), ("dramatic", .dramatic)
    ]

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 24) {
                section("Type a name") {
                    HStack(spacing: 16) {
                        TextField("Name", text: $typedName)
                            .textFieldStyle(.roundedBorder)
                        FacehashView(name: typedName, size: 64)
                    }
                }

                section("Sizes") {
                    HStack(alignment: .bottom, spacing: 16) {
                        ForEach(sizes, id: \.self) { FacehashView(name: "Alice", size: $0) }
                    }
                }

                section("Names") {
                    HStack(spacing: 12) {
                        ForEach(names, id: \.self) { FacehashView(name: $0, size: 56) }
                    }
                }

                section("Gradient and solid") {
                    HStack(spacing: 12) {
                        ForEach(names, id: \.self) { FacehashView(name: $0, size: 56, variant: .gradient) }
                    }
                    HStack(spacing: 12) {
                        ForEach(names, id: \.self) { FacehashView(name: $0, size: 56, variant: .solid) }
                    }
                }

                section("3D intensity") {
                    HStack(spacing: 12) {
                        ForEach(intensities, id: \.0) { entry in
                            VStack {
                                FacehashView(name: "Alice", size: 64, intensity3d: entry.1)
                                Text(entry.0).font(.caption)
                            }
                        }
                    }
                }

                section("Blinking") {
                    HStack(spacing: 12) {
                        ForEach(names, id: \.self) { FacehashView(name: $0, size: 56, enableBlink: true) }
                    }
                }

                section("Custom mouth") {
                    HStack(spacing: 12) {
                        FacehashView(name: "Alice", size: 80) {
                            Capsule().fill(Color.black).frame(width: 28, height: 8)
                        }
                        FacehashView(name: "Bob", size: 80, enableBlink: true) {
                            Text("^_^").font(.system(size: 18, weight: .bold, design: .monospaced))
                        }
                    }
                }
            }
            .padding()
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private func section<Content: View>(_ title: String, @ViewBuilder content: () -> Content) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title).font(.headline)
            content()
        }
    }
}
