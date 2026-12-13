import SwiftUI
import UIKit

/// Passive touch observation for `FacehashView`.
///
/// SwiftUI gestures (`DragGesture` and friends) on the avatar would compete with `List` scrolling
/// and `NavigationLink` taps. Instead, a `UIGestureRecognizer` is installed on the avatar's
/// *window*, found through a tiny anchor view placed behind the avatar. The recognizer:
///
/// - never cancels or delays touches (`cancelsTouchesInView`, `delaysTouchesBegan` and
///   `delaysTouchesEnded` are all false) and is never required to fail by other recognizers;
/// - allows simultaneous recognition with every other recognizer;
/// - fails immediately (`state = .failed`) for any touch sequence that does not start inside the
///   avatar's frame (or that is not a single touch), so it costs nothing elsewhere on screen;
/// - for a touch that starts inside, stays in `.possible` and only reports locations (as fractions
///   of the avatar side) from `touchesBegan` / `touchesMoved`; a recognizer that never recognises
///   cannot interfere with any other recognizer or control;
/// - reports the end on `touchesEnded` / `touchesCancelled`, then fails so it resets. Because it
///   recognises simultaneously, UIKit keeps delivering the touch while a scroll view pans, so on
///   each move it checks whether a scroll view's recognizer on the same touch has begun; if so it
///   ends tracking and the face springs back as the list starts to scroll.
///
/// One window recognizer is installed per tracked avatar.
enum FacehashTouchEvent {
    /// Location of the touch in fractions of the avatar's width and height ((0.5, 0.5) is the centre).
    case moved(CGPoint)
    case ended
}

final class FacehashTouchRecognizer: UIGestureRecognizer, UIGestureRecognizerDelegate {
    weak var anchor: UIView?
    var handler: ((FacehashTouchEvent) -> Void)?
    private weak var tracked: UITouch?

    override init(target: Any?, action: Selector?) {
        super.init(target: target, action: action)
        cancelsTouchesInView = false
        delaysTouchesBegan = false
        delaysTouchesEnded = false
        delegate = self
    }

    /// Ends an in-flight touch (if any). Used when the recognizer is disabled, detached or its window
    /// goes away, since UIKit never delivers `.ended` in those cases. Those calls arrive inside a
    /// SwiftUI view update (`updateUIView`, `dismantleUIView`, window removal), so the handler, which
    /// mutates `@State`, is notified on the next main-queue turn, and only if `notify` is true.
    func cancelTracking(notify: Bool = true) {
        guard tracked != nil else { return }
        tracked = nil
        guard notify else { return }
        DispatchQueue.main.async { [weak self] in self?.handler?(.ended) }
    }

    /// Whether `touch` really lands on the avatar rather than on something covering it. Rules:
    /// - no ancestor of the anchor (up to the window) is hidden or nearly transparent;
    /// - every ancestor that clips to bounds contains the touch (a scrolled-off or clipped avatar);
    /// - the touch's hit view is an ancestor of the anchor (the avatar's own container, a cell or a
    ///   scroll view) or lies inside the view of the anchor's nearest owning view controller, found
    ///   through the public responder chain. That covers `UIHostingController` and
    ///   `UIHostingConfiguration` cells alike; a navigation bar, a tab bar or a presented sheet
    ///   belongs to another controller's view and is rejected.
    private func isOnAvatar(_ touch: UITouch, anchor: UIView) -> Bool {
        var view: UIView? = anchor
        while let current = view {
            if current.isHidden || current.alpha <= 0.01 { return false }
            if current.clipsToBounds, !current.bounds.contains(touch.location(in: current)) { return false }
            view = current.superview
        }
        guard let hit = touch.view else { return false }
        if anchor.isDescendant(of: hit) { return true }
        if let owner = Self.owningViewController(of: anchor), hit.isDescendant(of: owner.view) { return true }
        return false
    }

    private static func owningViewController(of view: UIView) -> UIViewController? {
        var responder: UIResponder? = view.next
        while let current = responder {
            if let controller = current as? UIViewController { return controller }
            responder = current.next
        }
        return nil
    }

    private func report(_ touch: UITouch) {
        guard let anchor, anchor.bounds.width > 0, anchor.bounds.height > 0 else { return }
        let point = touch.location(in: anchor)
        handler?(.moved(CGPoint(x: point.x / anchor.bounds.width, y: point.y / anchor.bounds.height)))
    }

