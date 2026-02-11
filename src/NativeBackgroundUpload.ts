import type { CodegenTypes } from 'react-native';
import { TurboModuleRegistry, type TurboModule } from 'react-native';
// import type { EventEmitter } from 'react-native/Libraries/Types/CodegenTypes';

export type NotificationArgs = {
  enabled: boolean;
};

export type StartUploadArgs = {
  url: string;
  path: string;
  method?: 'PUT' | 'POST';
  type?: 'raw' | 'multipart';
  field?: string;
  customUploadId?: string;
  parameters?: { [key: string]: string };
  headers?: { [key: string]: string };
  notification?: NotificationArgs;
};

export type FileInfo = {
  exists: boolean;
  size?: number;
  name?: string;
  extension?: string;
  mimeType?: string;
};

export interface UploadProgressEvent {
  uploadId: string;
  progress: number;
  uploadedBytes: string;
  totalBytes: string;
}

export interface UploadCompletedEvent {
  id: string;
  responseCode: number;
  responseBody: string;
}

export interface UploadErrorEvent {
  id: string;
  error: string;
  errorCode?: string;
}

export interface UploadCancelledEvent {
  id: string;
}

export interface Spec extends TurboModule {
  /** Starts background upload, returns uploadId */
  startUpload(options: StartUploadArgs): Promise<string>;

  /** Cancels an active upload */
  cancelUpload(uploadId: string): Promise<boolean>;

  /** Reads file metadata */
  getFileInfo(path: string): Promise<FileInfo>;

  /** Required for NativeEventEmitter (iOS will crash without these) */
  addListener(eventName: string): void;
  removeListeners(count: number): void;

  // NEW ARCHITECTURE WAY:
  // Codegen will create 'emitOnProgress' in your native base class
  readonly onProgress: CodegenTypes.EventEmitter<UploadProgressEvent>;
  // ✅ ALL events must use EventEmitter syntax:
  //  readonly onProgress: CodegenTypes.EventEmitter<UploadProgressEvent>;
  readonly onCompleted: CodegenTypes.EventEmitter<UploadCompletedEvent>;
  readonly onError: CodegenTypes.EventEmitter<UploadErrorEvent>;
  readonly onCancelled: CodegenTypes.EventEmitter<UploadCancelledEvent>;
}

export default TurboModuleRegistry.getEnforcing<Spec>('BackgroundUpload');
