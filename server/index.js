const express = require('express');
const multer = require('multer');
const cors = require('cors');
const fs = require('fs');
const path = require('path');

const app = express();
const port = process.env.PORT || 3001;

// Ensure uploads directory exists
const uploadDir = path.join(__dirname, 'uploads');
if (!fs.existsSync(uploadDir)) {
    fs.mkdirSync(uploadDir);
}

// Configure multer for file storage
const storage = multer.diskStorage({
    destination: function (req, file, cb) {
        cb(null, uploadDir);
    },
    filename: function (req, file, cb) {
        const uniqueSuffix = Date.now() + '-' + Math.round(Math.random() * 1e9);
        cb(null, file.fieldname + '-' + uniqueSuffix + path.extname(file.originalname));
    },
});

const upload = multer({
    storage: storage,
    limits: { fileSize: 500 * 1024 * 1024 } // 500MB limit
});

app.use(cors());
app.use(express.json({ limit: '500mb' }));
app.use(express.urlencoded({ extended: true, limit: '500mb' }));

// Middleware to log requests
app.use((req, res, next) => {
    console.log('\n' + '='.repeat(80));
    console.log(`[${new Date().toISOString()}] ${req.method} ${req.url}`);
    console.log('Headers:', JSON.stringify(req.headers, null, 2));
    next();
});

// Multipart upload endpoint
app.post('/upload', upload.single('file'), (req, res) => {
    console.log('📦 MULTIPART UPLOAD');

    if (!req.file) {
        console.error('❌ No file received');
        return res.status(400).json({
            success: false,
            error: 'No file uploaded.'
        });
    }

    console.log('✅ File received:');
    console.log('  - Filename:', req.file.originalname);
    console.log('  - Size:', (req.file.size / 1024).toFixed(2), 'KB');
    console.log('  - Mimetype:', req.file.mimetype);
    console.log('  - Saved as:', req.file.filename);

    if (req.body && Object.keys(req.body).length > 0) {
        console.log('📝 Form parameters:', req.body);
    }

    res.status(200).json({
        success: true,
        message: 'File uploaded successfully',
        uploadId: `upload-${Date.now()}`,
        file: {
            originalName: req.file.originalname,
            size: req.file.size,
            mimetype: req.file.mimetype,
            savedAs: req.file.filename
        },
        parameters: req.body
    });
});

// Throttled upload endpoint (Simulate Network Speed)
app.post('/upload-throttle', (req, res) => {
    console.log('🐌 STREAM THROTTLED UPLOAD (Raw Binary)');
    const filename = `throttled-${Date.now()}.bin`;
    const filepath = path.join(uploadDir, filename);
    const writeStream = fs.createWriteStream(filepath);

    let receivedBytes = 0;
    const totalBytes = parseInt(req.headers['content-length'] || '0');

    // Bypass express body parsers by listening to data directly
    // Note: express.raw/json middleware above might have already consumed it if content-type matches.
    // Ensure client sends a content-type NOT matched by above middleware or use a mismatched type.
    // However, since express.json/urlencoded are global, they might interfere if content-type implies text/json.
    // But for "application/octet-stream", they usually skip.

    req.on('data', async (chunk) => {
        // Pause incoming stream immediately to simulate backpressure
        req.pause();

        receivedBytes += chunk.length;
        const progress = totalBytes ? Math.round((receivedBytes / totalBytes) * 100) : 0;

        // Log less frequently to avoid console spam
        if (Math.random() < 0.05) {
            process.stdout.write(`\r⏳ Receiving... ${progress}% (${(receivedBytes / 1024 / 1024).toFixed(2)} MB)`);
        }

        writeStream.write(chunk, async () => {
            // Artificial Delay: 50ms per chunk. 
            // If chunk is 65KB (typical high watermark), 50ms delay => ~1.3MB/s max speed.
            // Increase delay for slower speed.
            await new Promise(r => setTimeout(r, 100));
            req.resume();
        });
    });

    req.on('end', () => {
        console.log('\n✅ Upload complete');
        writeStream.end();
        res.status(200).json({
            success: true,
            message: 'Throttled upload done',
            file: { filename, size: receivedBytes }
        });
    });

    req.on('error', (err) => {
        console.error('Stream error:', err);
        writeStream.end();
        res.status(500).end();
    });
});