    override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent) {
        // A further finger while tracking is ignored; the first finger keeps being tracked.
        if tracked != nil { return }
        guard touches.count == 1, let touch = touches.first,
              let anchor, anchor.window != nil,
              anchor.bounds.contains(touch.location(in: anchor)),
              isOnAvatar(touch, anchor: anchor) else {
            state = .failed
            return
        }
        tracked = touch
        report(touch)
    }

    override func touchesMoved(_ touches: Set<UITouch>, with event: UIEvent) {
        guard let tracked, touches.contains(tracked) else { return }
        if isScrolling(tracked) {
            finish(touches)
            return
        }
        report(tracked)
    }

    /// True once a scroll view (List, ScrollView) has started panning with this touch.
    private func isScrolling(_ touch: UITouch) -> Bool {
        touch.gestureRecognizers?.contains { other in
            other !== self && other.view is UIScrollView && (other.state == .began || other.state == .changed)
        } ?? false
    }

    override func touchesEnded(_ touches: Set<UITouch>, with event: UIEvent) {
        finish(touches)
    }

    override func touchesCancelled(_ touches: Set<UITouch>, with event: UIEvent) {
        finish(touches)
    }

    private func finish(_ touches: Set<UITouch>) {
        guard let tracked, touches.contains(tracked) else { return }
        self.tracked = nil
        handler?(.ended)
        state = .failed
    }

    override func reset() {
        cancelTracking()
    }

    // MARK: UIGestureRecognizerDelegate

    func gestureRecognizer(
        _ gestureRecognizer: UIGestureRecognizer,
        shouldRecognizeSimultaneouslyWith other: UIGestureRecognizer
    ) -> Bool { true }

    func gestureRecognizer(
        _ gestureRecognizer: UIGestureRecognizer,
        shouldRequireFailureOf other: UIGestureRecognizer
    ) -> Bool { false }

    func gestureRecognizer(
        _ gestureRecognizer: UIGestureRecognizer,
        shouldBeRequiredToFailBy other: UIGestureRecognizer
    ) -> Bool { false }
}

/// Anchor view that installs the recognizer on its window while attached. It owns the recognizer:
/// attaching, enabling and tearing it down (ending any in-flight touch) all happen here.
final class FacehashAnchorView: UIView {
    private let recognizer = FacehashTouchRecognizer(target: nil, action: nil)
    private weak var installedWindow: UIWindow?

    override init(frame: CGRect) {
        super.init(frame: frame)
        isUserInteractionEnabled = false
        backgroundColor = .clear
        recognizer.anchor = self
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) { fatalError("init(coder:) is not supported") }

    func update(enabled: Bool, onEvent: @escaping (FacehashTouchEvent) -> Void) {
        recognizer.handler = onEvent
        if !enabled { recognizer.cancelTracking() }
        recognizer.isEnabled = enabled
    }

    func detach() {
        // The view is being torn down: drop the touch without calling back into its state.
        recognizer.cancelTracking(notify: false)
        recognizer.handler = nil
        installedWindow?.removeGestureRecognizer(recognizer)
        installedWindow = nil
    }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        installedWindow?.removeGestureRecognizer(recognizer)
        installedWindow = window
        window?.addGestureRecognizer(recognizer)
    }

    override func willMove(toWindow newWindow: UIWindow?) {
        if newWindow == nil {
            recognizer.cancelTracking()
            installedWindow?.removeGestureRecognizer(recognizer)
            installedWindow = nil
        }
        super.willMove(toWindow: newWindow)
    }
}

/// Places the anchor behind the avatar and forwards the recognizer's events.
struct FacehashTouchAnchor: UIViewRepresentable {
    var enabled: Bool
    var onEvent: (FacehashTouchEvent) -> Void

    func makeUIView(context: Context) -> FacehashAnchorView {
        FacehashAnchorView()
    }

    func updateUIView(_ view: FacehashAnchorView, context: Context) {
        view.update(enabled: enabled, onEvent: onEvent)
    }

    static func dismantleUIView(_ view: FacehashAnchorView, coordinator: ()) {
        view.detach()
    }
}
