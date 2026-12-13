import AriaKit
import AVFoundation
import CryptoKit
import MediaPlayer
import Security
import UIKit

@main
final class AppDelegate: UIResponder, UIApplicationDelegate {
    var window: UIWindow?
    private let platform = IOSPlatform()

    func application(_ application: UIApplication,
                     didFinishLaunchingWithOptions options: [UIApplication.LaunchOptionsKey: Any]?) -> Bool {
        let window = UIWindow(frame: UIScreen.main.bounds)
        window.rootViewController = AriaAppKt.makeAriaController(platform: platform)
        window.makeKeyAndVisible()
        self.window = window
        return true
    }
}

final class IOSPlatform: NSObject, Platform {
    private let player = AVPlayer()
    private var preferredRate: Float = 1
    private let tokenQuery: [String: Any] = [
        kSecClass as String: kSecClassGenericPassword,
        kSecAttrService as String: "Aria iOS",
        kSecAttrAccount as String: "yandex-oauth"
    ]

    override init() {
        super.init()
        let audioSession = AVAudioSession.sharedInstance()
        try? audioSession.setCategory(.playback)
        let commands = MPRemoteCommandCenter.shared()
        commands.playCommand.addTarget { [weak self] _ in
            self?.setPlaying(playing: true)
            return .success
        }
        commands.pauseCommand.addTarget { [weak self] _ in
            self?.setPlaying(playing: false)
            return .success
        }
        commands.changePlaybackPositionCommand.addTarget { [weak self] event in
            guard let event = event as? MPChangePlaybackPositionCommandEvent else { return .commandFailed }
            self?.seek(seconds: event.positionTime)
            return .success
        }
    }

    func readToken() -> String? {
        var query = tokenQuery
        query[kSecReturnData as String] = true
        var item: CFTypeRef?
        guard SecItemCopyMatching(query as CFDictionary, &item) == errSecSuccess,
              let data = item as? Data else { return nil }
        return String(data: data, encoding: .utf8)
    }

    func writeToken(token: String) -> Bool {
        if token.isEmpty {
            let status = SecItemDelete(tokenQuery as CFDictionary)
            return status == errSecSuccess || status == errSecItemNotFound
        }
        let data = Data(token.utf8)
        let values = [kSecValueData as String: data]
        let status = SecItemUpdate(tokenQuery as CFDictionary, values as CFDictionary)
        if status != errSecItemNotFound { return status == errSecSuccess }
        var query = tokenQuery
        query[kSecValueData as String] = data
        query[kSecAttrAccessible as String] = kSecAttrAccessibleWhenUnlockedThisDeviceOnly
        return SecItemAdd(query as CFDictionary, nil) == errSecSuccess
    }

    func md5(value: String) -> String {
        Insecure.MD5.hash(data: Data(value.utf8)).map { String(format: "%02x", $0) }.joined()
    }

    func hmac(value: String, key: String) -> String {
        let signature = HMAC<SHA256>.authenticationCode(
            for: Data(value.utf8), using: SymmetricKey(data: Data(key.utf8))
        )
        return Data(signature).base64EncodedString()
    }

    func loadAudio(url: String, title: String, artist: String, duration: Double) {
        guard let address = URL(string: url) else { return }
        player.replaceCurrentItem(with: AVPlayerItem(url: address))
        MPNowPlayingInfoCenter.default().nowPlayingInfo = [
            MPMediaItemPropertyTitle: title,
            MPMediaItemPropertyArtist: artist,
            MPMediaItemPropertyPlaybackDuration: duration
        ]
        setPlaying(playing: true)
    }

    func setPlaying(playing: Bool) {
        guard player.currentItem != nil else { return }
        if playing {
            try? AVAudioSession.sharedInstance().setActive(true)
            player.playImmediately(atRate: preferredRate)
        } else {
            player.pause()
        }
        updateNowPlaying(position: position(), rate: playing ? Double(preferredRate) : 0)
    }

    func setSpeed(speed: Double) {
        preferredRate = Float(speed)
        if player.rate > 0 { player.rate = preferredRate }
    }

    func shareText(text: String) {
        guard let sceneWindow = UIApplication.shared.windows.first(where: { $0.isKeyWindow }),
              let controller = sceneWindow.rootViewController else { return }
        let sheet = UIActivityViewController(activityItems: [text], applicationActivities: nil)
        sheet.popoverPresentationController?.sourceView = controller.view
        controller.present(sheet, animated: true)
    }

    func isPlaying() -> Bool { player.rate > 0 }

    func position() -> Double {
        let seconds = player.currentTime().seconds
        return seconds.isFinite ? seconds : 0
    }

    func playbackFailed() -> Bool { player.currentItem?.status == .failed }

    func ended() -> Bool {
        guard let duration = player.currentItem?.duration.seconds, duration.isFinite, duration > 0 else {
            return false
        }
        return player.rate == 0 && position() >= duration - 0.1
    }

    func seek(seconds: Double) {
        player.seek(to: CMTime(seconds: seconds, preferredTimescale: 1000),
                    toleranceBefore: .zero, toleranceAfter: .zero)
        updateNowPlaying(position: seconds, rate: Double(player.rate))
    }

    func stopAudio() {
        player.pause()
        player.replaceCurrentItem(with: nil)
        MPNowPlayingInfoCenter.default().nowPlayingInfo = nil
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
    }

    private func updateNowPlaying(position: Double, rate: Double) {
        let center = MPNowPlayingInfoCenter.default()
        guard var info = center.nowPlayingInfo else { return }
        info[MPNowPlayingInfoPropertyElapsedPlaybackTime] = position
        info[MPNowPlayingInfoPropertyPlaybackRate] = rate
        center.nowPlayingInfo = info
    }
}
