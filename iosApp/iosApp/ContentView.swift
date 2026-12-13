import ComposeApp
import SwiftUI
import UIKit

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        TabView {
            ComposeView()
                .ignoresSafeArea()
                .tabItem { Label("Compose", systemImage: "square.stack.3d.up") }

            SwiftUIDemoView()
                .tabItem { Label("SwiftUI", systemImage: "swift") }
        }
    }
}
