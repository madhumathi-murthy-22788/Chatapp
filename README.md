# ChatApp – WebSocket-based Chat Application

A lightweight Java EE chat application that uses the **WebSocket API** (`javax.websocket`) on the server and the **browser WebSocket API** on the client to enable real-time, bidirectional messaging without polling.

---

## How the WebSocket Connection Works

### 1. Login and page load (`login.jsp` → `chat.jsp`)

1. The user opens `login.jsp` and submits a username.
2. The browser is redirected to `chat.jsp?username=<name>`.
3. `chat.jsp` renders the chat UI and immediately executes the JavaScript that opens a WebSocket connection.

---

### 2. The WebSocket handshake (HTTP Upgrade)

```
Browser                              Server (ChatServer.java)
  |                                        |
  |  GET /WebProj/chat/alice               |
  |  Upgrade: websocket                    |
  |  Connection: Upgrade        ---------> |
  |                                        |  @OnOpen fires
  |  101 Switching Protocols    <--------- |  session stored in sessionsList
  |                                        |
  |<====== persistent TCP connection =====>|
```

The browser calls:
```js
let ws = new WebSocket("ws://localhost:8080/WebProj/chat/" + username);
```

This triggers a standard HTTP `GET` request with headers that ask the server to *upgrade* the connection to the WebSocket protocol (RFC 6455).  Once the server confirms with `101 Switching Protocols`, the connection is **upgraded to a persistent, full-duplex TCP channel** – no further HTTP overhead.

On the server, `@OnOpen` fires:
```java
@OnOpen
public void onOpen(Session session, @PathParam("username") String username) {
    sessionsList.add(new SessionInfo(username, session));
}
```
The `Session` object (representing the TCP connection) and the username extracted from the URL are stored together in a shared list.

---

### 3. Sending a message (`ws.send`)

```
Browser (alice)                      Server                    Browser (bob)
  |                                    |                           |
  | ws.send("bob|Hello!")  ----------> |                           |
  |                                    | @OnMessage fires          |
  |                                    | lookup bob's session      |
  |                                    | sendText("alice: Hello!") |
  |                                    | --------------------------> |
  |                                    |                  ws.onmessage fires
```

The client sends a text frame in the format `receiver|text`:
```js
ws.send(r + "|" + m);   // e.g. "bob|Hello!"
```

The server's `@OnMessage` handler:
1. Identifies the sender by looking up the session in `sessionsList`.
2. Splits the frame into the recipient's username and the message body.
3. Finds the recipient's open session and calls `sendText(...)` on it, delivering the message **only to that user** (not broadcast).

```java
@OnMessage
public void onMessage(String message, Session session) throws IOException {
    String senderUsername = getUsernameFromSession(session);
    String[] parts = message.split("\\|", 2);
    String receiver = parts[0];
    String text     = parts[1];

    for (SessionInfo info : sessionsList) {
        if (info.username.equals(receiver)) {
            info.session.getBasicRemote().sendText(senderUsername + ": " + text);
        }
    }
}
```

---

### 4. Receiving a message (`ws.onmessage`)

When the server calls `sendText(...)`, the browser's `ws.onmessage` callback fires and appends the message to the chat list:

```js
ws.onmessage = function(event) {
    let li = document.createElement("li");
    li.innerText = event.data;          // "alice: Hello!"
    document.getElementById("chat").appendChild(li);
};
```

---

### 5. Closing the connection (`@OnClose`)

When a user closes the browser tab, navigates away, or calls `ws.close()`, the TCP connection is torn down and `@OnClose` fires on the server:

```java
@OnClose
public void onClose(Session session) {
    // find the SessionInfo for this session and remove it
    sessionsList.remove(removesSessionInfo);
}
```

The session is removed from the list so no further messages are routed to it.

---

## Project Structure

| File | Role |
|---|---|
| `login.jsp` | Login form – collects a username and redirects to `chat.jsp` |
| `chat.jsp` | Chat UI + client-side WebSocket JavaScript |
| `ChatServer.java` | Server-side WebSocket endpoint (`@ServerEndpoint`) |
| `SessionInfo.java` | Simple POJO pairing a username with its `Session` object |
| `web.xml` | Java EE web application descriptor |

---

## Running the Application

1. Deploy the project to a Java EE–compatible servlet container (e.g., Apache Tomcat 8+).
2. Open `http://localhost:8080/WebProj/` in two different browser windows.
3. Log in with different usernames in each window.
4. Type the other user's username in the **"Send to user"** field, enter a message, and click **Send**.