// Raw body upload endpoint (for binary uploads)
app.post('/upload-raw', express.raw({ type: '*/*', limit: '500mb' }), (req, res) => {
    console.log('📦 RAW BINARY UPLOAD');

    const contentType = req.headers['content-type'] || 'application/octet-stream';
    const fileExtension = getExtensionFromMimeType(contentType);
    const filename = `raw-${Date.now()}${fileExtension}`;
    const filepath = path.join(uploadDir, filename);

    console.log('  - Content-Type:', contentType);
    console.log('  - Size:', (req.body.length / 1024).toFixed(2), 'KB');

    fs.writeFile(filepath, req.body, (err) => {
        if (err) {
            console.error('❌ Failed to write file:', err);
            return res.status(500).json({
                success: false,
                error: 'Failed to save file'
            });
        }

        console.log('✅ Raw file saved:', filename);

        res.status(200).json({
            success: true,
            message: 'Raw file uploaded successfully',
            uploadId: `upload-${Date.now()}`,
            file: {
                filename,
                size: req.body.length,
                contentType
            }
        });
    });
});

// Slow upload endpoint (for testing progress)
app.post('/upload-slow', upload.single('file'), async (req, res) => {
    console.log('🐌 SLOW UPLOAD (simulating network delay)');

    if (!req.file) {
        console.error('❌ Error: No file received in slow upload. Header Content-Type:', req.headers['content-type']);
        return res.status(400).json({
            success: false,
            error: 'No file uploaded. ensure you are sending a multipart request.'
        });
    }

    // Simulate slow processing (10s)
    console.log('⏳ Processing... (file already uploaded, simulating backend work)');
    await new Promise(resolve => setTimeout(resolve, 10000));

    console.log('✅ Slow processing complete, sending response');

    res.status(200).json({
        success: true,
        message: 'Slow upload completed',
        file: req.file
    });

    // Log when response is fully sent to client
    res.on('finish', () => {
        console.log('🏁 Response fully sent to client');
    });
});

// Error simulation endpoint
app.post('/upload-error', (req, res) => {
    console.log('💥 ERROR SIMULATION');
    res.status(500).json({
        success: false,
        error: 'Simulated server error'
    });
});

// List uploaded files
app.get('/files', (req, res) => {
    fs.readdir(uploadDir, (err, files) => {
        if (err) {
            return res.status(500).json({ error: 'Failed to read directory' });
        }

        const fileDetails = files.map(filename => {
            const filepath = path.join(uploadDir, filename);
            const stats = fs.statSync(filepath);
            return {
                filename,
                size: stats.size,
                created: stats.birthtime
            };
        });

        res.json({ files: fileDetails });
    });
});

// Home page
app.get('/', (req, res) => {
    res.send(`
        <h1>Background Upload Test Server</h1>
        <h2>Available Endpoints:</h2>
        <ul>
            <li><strong>POST /upload</strong> - Multipart upload</li>
            <li><strong>POST /upload-raw</strong> - Binary/raw upload</li>
            <li><strong>POST /upload-slow</strong> - Slow upload (3s delay)</li>
            <li><strong>POST /upload-error</strong> - Simulated error</li>
            <li><strong>GET /files</strong> - List uploaded files</li>
        </ul>
        <p>Server is running on port ${port}</p>
    `);
});

// Helper function to get file extension from MIME type
function getExtensionFromMimeType(mimeType) {
    const mimeMap = {
        'video/mp4': '.mp4',
        'video/quicktime': '.mov',
        'image/jpeg': '.jpg',
        'image/png': '.png',
        'application/pdf': '.pdf',
        'application/zip': '.zip',
        'text/plain': '.txt'
    };
    return mimeMap[mimeType] || '.bin';
}

app.listen(port, '0.0.0.0', () => {
    console.log('\n' + '='.repeat(80));
    console.log('🚀 Background Upload Test Server');
    console.log('='.repeat(80));
    console.log(`Server running at:`);
    console.log(`  - Local:   http://localhost:${port}`);
    console.log(`  - Network: http://0.0.0.0:${port}`);
    console.log('\nAvailable endpoints:');
    console.log('  POST /upload        - Multipart upload');
    console.log('  POST /upload-raw    - Binary/raw upload');
    console.log('  POST /upload-slow   - Slow upload (testing)');
    console.log('  POST /upload-error  - Error simulation');
    console.log('  GET  /files         - List files');
    console.log('='.repeat(80) + '\n');
});