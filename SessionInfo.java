import javax.websocket.Session;

public class SessionInfo {
    public String username;
    public Session session;
    
    public SessionInfo(String username, Session session) {
        this.username = username;
        this.session = session;
    }
}