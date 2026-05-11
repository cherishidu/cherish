import base64
import hashlib
import hmac
import urllib.parse
import datetime
import email.utils

host = 'iat-api.xfyun.cn'
path = '/v2/iat'
date = email.utils.format_datetime(datetime.datetime.now(datetime.timezone.utc), usegmt=True)
apiKey = '1c29ae4de7fda5d1934d284cb8119a9d'
apiSecret = 'ZWZkMjI0OGZhOTI0OWRjOGQ4ZDZkZGEy'
signatureOrigin = f'host: {host}\ndate: {date}\nGET {path} HTTP/1.1'
signatureSha = base64.b64encode(hmac.new(apiSecret.encode('utf-8'), signatureOrigin.encode('utf-8'), hashlib.sha256).digest()).decode('utf-8')
authorizationOrigin = f'api_key="{apiKey}", algorithm="hmac-sha256", headers="host date request-line", signature="{signatureSha}"'
authorization = base64.b64encode(authorizationOrigin.encode('utf-8')).decode('utf-8')
url = f'wss://{host}{path}?authorization={urllib.parse.quote(authorization)}&date={urllib.parse.quote(date)}&host={urllib.parse.quote(host)}'
print('url:', url)
try:
    import websocket
    ws = websocket.WebSocket()
    ws.connect(url)
    print('connected')
    ws.close()
except Exception as err:
    print('connect failed:', err)
