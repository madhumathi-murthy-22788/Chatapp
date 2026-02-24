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
let ws = new WebSocket("ws://localhost:8080/WebProj/chat/" + username);

ws.onopen = function(event) {
    console.log("Connected: " + username);
};

ws.onmessage = function(event) {
    let li = document.createElement("li");
    li.innerText = event.data;
    document.getElementById("chat").appendChild(li);
};

function send() {
    let r = document.getElementById("receiver").value;
    let m = document.getElementById("msg").value;
    ws.send(r + "|" + m);
}
</script>