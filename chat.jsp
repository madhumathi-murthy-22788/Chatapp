<%
String username = request.getParameter("username");
%>

<h3>Welcome <%=username%></h3>

<input id="receiver" placeholder="Send to user">
<input id="msg" placeholder="Message">
<button onclick="send()">Send</button>

<ul id="chat"></ul>

<script>
let username = "<%=username%>";

/*
 * How the WebSocket connection works (client side)
 * -------------------------------------------------
 * 1. OPEN: new WebSocket(...) performs the HTTP -> WebSocket upgrade handshake.
 *    The server path includes the username so the server can register this
 *    session against the correct user straight away.
 */
let ws = new WebSocket("ws://localhost:8080/WebProj/chat/" + username);

/* 2. CONNECTED: ws.onopen fires once the handshake is complete. */
ws.onopen = function(event) {
    console.log("Connected: " + username);
};

/*
 * 3. RECEIVE: ws.onmessage fires whenever the server pushes a text frame to
 *    this client. The message is appended to the chat list.
 */
ws.onmessage = function(event) {
    let li = document.createElement("li");
    li.innerText = event.data;
    document.getElementById("chat").appendChild(li);
};

/*
 * 4. SEND: ws.send() writes a text frame directly over the open TCP connection
 *    (no new HTTP request). The format "receiver|text" is parsed by the server
 *    to route the message to the correct recipient.
 */
function send() {
    let r = document.getElementById("receiver").value;
    let m = document.getElementById("msg").value;
    ws.send(r + "|" + m);
}
</script>