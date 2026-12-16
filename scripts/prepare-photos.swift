import AppKit
import ImageIO
import UniformTypeIdentifiers

// Render pixels into a fresh JPEG. Do not copy filenames, EXIF, GPS or other source properties.
func exportPhoto(_ photo: URL, to output: URL) -> Bool {
    let options: [CFString: Any] = [
        kCGImageSourceCreateThumbnailFromImageAlways: true,
        kCGImageSourceCreateThumbnailWithTransform: true,
        kCGImageSourceThumbnailMaxPixelSize: 2560
    ]
    guard let source = CGImageSourceCreateWithURL(photo as CFURL, nil),
          let pixels = CGImageSourceCreateThumbnailAtIndex(source, 0, options as CFDictionary),
          let writer = CGImageDestinationCreateWithURL(output as CFURL, "public.jpeg" as CFString, 1, nil)
    else { return false }
    CGImageDestinationAddImage(writer, pixels, [kCGImageDestinationLossyCompressionQuality: 0.9] as CFDictionary)
    return CGImageDestinationFinalize(writer)
}

let args = CommandLine.arguments
let destination = URL(fileURLWithPath: args[1], isDirectory: true)
var photos = args.dropFirst(2).map { URL(fileURLWithPath: $0) }
if photos.isEmpty {
    NSApplication.shared.setActivationPolicy(.accessory)
    NSApplication.shared.activate(ignoringOtherApps: true)
    let panel = NSOpenPanel()
    panel.title = "Add photos to the Cozyla slideshow"
    panel.prompt = "Send copies"
    panel.allowsMultipleSelection = true
    panel.canChooseDirectories = false
    if #available(macOS 11, *) {
        panel.allowedContentTypes = [.jpeg, .png, .heic, .heif, .tiff]
    }
    guard panel.runModal() == .OK else { exit(0) }
    photos = panel.urls
}

for (index, photo) in photos.enumerated() {
    let output = destination.appendingPathComponent("\(index).jpg")
    let success = autoreleasepool { exportPhoto(photo, to: output) }
    if !success {
        print("Could not read image \(index + 1). Nothing sent. Choose JPEG, PNG, HEIC or TIFF images.")
        exit(1)
    }
}
