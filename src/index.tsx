import BackgroundUpload from './NativeBackgroundUpload';

export type UploadEvent = 'progress' | 'error' | 'completed' | 'cancelled';

/**
 * Start a background upload
 */
export function startUpload(
  options: Parameters<typeof BackgroundUpload.startUpload>[0]
) {
  return BackgroundUpload.startUpload(options);
}

/**
 * Cancel an upload by ID
 */
export function cancelUpload(uploadId: string) {
  if (typeof uploadId !== 'string') {
    return Promise.reject(new Error('Upload ID must be a string'));
  }
  return BackgroundUpload.cancelUpload(uploadId);
}

/**
 * Get file metadata
 */
export function getFileInfo(path: string) {
  return BackgroundUpload.getFileInfo(path);
}

/**
 * Event Emitters for New Architecture
 */
export const onProgress = BackgroundUpload.onProgress;
export const onCompleted = BackgroundUpload.onCompleted;
export const onError = BackgroundUpload.onError;
export const onCancelled = BackgroundUpload.onCancelled;
