// Small AVFoundation helper for the store video (no ffmpeg needed).
//   vidtool info   <in.mp4>
//   vidtool decode <in.mp4> <outDir> <fps> <width>        -> outDir/000000.jpg … at a constant frame rate
//   vidtool encode <framesDir> <fps> <out.mp4> [audio.wav] -> H.264 High, BT.709, AAC audio
import AVFoundation
import CoreImage
import Foundation
import ImageIO
import UniformTypeIdentifiers

func fail(_ s: String) -> Never { FileHandle.standardError.write((s + "\n").data(using: .utf8)!); exit(1) }

let args = CommandLine.arguments
guard args.count >= 3 else { fail("usage: vidtool info|decode|encode …") }

func writeJPEG(_ image: CGImage, _ url: URL, quality: Double = 0.92) {
    guard let dest = CGImageDestinationCreateWithURL(url as CFURL, UTType.jpeg.identifier as CFString, 1, nil) else { fail("jpeg dest") }
    CGImageDestinationAddImage(dest, image, [kCGImageDestinationLossyCompressionQuality: quality] as CFDictionary)
    if !CGImageDestinationFinalize(dest) { fail("jpeg write") }
}

func info(_ path: String) async throws {
    let asset = AVURLAsset(url: URL(fileURLWithPath: path))
    let duration = try await asset.load(.duration)
    for track in try await asset.loadTracks(withMediaType: .video) {
        let size = try await track.load(.naturalSize)
        let fps = try await track.load(.nominalFrameRate)
        let rate = try await track.load(.estimatedDataRate)
        print("video \(Int(size.width))x\(Int(size.height)) fps≈\(fps) bitrate≈\(Int(rate / 1000))kbps duration \(duration.seconds)s")
    }
    for track in try await asset.loadTracks(withMediaType: .audio) {
        let rate = try await track.load(.estimatedDataRate)
        print("audio bitrate≈\(Int(rate / 1000))kbps")
    }
}

func decode(_ path: String, _ outDir: String, _ fps: Double, _ width: Int) async throws {
    try FileManager.default.createDirectory(atPath: outDir, withIntermediateDirectories: true)
    let asset = AVURLAsset(url: URL(fileURLWithPath: path))
    guard let track = try await asset.loadTracks(withMediaType: .video).first else { fail("no video") }
    let reader = try AVAssetReader(asset: asset)
    let output = AVAssetReaderTrackOutput(track: track, outputSettings: [kCVPixelBufferPixelFormatTypeKey as String: kCVPixelFormatType_32BGRA])
    output.alwaysCopiesSampleData = false
    reader.add(output)
    reader.startReading()
    let ci = CIContext(options: [.workingColorSpace: CGColorSpace(name: CGColorSpace.sRGB)!])
    var first: Double? = nil
    var k = 0
    var last: CGImage? = nil
    var times: [Double] = []
    func emit(upTo t: Double) {
        // Write the last decoded frame for every output tick before t.
        guard let img = last else { return }
        while Double(k) / fps < t {
            writeJPEG(img, URL(fileURLWithPath: String(format: "%@/%06d.jpg", outDir, k)))
            k += 1
        }
    }
    while let sample = output.copyNextSampleBuffer() {
        guard let pb = CMSampleBufferGetImageBuffer(sample) else { continue }
        let pts = CMSampleBufferGetPresentationTimeStamp(sample).seconds
        if first == nil { first = pts }
        let t = pts - first!
        times.append(t)
        emit(upTo: t)
        var image = CIImage(cvPixelBuffer: pb)
        let scale = Double(width) / image.extent.width
        if abs(scale - 1) > 0.001 {
            image = image.applyingFilter("CILanczosScaleTransform", parameters: [kCIInputScaleKey: scale, kCIInputAspectRatioKey: 1.0])
        }
        last = ci.createCGImage(image, from: image.extent.integral)
    }
    if let lt = times.last { emit(upTo: lt + 1.0 / fps) }
    let gaps = zip(times.dropFirst(), times).map { $0 - $1 }.sorted()
    func pct(_ q: Double) -> Int { gaps.isEmpty ? 0 : Int(gaps[min(gaps.count - 1, Int(Double(gaps.count) * q))] * 1000) }
    print("gaps ms: p50 \(pct(0.5)) p90 \(pct(0.9)) p97 \(pct(0.97)) max \(pct(1.0)); over 100ms: \(gaps.filter { $0 > 0.1 }.count)")
    print("decoded \(times.count) source frames over \(String(format: "%.2f", times.last ?? 0))s, max gap \(String(format: "%.0f", (gaps.max() ?? 0) * 1000))ms -> \(k) frames at \(fps) fps")
}

