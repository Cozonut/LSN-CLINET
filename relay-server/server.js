// Passes messages between players who use the same team code. Nothing is stored.
const { WebSocketServer, WebSocket } = require('ws');
const server = new WebSocketServer({ port: process.env.PORT || 8080, maxPayload: 512 });
server.on('connection', socket => {
  socket.on('message', data => {
    const text = data.toString();
    if (!socket.room) {                       // first message: J<tab>code
      const [type, code] = text.split('\t');
      if (type === 'J' && code && code.length >= 8) socket.room = code;
      return;
    }
    for (const other of server.clients) {
      if (other !== socket && other.room === socket.room && other.readyState === WebSocket.OPEN) other.send(text);
    }
  });
});
