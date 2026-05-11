const fs = require('fs');
const path = require('path');
const filePath = path.join(process.env.TEMP || '.', 'test-upload.txt');
fs.writeFileSync(filePath, 'hello xfyun upload test', 'utf8');
const formData = new (require('form-data'))();
formData.append('file', fs.createReadStream(filePath));
const https = require('http');
const fetch = require('node-fetch');
fetch('http://localhost:8080/api/spark/knowledge/upload', { method: 'POST', body: formData, headers: formData.getHeaders() })
  .then(async res => {
    console.log('status', res.status);
    console.log('body', await res.text());
  })
  .catch(err => {
    console.error('error', err);
  });
