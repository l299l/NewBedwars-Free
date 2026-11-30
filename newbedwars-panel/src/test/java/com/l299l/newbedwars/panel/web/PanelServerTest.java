package com.l299l.newbedwars.panel.web;

import com.l299l.newbedwars.panel.auth.Account;
import com.l299l.newbedwars.panel.auth.AccountStore;
import com.l299l.newbedwars.panel.auth.Permission;
import com.l299l.newbedwars.panel.auth.SessionManager;
import com.l299l.newbedwars.panel.tls.TlsSetup;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PanelServerTest {
    @TempDir
    Path dir;

    private final HttpClient client = HttpClient.newHttpClient();
    private AccountStore accounts;
    private SessionManager sessions;
    private PanelServer server;
    private String base;

    @BeforeEach
    void setUp() throws Exception {
        accounts = AccountStore.open(dir.resolve("accounts.dat"), new byte[32]);
        accounts.put(new Account("boss", "x", "admin", false, 0));
        accounts.put(new Account("helper", "x", "staff", false, 0));
        accounts.put(new Account("fresh", "x", "admin", true, 0));
        sessions = new SessionManager(60_000, 600_000, System::currentTimeMillis);
    }

    @AfterEach
    void tearDown() {
        if (server != null) server.stop();
    }

    private void startHttp() throws Exception {
        Router router = new Router();
        router.open("GET", "/api/ping", r -> Response.ok());
        router.loggedIn("GET", "/api/me", r -> Response.bytes("text/plain", r.user().getBytes()));
        router.allowed("GET", "/api/view", Set.of(Permission.DASHBOARD_VIEW), r -> Response.ok());
        router.allowed("POST", "/api/arenas/{name}/backup", Set.of(Permission.ARENA_BACKUP),
                r -> Response.bytes("text/plain", r.param("name").getBytes()));
        router.allowed("GET", "/api/fail", Set.of(Permission.DASHBOARD_VIEW), r -> {
            throw new IllegalStateException("boom");
        });
        server = new PanelServer(router, sessions, accounts, new SessionCookie(false, false), false, Logger.getAnonymousLogger());
        server.start(new InetSocketAddress("127.0.0.1", 0), null);
        base = "http://127.0.0.1:" + server.port();
    }

    private HttpResponse<String> send(HttpRequest.Builder builder) throws Exception {
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder get(String path, SessionManager.Session session) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path));
        if (session != null) b.header("Cookie", "other=1; nbw=" + session.id());
        return b;
    }

    private HttpRequest.Builder post(String path, SessionManager.Session session, String csrf) {
        HttpRequest.Builder b = get(path, session).POST(HttpRequest.BodyPublishers.ofString("{}"));
        if (csrf != null) b.header("X-CSRF-Token", csrf);
        return b;
    }

    @Test
    void accessRulesAreCheckedOnTheServer() throws Exception {
        startHttp();
        SessionManager.Session boss = sessions.create("boss");
        SessionManager.Session helper = sessions.create("helper");
        SessionManager.Session fresh = sessions.create("fresh");

        assertEquals(200, send(get("/api/ping", null)).statusCode());
        assertEquals(401, send(get("/api/view", null)).statusCode());
        assertTrue(send(get("/api/view", null)).body().contains("login_required"));
        assertEquals(401, send(get("/api/view", new SessionManager.Session("forged", "boss", "c", 0, 0))).statusCode());

        assertEquals("boss", send(get("/api/me", boss)).body());
        assertEquals(200, send(get("/api/view", helper)).statusCode());

        assertEquals("castle", send(post("/api/arenas/castle/backup", boss, boss.csrf())).body());
        assertEquals(403, send(post("/api/arenas/castle/backup", boss, null)).statusCode());
        assertTrue(send(post("/api/arenas/castle/backup", boss, helper.csrf())).body().contains("csrf"));
        assertTrue(send(post("/api/arenas/castle/backup", helper, helper.csrf())).body().contains("forbidden"));

        HttpResponse<String> mustChange = send(get("/api/view", fresh));
        assertEquals(403, mustChange.statusCode());
        assertTrue(mustChange.body().contains("password_change_required"));
        assertEquals("fresh", send(get("/api/me", fresh)).body());

        accounts.remove("helper");
        assertEquals(401, send(get("/api/view", helper)).statusCode());
        assertTrue(sessions.get(helper.id()).isEmpty());
    }

    @Test
    void routingErrorsAndHeaders() throws Exception {
        startHttp();
        SessionManager.Session boss = sessions.create("boss");
        assertEquals(404, send(get("/api/nothing", boss)).statusCode());
        assertEquals(405, send(post("/api/view", boss, boss.csrf())).statusCode());
        HttpResponse<String> fail = send(get("/api/fail", boss));
        assertEquals(500, fail.statusCode());
        assertFalse(fail.body().contains("boom"));

        HttpResponse<String> bad = send(post("/api/arenas/castle/backup", boss, boss.csrf()).header("Origin", "https://evil.example"));
        assertEquals(403, bad.statusCode());
        assertTrue(bad.body().contains("bad_origin"));
        assertEquals(200, send(post("/api/arenas/castle/backup", boss, boss.csrf())
                .header("Origin", "http://127.0.0.1:" + server.port())).statusCode());

        HttpResponse<String> ping = send(get("/api/ping", null));
        assertTrue(ping.headers().firstValue("Content-Security-Policy").orElse("").contains("default-src 'self'"));
        assertEquals("DENY", ping.headers().firstValue("X-Frame-Options").orElse(""));
        assertEquals("nosniff", ping.headers().firstValue("X-Content-Type-Options").orElse(""));
        assertEquals("no-store", ping.headers().firstValue("Cache-Control").orElse(""));
        assertTrue(ping.headers().firstValue("Strict-Transport-Security").isEmpty());
    }

    @Test
    void staticFilesStayInsideTheWebFolder() throws Exception {
        startHttp();
        assertEquals(404, send(get("/../plugin.yml", null)).statusCode());
        assertEquals(404, send(get("/%2e%2e/plugin.yml", null)).statusCode());
        assertEquals(404, send(get("/plugin.yml", null)).statusCode());
        assertEquals(404, send(get("/missing.js", null)).statusCode());
        assertEquals(405, send(get("/index.html", null).POST(HttpRequest.BodyPublishers.noBody())).statusCode());
    }

    @Test
    void servesHttpsWithTheSelfSignedCertificate() throws Exception {
        TlsSetup.Result tls = TlsSetup.selfSigned(dir.resolve("selfsigned.p12"), new byte[32], List.of("localhost", "127.0.0.1"), new Date());
        Router router = new Router();
        router.open("GET", "/api/ping", r -> Response.ok());
        server = new PanelServer(router, sessions, accounts, new SessionCookie(true, false), false, Logger.getAnonymousLogger());
        server.start(new InetSocketAddress("127.0.0.1", 0), tls.context());

        KeyStore trust = KeyStore.getInstance("PKCS12");
        trust.load(null, null);
        trust.setCertificateEntry("panel", tls.certificate());
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(trust);
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, tmf.getTrustManagers(), null);
        HttpClient https = HttpClient.newBuilder().sslContext(context).build();
        HttpResponse<String> response = https.send(HttpRequest.newBuilder(URI.create("https://localhost:" + server.port() + "/api/ping")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"ok\":true"));

        assertThrows(Exception.class, () -> client.send(HttpRequest.newBuilder(URI.create("https://localhost:" + server.port() + "/api/ping")).build(),
                HttpResponse.BodyHandlers.ofString()));
    }

    @Test
    void csrfComparison() {
        assertTrue(PanelServer.csrfMatches("abc", "abc"));
        assertFalse(PanelServer.csrfMatches("abc", "abd"));
        assertFalse(PanelServer.csrfMatches("abc", null));
        assertFalse(PanelServer.csrfMatches(null, "abc"));
    }

    private void startGuarded(long readMillis, long idleMillis, int threads) throws Exception {
        Router router = new Router();
        router.open("GET", "/api/ping", r -> Response.ok());
        router.open("POST", "/api/login", r -> Response.bytes("text/plain", String.valueOf(r.json().size()).getBytes()));
        router.open("POST", "/api/import", r -> {
            byte[] all = r.body().readAllBytes();
            return Response.bytes("text/plain", String.valueOf(all.length).getBytes());
        });
        server = new PanelServer(router, sessions, accounts, new SessionCookie(false, false), false, Logger.getAnonymousLogger());
        server.limits(readMillis, idleMillis);
        server.start(new InetSocketAddress("127.0.0.1", 0), null, threads);
        base = "http://127.0.0.1:" + server.port();
    }

    private Socket raw(String text) throws Exception {
        Socket socket = new Socket("127.0.0.1", server.port());
        socket.setSoTimeout(5000);
        socket.getOutputStream().write(text.getBytes(StandardCharsets.US_ASCII));
        socket.getOutputStream().flush();
        return socket;
    }

    private static boolean closedWithoutAnswer(Socket socket) throws Exception {
        try (socket) {
            return socket.getInputStream().read() == -1;
        } catch (SocketException e) {
            return true;
        }
    }

    @Test
    void slowHeadersAreDropped() throws Exception {
        startGuarded(300, 1000, 2);
        long start = System.currentTimeMillis();
        assertTrue(closedWithoutAnswer(raw("POST /api/login HTTP/1.1\r\nHost: 127.0.0.1\r\n")));
        assertTrue(System.currentTimeMillis() - start < 4000);
    }

    @Test
    void slowLoginBodyIsDroppedAndTheServerStaysUsable() throws Exception {
        startGuarded(300, 1000, 2);
        String head = "POST /api/login HTTP/1.1\r\nHost: 127.0.0.1\r\nContent-Type: application/json\r\nContent-Length: 100\r\n\r\n{";
        Socket a = raw(head);
        Socket b = raw(head);
        assertTrue(closedWithoutAnswer(a));
        assertTrue(closedWithoutAnswer(b));
        assertEquals(200, send(get("/api/ping", null)).statusCode());
        HttpResponse<String> login = send(HttpRequest.newBuilder(URI.create(base + "/api/login"))
                .POST(HttpRequest.BodyPublishers.ofString("{\"name\":\"x\"}")));
        assertEquals("1", login.body());
    }

    @Test
    void uploadsMayTakeLongerThanTheReadLimitWhileBytesKeepComing() throws Exception {
        startGuarded(300, 1000, 2);
        Socket socket = raw("POST /api/import HTTP/1.1\r\nHost: 127.0.0.1\r\nContent-Length: 6\r\n\r\n");
        for (int i = 0; i < 6; i++) {
            Thread.sleep(150);
            socket.getOutputStream().write('x');
            socket.getOutputStream().flush();
        }
        try (socket) {
            String answer = new String(socket.getInputStream().readNBytes(12), StandardCharsets.US_ASCII);
            assertTrue(answer.startsWith("HTTP/1.1 200"), answer);
        } catch (SocketTimeoutException e) {
            fail("no answer");
        }
    }

    @Test
    void stalledUploadIsDropped() throws Exception {
        startGuarded(300, 500, 2);
        Socket socket = raw("POST /api/import HTTP/1.1\r\nHost: 127.0.0.1\r\nContent-Length: 6\r\n\r\nxx");
        assertTrue(closedWithoutAnswer(socket));
        assertEquals(200, send(get("/api/ping", null)).statusCode());
    }

    @Test
    void oversizedBodyStillGetsTooLarge() throws Exception {
        startGuarded(2000, 2000, 2);
        String big = "{\"a\":\"" + "x".repeat(Request.MAX_JSON_BYTES) + "\"}";
        HttpResponse<String> r = send(HttpRequest.newBuilder(URI.create(base + "/api/login"))
                .POST(HttpRequest.BodyPublishers.ofString(big)));
        assertEquals(413, r.statusCode());
    }

    @Test
    void onlyImportPathsAreStreamed() {
        assertTrue(PanelServer.isUpload("POST", "/api/import"));
        assertTrue(PanelServer.isUpload("POST", "/api/s/lobby-1/import"));
        assertFalse(PanelServer.isUpload("GET", "/api/import"));
        assertFalse(PanelServer.isUpload("POST", "/api/s//import"));
        assertFalse(PanelServer.isUpload("POST", "/api/s/a/b/import"));
        assertFalse(PanelServer.isUpload("POST", "/api/login"));
    }
}
