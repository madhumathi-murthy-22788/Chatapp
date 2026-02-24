import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;

@ServerEndpoint("/WebProj/chat/{username}")
public class ChatServer {
    private static List<SessionInfo> sessionsList = new ArrayList<>();

    @OnOpen
    public void onOpen(Session session, @PathParam("username") String username) {
        sessionsList.add(new SessionInfo(username, session));
        System.out.println(username + " connected Session ID: " + session.getId());
    }

    @OnMessage
    public void onMessage(String message, Session session) throws IOException {
        String senderUsername = getUsernameFromSession(session);
        
        String[] parts = message.split("\\|", 2);
        String receiver = parts[0];
        String text = parts[1];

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

    private static String getUsernameFromSession(Session session) {
        for (SessionInfo info : sessionsList) {
            if (info.session.getId().equals(session.getId())) {
                return info.username;
            }
        }
        return null;
    }
}