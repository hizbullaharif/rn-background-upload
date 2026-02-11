import Foundation
import UniformTypeIdentifiers
import React
import Photos
import MobileCoreServices

@objc(BackgroundUploadSwift)
public class BackgroundUpload: NSObject , URLSessionDelegate, URLSessionTaskDelegate, URLSessionDataDelegate {
  
  private var uploadId: UInt = 0

  var uploadSession: URLSession?
  private let BACKGROUND_SESSION_ID = "ReactNativeBackgroundUpload"
  private let uploadIdQueue = DispatchQueue(label: "com.backgroundupload.uploadId")

  // MARK: - File Info
  @objc(getFileInfo:resolve:reject:)
  public func getFileInfo(_ path: String, resolve: @escaping RCTPromiseResolveBlock, reject: @escaping RCTPromiseRejectBlock) {
    do {
      // Handle encoding for non-latin characters
      guard let escapedPath = path.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed),
            let fileUri = URL(string: escapedPath) else {
        reject("RN Uploader", "Invalid path or encoding error", nil)
        return
      }
      
      let pathWithoutProtocol = fileUri.path
      let name = fileUri.lastPathComponent
      let extensionName = fileUri.pathExtension
      
      let fileManager = FileManager.default
      let exists = fileManager.fileExists(atPath: pathWithoutProtocol)
      
      // Prepare the response dictionary
      var params: [String: Any] = [
        "name": name,
        "extension": extensionName,
        "exists": exists
      ]
      
      if exists {
        // Get MIME Type
        params["mimeType"] = self.guessMIMEType(from: name)
        
        // Get File Attributes (Size)
        let attributes = try fileManager.attributesOfItem(atPath: pathWithoutProtocol)
        if let fileSize = attributes[.size] as? UInt64 {
          params["size"] = fileSize
        }
      }
      
      resolve(params)
      
    } catch {
      reject("RN Uploader", error.localizedDescription, error)
    }
  }

  // MARK: - Upload Start
  @objc(startUpload:resolve:reject:)
  public func startUpload(
    _ options: [String: Any],
    resolve: @escaping RCTPromiseResolveBlock,
    reject: @escaping RCTPromiseRejectBlock
  ) {
    
    let customUploadId = options["customUploadId"] as? String
    let thisUploadId: String
    
    if let customId = customUploadId, !customId.isEmpty {
      thisUploadId = customId
    } else {
      thisUploadId = uploadIdQueue.sync {
        let currentId = self.uploadId
        self.uploadId += 1
        return "\(currentId)"
      }
    }
    
    guard let uploadUrl = options["url"] as? String,
          let requestUrl = URL(string: uploadUrl) else {
      reject("RN Uploader", "Request URL cannot be nil", nil)
      return
    }

    guard let method = options["method"] as? String else {
      reject("RN Uploader", "HTTP method cannot be nil", nil)
      return
    }

    var request = URLRequest(url: requestUrl)
    request.httpMethod = method
    
    // Add headers
    if let headers = options["headers"] as? [String: Any] {
      for (key, val) in headers {
        if let stringValue = val as? String {
          request.setValue(stringValue, forHTTPHeaderField: key)
        } else if let numericValue = val as? NSNumber {
          request.setValue(numericValue.stringValue, forHTTPHeaderField: key)
        }
      }
    }
    
    guard let path = options["path"] as? String else {
      reject("RN Uploader", "Path cannot be nil", nil)
      return
    }

    guard !path.isEmpty else {
      reject("RN Uploader", "Invalid file path provided", nil)
      return
    }

    var fileURI = path
    
    // Asset Library Handling
    if fileURI.hasPrefix("assets-library") {
      let group = DispatchGroup()
      group.enter()
      
      self.copyAssetToTempFile(fileURI) { tempFileUrl, error in
        defer { group.leave() }
        
        if let error = error {
          reject("RN Uploader", "Asset could not be copied to temp file.", error)
          return
        }
        
        if let tempFileUrl = tempFileUrl {
          fileURI = tempFileUrl
        }
      }
      
      group.wait()
    }
    
    // File Path Normalization
    var cleanPath = fileURI.replacingOccurrences(of: "file://", with: "")

    if let decodedPath = cleanPath.removingPercentEncoding {
      cleanPath = decodedPath
    }

    guard !cleanPath.isEmpty else {
      reject("RN Uploader", "File path is empty after normalization", nil)
      return
    }

    let fileURL = URL(fileURLWithPath: cleanPath)

    guard FileManager.default.fileExists(atPath: cleanPath) else {
      reject("RN Uploader", "File does not exist at path: \(cleanPath)", nil)
      return
    }
    
    let uploadType = options["type"] as? String ?? "raw"
    let session = self.getSession(appGroup: options["appGroup"] as? String)
    let uploadTask: URLSessionUploadTask

    if uploadType == "multipart" {
      let boundary = UUID().uuidString
      request.setValue("multipart/form-data; boundary=\(boundary)",
                       forHTTPHeaderField: "Content-Type")
      
      guard let parameters = options["parameters"] as? [String: String] else {
        reject("RN Uploader", "Parameters must be a dictionary", nil)
        return
      }
      
      let fieldName = options["fieldName"] as? String ?? "file"
      
      let httpBody = self.createMultipartBody(
        fileURL: fileURL,
        fieldName: fieldName,
        parameters: parameters,
        boundary: boundary
      )
      
      request.httpBody = httpBody
      uploadTask = session.uploadTask(withStreamedRequest: request)
    }
    else {
      if let parameters = options["parameters"] as? [String: String],
         parameters.count > 0 {
        reject("RN Uploader", "Parameters supported only in multipart type", nil)
        return
      }
      
      uploadTask = session.uploadTask(with: request, fromFile: fileURL)
    }
    
    uploadTask.taskDescription = thisUploadId
    uploadTask.resume()
    resolve(thisUploadId)
  }

  func urlSession(appGroup: String?) -> URLSession {
      if let session = uploadSession {
          return session
      }

      let config = URLSessionConfiguration.background(withIdentifier: BACKGROUND_SESSION_ID)
      if let group = appGroup, !group.isEmpty {
          config.sharedContainerIdentifier = group
      }

      let session = URLSession(configuration: config, delegate: self, delegateQueue: nil)
      uploadSession = session
      return session
  }

  private func createMultipartBody(fileURL: URL, fieldName: String, parameters: [String: String], boundary: String) -> Data {
      var body = Data()
      let lineBreak = "\r\n"

      // Add parameters
      for (key, value) in parameters {
          body.append("--\(boundary)\(lineBreak)".data(using: .utf8)!)
          body.append("Content-Disposition: form-data; name=\"\(key)\"\(lineBreak + lineBreak)".data(using: .utf8)!)
          body.append("\(value)\(lineBreak)".data(using: .utf8)!)
      }

      // Add file
      let filename = fileURL.lastPathComponent
      let mimeType = guessMIMEType(from: filename)
      if let fileData = try? Data(contentsOf: fileURL) {
          body.append("--\(boundary)\(lineBreak)".data(using: .utf8)!)
          body.append("Content-Disposition: form-data; name=\"\(fieldName)\"; filename=\"\(filename)\"\(lineBreak)".data(using: .utf8)!)
          body.append("Content-Type: \(mimeType)\(lineBreak + lineBreak)".data(using: .utf8)!)
          body.append(fileData)
          body.append(lineBreak.data(using: .utf8)!)
      }

      // Closing boundary
      body.append("--\(boundary)--\(lineBreak)".data(using: .utf8)!)

      return body
  }

  private func getSession(appGroup: String?) -> URLSession {
      if let session = uploadSession {
          return session
      }
      
      let config = URLSessionConfiguration.background(withIdentifier: BACKGROUND_SESSION_ID)
      if let group = appGroup, !group.isEmpty {
          config.sharedContainerIdentifier = group
      }
      config.sessionSendsLaunchEvents = true
      config.isDiscretionary = false
      
      let session = URLSession(configuration: config, delegate: self, delegateQueue: nil)
      uploadSession = session
      return session
  }
  
  private func copyAssetToTempFile(_ assetUrl: String, completionHandler: @escaping (String?, Error?) -> Void) {
    guard let url = URL(string: assetUrl) else {
      let error = NSError(
        domain: "RNUploader",
        code: 1,
        userInfo: [NSLocalizedDescriptionKey: "Invalid asset URL"]
      )
      completionHandler(nil, error)
      return
    }
    
    let localIdentifier = url.absoluteString
      .replacingOccurrences(of: "assets-library://asset/asset.", with: "")
      .components(separatedBy: "?id=")
      .last?
      .components(separatedBy: "&ext=")
      .first ?? ""
    
    let asset = PHAsset.fetchAssets(withLocalIdentifiers: [localIdentifier], options: nil).firstObject
    
    guard let asset = asset else {
      let error = NSError(
        domain: "RNUploader",
        code: 5,
        userInfo: [NSLocalizedDescriptionKey: "Asset could not be fetched. Are you missing permissions?"]
      )
      completionHandler(nil, error)
      return
    }
    
    guard let assetResource = PHAssetResource.assetResources(for: asset).first else {
      let error = NSError(
        domain: "RNUploader",
        code: 6,
        userInfo: [NSLocalizedDescriptionKey: "No asset resource available"]
      )
      completionHandler(nil, error)
      return
    }
    
    let pathToWrite = NSTemporaryDirectory() + UUID().uuidString
    let pathUrl = URL(fileURLWithPath: pathToWrite)
    let fileURI = pathUrl.absoluteString
    
    let options = PHAssetResourceRequestOptions()
    options.isNetworkAccessAllowed = true
    
    PHAssetResourceManager.default().writeData(
      for: assetResource,
      toFile: pathUrl,
      options: options
    ) { error in
      if let error = error {
        completionHandler(nil, error)
      } else {
        completionHandler(fileURI, nil)
      }
    }
  }

  private func guessMIMEType(from extensionName: String) -> String {
    if let type = UTType(filenameExtension: extensionName) {
      return type.preferredMIMEType ?? "application/octet-stream"
    }
    return "application/octet-stream"
  }
  
  // MARK: - Cancel Upload
  @objc(cancelUpload:resolve:reject:)
  public func cancelUpload(
    _ cancelUploadId: String,
    resolve: @escaping RCTPromiseResolveBlock,
    reject: @escaping RCTPromiseRejectBlock
  ) {
    
    guard let session = uploadSession else {
      reject("RN Uploader", "No active upload session", nil)
      return
    }
    
    session.getAllTasks { tasks in
      // var taskFound = false
      for task in tasks {
        if task.taskDescription == cancelUploadId {
          // taskFound = true
          task.cancel()
          break
        }
      }
      resolve(true)
    }
  }
  
  // Event Callback for Bridge
  @objc public var eventCallback: ((String, [String: Any]) -> Void)?

  private func sendEvent(name: String, body: [String: Any]) {
      eventCallback?(name, body)
  }

  // MARK: - URLSessionTaskDelegate
  public func urlSession(_ session: URLSession, task: URLSessionTask, didCompleteWithError error: Error?) {
      guard let uploadId = task.taskDescription else { return }
      
      if let error = error {
          sendEvent(name: "error", body: ["id": uploadId, "error": error.localizedDescription])
      } else {
          if let response = task.response as? HTTPURLResponse {
             let code = response.statusCode
             if code >= 200 && code < 300 {
                 sendEvent(name: "completed", body: ["id": uploadId, "responseCode": code])
             } else {
                 sendEvent(name: "error", body: ["id": uploadId, "error": "Server returned status \(code)", "responseCode": code])
             }
          } else {
             sendEvent(name: "completed", body: ["id": uploadId, "responseCode": 200])
          }
      }
  }

  public func urlSession(_ session: URLSession, task: URLSessionTask, didSendBodyData bytesSent: Int64, totalBytesSent: Int64, totalBytesExpectedToSend: Int64) {
      guard let uploadId = task.taskDescription else { return }
      
      let progress = Double(totalBytesSent) * 100.0 / Double(totalBytesExpectedToSend)
      
      sendEvent(name: "progress", body: [
          "id": uploadId,
          "progress": progress,
          "uploadedBytes": totalBytesSent,
          "totalBytes": totalBytesExpectedToSend
      ])
  }
  
  public func urlSessionDidFinishEvents(forBackgroundURLSession session: URLSession) {
      // Background session finished events
  }
  
}