func encode(_ dir: String, _ fps: Int32, _ out: String, _ audio: String?) async throws {
    let files = try FileManager.default.contentsOfDirectory(atPath: dir).filter { $0.hasSuffix(".jpg") || $0.hasSuffix(".png") }.sorted()
    guard let firstFile = files.first,
          let src0 = CGImageSourceCreateWithURL(URL(fileURLWithPath: "\(dir)/\(firstFile)") as CFURL, nil),
          let img0 = CGImageSourceCreateImageAtIndex(src0, 0, nil) else { fail("no frames") }
    let w = img0.width, h = img0.height
    let url = URL(fileURLWithPath: out)
    try? FileManager.default.removeItem(at: url)
    let writer = try AVAssetWriter(outputURL: url, fileType: .mp4)
    let pixels = Double(w * h)
    let bitrate = Int(pixels * Double(fps) * 0.26)  // about 16 Mbps at 1080p30, plenty for YouTube to re-encode
    let video = AVAssetWriterInput(mediaType: .video, outputSettings: [
        AVVideoCodecKey: AVVideoCodecType.h264,
        AVVideoWidthKey: w, AVVideoHeightKey: h,
        AVVideoColorPropertiesKey: [
            AVVideoColorPrimariesKey: AVVideoColorPrimaries_ITU_R_709_2,
            AVVideoTransferFunctionKey: AVVideoTransferFunction_ITU_R_709_2,
            AVVideoYCbCrMatrixKey: AVVideoYCbCrMatrix_ITU_R_709_2,
        ],
        AVVideoCompressionPropertiesKey: [
            AVVideoAverageBitRateKey: bitrate,
            AVVideoProfileLevelKey: AVVideoProfileLevelH264HighAutoLevel,
            AVVideoMaxKeyFrameIntervalKey: Int(fps),
            AVVideoExpectedSourceFrameRateKey: Int(fps),
            AVVideoH264EntropyModeKey: AVVideoH264EntropyModeCABAC,
        ],
    ])
    video.expectsMediaDataInRealTime = false
    let adaptor = AVAssetWriterInputPixelBufferAdaptor(assetWriterInput: video, sourcePixelBufferAttributes: [
        kCVPixelBufferPixelFormatTypeKey as String: kCVPixelFormatType_32BGRA,
        kCVPixelBufferWidthKey as String: w, kCVPixelBufferHeightKey as String: h,
    ])
    writer.add(video)

    var audioInput: AVAssetWriterInput? = nil
    var audioOutput: AVAssetReaderTrackOutput? = nil
    var audioReader: AVAssetReader? = nil
    if let audio {
        let asset = AVURLAsset(url: URL(fileURLWithPath: audio))
        guard let track = try await asset.loadTracks(withMediaType: .audio).first else { fail("no audio") }
        let reader = try AVAssetReader(asset: asset)
        let o = AVAssetReaderTrackOutput(track: track, outputSettings: [AVFormatIDKey: kAudioFormatLinearPCM, AVLinearPCMBitDepthKey: 16,
            AVLinearPCMIsFloatKey: false, AVLinearPCMIsBigEndianKey: false, AVLinearPCMIsNonInterleaved: false])
        reader.add(o)
        let ai = AVAssetWriterInput(mediaType: .audio, outputSettings: [AVFormatIDKey: kAudioFormatMPEG4AAC, AVSampleRateKey: 48000,
            AVNumberOfChannelsKey: 2, AVEncoderBitRateKey: 192000])
        ai.expectsMediaDataInRealTime = false
        writer.add(ai)
        audioInput = ai; audioOutput = o; audioReader = reader
    }

    guard writer.startWriting() else { fail("writer: \(String(describing: writer.error))") }
    writer.startSession(atSourceTime: .zero)
    audioReader?.startReading()
    let rgb = CGColorSpace(name: CGColorSpace.sRGB)!
    let group = DispatchGroup()

    group.enter()
    var i = 0
    video.requestMediaDataWhenReady(on: DispatchQueue(label: "video")) {
        while video.isReadyForMoreMediaData {
            if i >= files.count { video.markAsFinished(); group.leave(); return }
            autoreleasepool {
                let u = URL(fileURLWithPath: "\(dir)/\(files[i])")
                guard let s = CGImageSourceCreateWithURL(u as CFURL, nil), let img = CGImageSourceCreateImageAtIndex(s, 0, nil) else { fail("read \(u)") }
                var pb: CVPixelBuffer? = nil
                CVPixelBufferPoolCreatePixelBuffer(nil, adaptor.pixelBufferPool!, &pb)
                guard let pb else { fail("pool") }
                CVPixelBufferLockBaseAddress(pb, [])
                let ctx = CGContext(data: CVPixelBufferGetBaseAddress(pb), width: w, height: h, bitsPerComponent: 8,
                                    bytesPerRow: CVPixelBufferGetBytesPerRow(pb), space: rgb,
                                    bitmapInfo: CGImageAlphaInfo.premultipliedFirst.rawValue | CGBitmapInfo.byteOrder32Little.rawValue)!
                ctx.interpolationQuality = .high
                ctx.draw(img, in: CGRect(x: 0, y: 0, width: w, height: h))
                CVPixelBufferUnlockBaseAddress(pb, [])
                if !adaptor.append(pb, withPresentationTime: CMTime(value: CMTimeValue(i), timescale: fps)) { fail("append \(i): \(String(describing: writer.error))") }
            }
            i += 1
        }
    }
    if let ai = audioInput, let ao = audioOutput {
        let end = CMTime(value: CMTimeValue(files.count), timescale: fps)
        group.enter()
        ai.requestMediaDataWhenReady(on: DispatchQueue(label: "audio")) {
            while ai.isReadyForMoreMediaData {
                guard let sb = ao.copyNextSampleBuffer(), CMSampleBufferGetPresentationTimeStamp(sb) < end else {
                    ai.markAsFinished(); group.leave(); return
                }
                ai.append(sb)
            }
        }
    }
    group.wait()
    await writer.finishWriting()
    if writer.status != .completed { fail("finish: \(String(describing: writer.error))") }
    print("encoded \(files.count) frames \(w)x\(h) @\(fps)fps -> \(out) (\(bitrate / 1000) kbps)")
}

let sema = DispatchSemaphore(value: 0)
Task {
    do {
        switch args[1] {
        case "info": try await info(args[2])
        case "decode": try await decode(args[2], args[3], Double(args[4])!, Int(args[5])!)
        case "encode": try await encode(args[2], Int32(args[3])!, args[4], args.count > 5 ? args[5] : nil)
        default: fail("unknown command")
        }
    } catch { fail("error: \(error)") }
    sema.signal()
}
sema.wait()
