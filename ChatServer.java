import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;

/**
 * WebSocket Server Endpoint for the Chat Application.
 *
 * <p>How the WebSocket connection works:</p>
 * <ol>
 *   <li><b>Handshake (Upgrade):</b> The browser sends an HTTP Upgrade request to
 *       {@code ws://host/WebProj/chat/{username}}. The server confirms the upgrade,
 *       establishing a persistent, full-duplex TCP connection.</li>
 *   <li><b>@OnOpen:</b> Fires once per client right after the handshake succeeds.
 *       The new session is stored together with the username so messages can be
 *       routed to the correct recipient later.</li>
 *   <li><b>@OnMessage:</b> Fires every time the server receives a text frame from
 *       any connected client. Messages follow the format {@code receiver|text}.
 *       The server looks up the receiver's session in the list and forwards the
 *       message directly over that session's TCP connection.</li>
 *   <li><b>@OnClose:</b> Fires when a client closes the connection (tab closed,
 *       network drop, explicit {@code ws.close()} call, etc.). The session is
 *       removed from the active list so no further messages are routed to it.</li>
 * </ol>
 */
@ServerEndpoint("/WebProj/chat/{username}")
public class ChatServer {
    // Shared list that maps every active WebSocket session to its username.
    private static List<SessionInfo> sessionsList = new ArrayList<>();

    /**
     * Called once when a client successfully opens a WebSocket connection.
     * The username is extracted from the URL path and stored alongside the
     * session object so that incoming messages can be delivered to the right user.
     */
    @OnOpen
    public void onOpen(Session session, @PathParam("username") String username) {
        sessionsList.add(new SessionInfo(username, session));
        System.out.println(username + " connected Session ID: " + session.getId());
    }

    /**
     * Called each time the server receives a text message from a connected client.
     *
     * <p>Message format: {@code receiver|text}</p>
     * <p>The server identifies the sender from the session, locates the receiver's
     * open session in the list, and pushes the message directly to that session
     * without broadcasting it to every connected user.</p>
     */
    @OnMessage
    public void onMessage(String message, Session session) throws IOException {
        String senderUsername = getUsernameFromSession(session);

        // Split the incoming frame into recipient username and message body.
        String[] parts = message.split("\\|", 2);
        String receiver = parts[0];
        String text = parts[1];

        // Iterate over all active sessions and deliver to the intended recipient only.
        for (SessionInfo info : sessionsList) {
            if (info.username.equals(receiver)) {
                try {
                    info.session.getBasicRemote().sendText(senderUsername + ": " + text);
                } catch (IOException e) {
                    System.out.println("Failed to send message to " + receiver);
                }
            }
        }
    }

    /**
     * Called when a WebSocket connection is closed (by either the client or server).
     * The corresponding SessionInfo entry is removed from the active sessions list
     * so that subsequent messages are not routed to the now-closed connection.
     */
    @OnClose
    public void onClose(Session session) {
        SessionInfo removesSessionInfo = null;
        String username = null;

        for (SessionInfo info : sessionsList) {
            if (info.session.getId().equals(session.getId())) {
                removesSessionInfo = info;
                username = info.username;
                break;
            }
        }

        if (removesSessionInfo != null) {
            sessionsList.remove(removesSessionInfo);
            System.out.println(username + " disconnected");
        }
    }

    /**
     * Helper: reverse-lookup the username associated with the given WebSocket session.
     */
    private static String getUsernameFromSession(Session session) {
        for (SessionInfo info : sessionsList) {
            if (info.session.getId().equals(session.getId())) {
                return info.username;
            }
        }
        return null;
    }
}