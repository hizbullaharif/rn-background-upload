import { useState, useEffect, useCallback } from 'react';
import {
  View,
  Text,
  StyleSheet,
  Pressable,
  Alert,
  Platform,
  ScrollView,
  SafeAreaView,
  ActivityIndicator,
  PermissionsAndroid,
} from 'react-native';
import {
  startUpload,
  cancelUpload,
  onProgress,
  onCompleted,
  onError,
  onCancelled,
} from 'rn-background-upload';
import RNFS from 'react-native-fs';
import NativeBackgroundUpload from '../../src/NativeBackgroundUpload';

// Helper to determine server URL based on platform
const SERVER_PORT = 3001; // Ensure this matches server/index.js
const SERVER_HOST = Platform.OS === 'android' ? '10.0.2.2' : 'localhost';
const BASE_URL = `http://${SERVER_HOST}:${SERVER_PORT}`;

export default function App() {
  const [fileUri, setFileUri] = useState<string | null>(null);
  const [uploadId, setUploadId] = useState<string | null>(null);
  const [status, setStatus] = useState('Idle');
  const [logs, setLogs] = useState<string[]>([]);
  const [isCreatingFile, setIsCreatingFile] = useState(false);

  const addLog = (msg: string) => {
    console.log(msg);
    setLogs((prev) => [`[${new Date().toLocaleTimeString()}] ${msg}`, ...prev]);
  };

  /**
   * Request notification permission for Android 13+ (API 33+)
   * This is required to show upload progress notifications
   */

  const requestNotificationPermission = async () => {
    // Only needed for Android 13+ (API level 33+)
    if (Platform.OS === 'android' && Platform.Version >= 33) {
      try {
        const granted = await PermissionsAndroid.request(
          PermissionsAndroid.PERMISSIONS.POST_NOTIFICATIONS,
          {
            title: 'Notification Permission',
            message:
              'This app needs notification permission to show upload progress',
            buttonNeutral: 'Ask Me Later',
            buttonNegative: 'Cancel',
            buttonPositive: 'OK',
          }
        );

        if (granted === PermissionsAndroid.RESULTS.GRANTED) {
          addLog('✅ Notification permission granted');
          return true;
        } else {
          addLog(
            '⚠️ Notification permission denied - uploads will work but no notifications will show'
          );
          Alert.alert(
            'Permission Denied',
            "Notifications are disabled. Uploads will work but you won't see progress notifications.",
            [{ text: 'OK' }]
          );
          return false;
        }
      } catch (err: any) {
        addLog(`❌ Permission error: ${err.message}`);
        return false;
      }
    }

    // iOS or older Android - permission not needed
    return true;
  };

  const createDummyFile = async () => {
    try {
      setIsCreatingFile(true);
      const path = `${RNFS.CachesDirectoryPath}/test_upload_${Date.now()}.txt`;
      await RNFS.writeFile(
        path,
        'This is a small dummy text file content for testing upload.',
        'utf8'
      );
      setFileUri(path);
      addLog(`Small dummy file created at: ${path}`);
    } catch (err: any) {
      addLog(`Error creating file: ${err.message}`);
    } finally {
      setIsCreatingFile(false);
    }
  };

  const createLargeDummyFile = useCallback(async () => {
    try {
      setIsCreatingFile(true);
      const path = `
      ${RNFS.CachesDirectoryPath}/test_large_upload_${Date.now()}.txt
      `;
      addLog('Starting creation of ~200MB file...');

      const chunkSize = 1024 * 1024; // 1MB
      const chunk = 'a'.repeat(chunkSize);

      // Write first chunk
      await RNFS.writeFile(path, chunk, 'utf8');

      // Append remaining 199 chunks
      for (let i = 1; i < 100; i++) {
        await RNFS.appendFile(path, chunk, 'utf8');
        if (i % 20 === 0) addLog(`Progress: ${i}/200 MB generated`);
      }

      setFileUri(path);
      addLog(`✅ Large dummy file (~200MB) created at: ${path}`);
    } catch (err: any) {
      addLog(`Error creating large file: ${err.message}`);
    } finally {
      setIsCreatingFile(false);
    }
  }, []);

  useEffect(() => {
    const initialize = async () => {
      // Request notification permission first
      await requestNotificationPermission();

      // Then create the test file
      createLargeDummyFile();
    };

    initialize();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const cleanLogs = () => setLogs([]);

  const handleUpload = async (
    endpoint: string,
    type: 'multipart' | 'raw' = 'multipart'
  ) => {
    if (!fileUri) {
      Alert.alert('No file', 'Please create a dummy file first.');
      return;
    }

    try {
      setStatus(`Starting ${type} upload to ${endpoint}...`);

      // IMPORTANT: Native background upload library does NOT support file:// scheme
      // It only accepts:
      // - Absolute paths: /data/user/0/...
      // - Content URIs: content://...
      let uploadPath = fileUri;

      // Remove file:// prefix if it exists
      if (uploadPath.startsWith('file://')) {
        uploadPath = uploadPath.replace('file://', '');
        addLog(`Stripped file:// prefix from path`);
      }

      const options: any = {
        url: `${BASE_URL}${endpoint}`,
        path: uploadPath, // Use absolute path WITHOUT file://
        method: 'POST',
        type: type,
        // For multipart, "field" is required
        field: 'file',
        headers: {
          // Add any custom headers here
          'x-client': 'react-native-background-upload-example',
        },
        notification: {
          enabled: true,
        },
      };

      addLog(`Starting upload: ${JSON.stringify(options, null, 2)}`);

      const id = await startUpload(options);
      setUploadId(id);
      addLog(`✅ Upload started with ID: ${id}`);
      addLog(`📱 Check your notification drawer for upload progress`);

      // Subscribe to events
      const pSubscription = onProgress((data: any) => {
        if (data.id === id) {
          const percent = Math.round(data.progress);
          setStatus(`Uploading... ${percent}%`);
          addLog(`Progress: ${percent}%`);
        }
      });

      const cSubscription = onCompleted((data: any) => {
        if (data.id === id) {
          setStatus('Completed! ✅');
          addLog(`✅ Upload completed! Response: ${data.responseCode}`);
          pSubscription.remove();
          cSubscription.remove();
          eSubscription.remove();
          canSubscription.remove();
        }
      });

      const eSubscription = onError((data: any) => {
        if (data.id === id) {
          setStatus(`Error: ${data.error}`);
          addLog(`❌ Upload error: ${data.error}`);
          Alert.alert('Upload Error', data.error || 'Unknown error occurred');
          setUploadId(null);
          pSubscription.remove();
          cSubscription.remove();
          eSubscription.remove();
          canSubscription.remove();
        }
      });

      // Listen for cancelled events
      const canSubscription = onCancelled((data: any) => {
        if (data.id === id) {
          setStatus('Cancelled ⊗');
          addLog(`⊗ Upload cancelled: ${data.id}`);
          setUploadId(null);
          pSubscription.remove();
          cSubscription.remove();
          eSubscription.remove();
          canSubscription.remove();
        }
      });
    } catch (err: any) {
      setStatus('Error');
      addLog(`❌ Upload failed to start: ${err.message}`);
      Alert.alert('Error', err.message);
    }
  };

  const handleJsUpload = async (endpoint: string = '/upload') => {
    if (!fileUri) {
      Alert.alert('No file', 'Please create a dummy file first.');
      return;
    }

    try {
      setStatus(`Starting JS Upload to ${endpoint}...`);
      addLog(`🚀 Starting JS Upload to ${endpoint}...`);

      const formData = new FormData();

      // For JavaScript FormData/XMLHttpRequest, we DO need file:// on Android
      // This is different from the native upload library
      let jsUploadPath = fileUri;
      if (Platform.OS === 'android' && !fileUri.startsWith('file://')) {
        jsUploadPath = 'file://' + fileUri;
      }

      const file = {
        uri: jsUploadPath, // FormData needs file:// prefix on Android
        type: 'application/octet-stream',
        name: 'js_upload_test.bin',
      };

      formData.append('file', file as any);

      const xhr = new XMLHttpRequest();
      xhr.open('POST', `${BASE_URL}${endpoint}`);

      xhr.upload.onprogress = (event) => {
        if (event.lengthComputable) {
          const percent = Math.round((event.loaded / event.total) * 100);
          setStatus(`JS Uploading... ${percent}%`);
          if (percent % 10 === 0) addLog(`JS Progress: ${percent}%`);
        }
      };

      xhr.onload = () => {
        if (xhr.status >= 200 && xhr.status < 300) {
          setStatus('JS Upload Completed! ✅');
          addLog(`✅ JS Upload finished. Status: ${xhr.status}`);
        } else {
          setStatus('JS Upload Failed ❌');
          addLog(`❌ JS Upload failed. Status: ${xhr.status}`);
        }
      };

      xhr.onerror = (e) => {
        setStatus('JS Upload Error ❌');
        addLog(`❌ JS Upload network error: ${e}`);
      };

      xhr.send(formData);
    } catch (err: any) {
      setStatus('JS Error');
      addLog(`❌ JS Upload Exception: ${err.message}`);
    }
  };

  useEffect(() => {
    // 1. Subscribe to the event
    const subscription = NativeBackgroundUpload.onProgress((event) => {
      // 2. Handle the event (e.g., show an alert)
      // Alert.alert('event.progress in use Effect', `Key: ${event.progress}`);
      console.log(
        'event.progress in use Effect',
        event.progress,
        event.totalBytes
      );
    });

    // 3. Clean up the subscription when the component unmounts
    return () => {
      subscription.remove();
    };
  }, []);

  return (
    <SafeAreaView style={styles.container}>
      <View style={styles.header}>
        <Text style={styles.title}>Upload Tester {uploadId}</Text>
        <Text style={styles.subtitle}>Server: {BASE_URL}</Text>
        <Text style={styles.status}>Status: {status}</Text>
      </View>

      <ScrollView style={styles.content}>
        {/* File Setup Section */}
        <View style={styles.section}>
          <Text style={styles.sectionTitle}>1. File Setup</Text>
          <View style={styles.row}>
            <Text style={styles.label}>File:</Text>
            <Text style={styles.value} numberOfLines={1}>
              {fileUri ? fileUri : 'None'}
            </Text>
          </View>
          <View style={styles.buttonRow}>
            <Pressable
              style={styles.smallFileButton}
              onPress={createDummyFile}
              disabled={isCreatingFile}
            >
              {isCreatingFile ? (
                <ActivityIndicator color="#333" />
              ) : (
                <Text style={styles.buttonTextSecondary}>Small File</Text>
              )}
            </Pressable>
            <Pressable
              style={styles.largeFileButton}
              onPress={createLargeDummyFile}
              disabled={isCreatingFile}
            >
              {isCreatingFile ? (
                <ActivityIndicator color="#333" />
              ) : (
                <Text style={styles.buttonTextSecondary}>200MB File</Text>
              )}
            </Pressable>
          </View>
        </View>

        {/* Native Upload Tests Section */}
        <View style={styles.section}>
          <Text style={styles.sectionTitle}>
            2. Upload Tests (Native Background)
          </Text>

          <Pressable
            style={styles.button}
            onPress={() => handleUpload('/upload', 'multipart')}
          >
            <Text style={styles.buttonText}>Multipart Upload</Text>
            <Text style={styles.buttonSubText}>POST /upload</Text>
          </Pressable>

          <Pressable
            style={styles.button}
            onPress={() => handleUpload('/upload-raw', 'raw')}
          >
            <Text style={styles.buttonText}>Raw Binary Upload</Text>
            <Text style={styles.buttonSubText}>POST /upload-raw</Text>
          </Pressable>

          <Pressable
            style={styles.button}
            onPress={() => handleUpload('/upload-throttle', 'raw')}
          >
            <Text style={styles.buttonText}>
              Throttled Upload (Slow Stream)
            </Text>
            <Text style={styles.buttonSubText}>
              POST /upload-throttle (Raw)
            </Text>
          </Pressable>

          <Pressable
            style={styles.warningButton}
            onPress={() => handleUpload('/upload-slow', 'multipart')}
          >
            <Text style={styles.buttonText}>Slow Upload (3s delay)</Text>
            <Text style={styles.buttonSubText}>POST /upload-slow</Text>
          </Pressable>

          <Pressable
            style={styles.dangerButton}
            onPress={() => handleUpload('/upload-error')}
          >
            <Text style={styles.buttonText}>Force Error</Text>
            <Text style={styles.buttonSubText}>POST /upload-error</Text>
          </Pressable>

          {/* Cancel Upload Button */}
          {uploadId && (
            <Pressable
              style={styles.cancelButton}
              onPress={async () => {
                if (!uploadId) {
                  Alert.alert('No upload', 'No active upload to cancel');
                  return;
                }
                try {
                  addLog(`🛑 Cancelling upload: ${uploadId}`);
                  const result = await cancelUpload(uploadId);
                  addLog(`Cancel result: ${result}`);
                } catch (err: any) {
                  addLog(`❌ Cancel error: ${err.message}`);
                }
              }}
            >
              <Text style={styles.buttonText}>🛑 Cancel Current Upload</Text>
              <Text style={styles.buttonSubText}>ID: {uploadId}</Text>
            </Pressable>
          )}
        </View>

        {/* JS Upload Section */}
        <View style={styles.section}>
          <Text style={styles.sectionTitle}>
            3. JS Upload (Foreground Only)
          </Text>

          <Pressable
            style={styles.secondaryButton}
            onPress={() => handleJsUpload('/upload')}
          >
            <Text style={styles.buttonTextSecondary}>JS Fetch Upload</Text>
            <Text style={styles.jsButtonSubText}>Standard XMLHttpRequest</Text>
          </Pressable>

          <Pressable
            style={styles.secondaryButton}
            onPress={() => handleJsUpload('/upload-throttle')}
          >
            <Text style={styles.buttonTextSecondary}>JS Throttled Upload</Text>
            <Text style={styles.jsButtonSubText}>Slow JS Stream</Text>
          </Pressable>
        </View>

        {/* Logs Section */}
        <View style={styles.section}>
          <View style={styles.logHeader}>
            <Text style={styles.sectionTitle}>Logs</Text>
            <Pressable onPress={cleanLogs}>
              <Text style={styles.clearText}>Clear</Text>
            </Pressable>
          </View>

          <ScrollView style={styles.logsContainer}>
            {logs.length === 0 ? (
              <Text style={styles.emptyLogText}>No logs yet.</Text>
            ) : (
              logs.map((log, index) => (
                <Text key={index} style={styles.logText}>
                  {log}
                </Text>
              ))
            )}
          </ScrollView>
        </View>
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#f5f5f5',
  },
  header: {
    padding: 20,
    backgroundColor: '#fff',
    borderBottomWidth: 1,
    borderBottomColor: '#ddd',
  },
  title: {
    fontSize: 24,
    fontWeight: 'bold',
    color: '#333',
  },
  subtitle: {
    fontSize: 14,
    color: '#666',
    marginTop: 4,
  },
  status: {
    fontSize: 14,
    color: '#007AFF',
    marginTop: 8,
    fontWeight: '600',
  },
  content: {
    flex: 1,
    padding: 16,
  },
  section: {
    backgroundColor: '#fff',
    borderRadius: 8,
    padding: 16,
    marginBottom: 16,
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 1 },
    shadowOpacity: 0.1,
    shadowRadius: 2,
    elevation: 2,
  },
  sectionTitle: {
    fontSize: 16,
    fontWeight: '600',
    marginBottom: 12,
    color: '#333',
  },
  row: {
    flexDirection: 'row',
    alignItems: 'center',
    marginBottom: 12,
  },
  label: {
    fontWeight: '500',
    width: 60,
    color: '#555',
  },
  value: {
    flex: 1,
    color: '#333',
    fontSize: 12,
  },
  buttonRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    marginBottom: 10,
  },
  smallFileButton: {
    backgroundColor: '#e1e1e1',
    padding: 14,
    borderRadius: 8,
    alignItems: 'center',
    marginBottom: 10,
    flex: 1,
    marginRight: 8,
  },
  largeFileButton: {
    backgroundColor: '#e1e1e1',
    padding: 14,
    borderRadius: 8,
    alignItems: 'center',
    marginBottom: 10,
    flex: 1,
    marginLeft: 8,
  },
  button: {
    backgroundColor: '#007AFF',
    padding: 14,
    borderRadius: 8,
    alignItems: 'center',
    marginBottom: 10,
  },
  buttonText: {
    color: '#fff',
    fontSize: 16,
    fontWeight: '600',
  },
  buttonSubText: {
    color: 'rgba(255,255,255,0.8)',
    fontSize: 12,
  },
  secondaryButton: {
    backgroundColor: '#e1e1e1',
    padding: 14,
    borderRadius: 8,
    alignItems: 'center',
    marginBottom: 10,
  },
  buttonTextSecondary: {
    color: '#333',
    fontWeight: '600',
  },
  jsButtonSubText: {
    color: '#666',
    fontSize: 12,
  },
  warningButton: {
    backgroundColor: '#FF9500',
    padding: 14,
    borderRadius: 8,
    alignItems: 'center',
    marginBottom: 10,
  },
  dangerButton: {
    backgroundColor: '#FF3B30',
    padding: 14,
    borderRadius: 8,
    alignItems: 'center',
    marginBottom: 10,
  },
  cancelButton: {
    backgroundColor: '#8E44AD',
    padding: 14,
    borderRadius: 8,
    alignItems: 'center',
    marginBottom: 10,
    borderWidth: 2,
    borderColor: '#5B2C6F',
  },
  logHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 8,
  },
  clearText: {
    color: '#007AFF',
    fontSize: 14,
  },
  logsContainer: {
    backgroundColor: '#1e1e1e',
    padding: 10,
    borderRadius: 6,
    minHeight: 150,
    maxHeight: 300,
  },
  logText: {
    color: '#00FF00',
    fontFamily: Platform.OS === 'ios' ? 'Menlo' : 'monospace',
    fontSize: 11,
    marginBottom: 4,
  },
  emptyLogText: {
    color: '#666',
    fontFamily: Platform.OS === 'ios' ? 'Menlo' : 'monospace',
    fontSize: 11,
    marginBottom: 4,
  },
});
