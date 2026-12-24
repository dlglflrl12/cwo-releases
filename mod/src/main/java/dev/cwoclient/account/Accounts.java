package dev.cwoclient.account;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import dev.cwoclient.util.Mc;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * 게임 안에서 계정 바꾸기 / 추가하기. 계정과 토큰은 런처가 보관하고, 여기서는 런처에 부탁만 합니다.
 * (통로: launcher/lib/bridge.js, 실제로 바꾸는 일: SessionSwitch)
 *
 * 아래 상태값은 전부 게임 스레드에서만 읽고 씁니다.
 */
public final class Accounts {
    /** uuid 는 "-" 없는 모양 */
    public record Account(String uuid, String name) {}

    public enum Work { NONE, LOADING, SWITCHING, ADDING }
    public enum Tone { INFO, OK, ERROR }
    public record Note(Tone tone, String text) {}

    /** 처리 실패 이유 중 사용자에게 그대로 보여 줄 수 있는 것 */
    private static final class Problem extends RuntimeException {
        final boolean cancelled;
        Problem(String message, boolean cancelled) { super(message); this.cancelled = cancelled; }
    }

    private static HttpClient http;
    private static int port;
    private static String key;

    private static final List<Account> list = new ArrayList<>();
    private static final Map<String, GameProfile> faces = new HashMap<>();
    private static Work work = Work.NONE;
    private static String target = ""; // 바꾸는 중인 계정
    private static Note note;
    private static boolean leftFullscreen;

    private Accounts() {}

    /** 런처가 남긴 연결 정보(포트 + 비밀 키)를 읽고 바로 지움 */
    public static void init() {
        String file = System.getProperty("cwo.bridge", "");
        if (file.isEmpty()) return;
        try {
            Path path = Path.of(file);
            JsonObject o = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            Files.deleteIfExists(path);
            port = o.get("port").getAsInt();
            key = o.get("key").getAsString();
            http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).proxy(HttpClient.Builder.NO_PROXY)
                    .connectTimeout(Duration.ofSeconds(5)).build();
            System.out.println("[Cwo] Connected to the launcher (accounts)");
        } catch (Exception e) {
            System.err.println("[Cwo] Launcher link is not available: " + e);
        }
    }

    /** Cwo 런처로 켠 게임인지 */
    public static boolean available() { return http != null; }
    public static Work work() { return work; }
    public static String target() { return target; }
    public static Note note() { return note; }

    /** 지금 게임이 쓰고 있는 계정 */
    public static Account current() {
        var user = Mc.mc().getUser();
        java.util.UUID id = user.getProfileId();
        return new Account(id == null ? "" : id.toString().replace("-", ""), user.getName());
    }

    /** 보여 줄 목록. 지금 계정이 런처 목록에 없으면 맨 위에 넣음 */
    public static List<Account> list() {
        Account now = current();
        for (Account a : list) if (a.uuid().equals(now.uuid())) return list;
        List<Account> all = new ArrayList<>();
        all.add(now);
        all.addAll(list);
        return all;
    }

    /** 얼굴을 그릴 프로필 (아직 못 받았으면 null) */
    public static GameProfile face(Account a) { return faces.get(a.uuid()); }

    /** 화면을 열 때: 런처에서 계정 목록 다시 받기 */
    public static void refresh() {
        if (!available() || work != Work.NONE) return;
        work = Work.LOADING;
        note = null;
        ask("/accounts", new JsonObject(), Duration.ofSeconds(10), o -> {
            list.clear();
            for (JsonElement e : o.getAsJsonArray("list")) {
                JsonObject a = e.getAsJsonObject();
                list.add(new Account(a.get("uuid").getAsString().replace("-", ""), a.get("name").getAsString()));
            }
            loadFaces();
        });
    }

    public static void switchTo(Account a) {
        if (!available() || work != Work.NONE || a.uuid().equals(current().uuid())) return;
        if (!SessionSwitch.allowed()) {
            note = new Note(Tone.ERROR, "Leave the world or server first.");
            return;
        }
        work = Work.SWITCHING;
        target = a.uuid();
        note = null;
        JsonObject body = new JsonObject();
        body.addProperty("uuid", a.uuid());
        login("/switch", body, Duration.ofSeconds(60));
    }

    public static void add() {
        if (!available() || work != Work.NONE) return;
        work = Work.ADDING;
        note = null;
        // 전체 화면이면 로그인 창이 게임 뒤에 가려질 수 있어서 잠깐 창 모드로
        if (Mc.fullscreen()) {
            leftFullscreen = true;
            Mc.setFullscreen(false);
        }
        login("/add", new JsonObject(), null);
    }

    /** 로그인 창 닫기 */
    public static void cancelAdd() {
        if (work == Work.ADDING) send("/cancel", new JsonObject(), Duration.ofSeconds(5));
    }

    // ------------------------------------------------------------------

    /** 런처에서 로그인 정보를 받아서 게임에 적용 */
    private static void login(String path, JsonObject body, Duration timeout) {
        send(path, body, timeout).thenApply(o -> new SessionSwitch.Login(
                o.get("name").getAsString(), o.get("uuid").getAsString().replace("-", ""),
                o.get("token").getAsString(), o.has("xuid") ? o.get("xuid").getAsString() : ""))
                .thenApplyAsync(l -> Map.entry(l, SessionSwitch.prepare(l)))
                .whenComplete((ready, error) -> Mc.mc().execute(() -> {
                    try {
                        if (error != null) {
                            fail(error);
                        } else if (!SessionSwitch.allowed()) {
                            note = new Note(Tone.ERROR, "Leave the world or server first.");
                        } else {
                            ready.getValue().run();
                            SessionSwitch.Login l = ready.getKey();
                            if (list.stream().noneMatch(a -> a.uuid().equals(l.uuid()))) list.add(new Account(l.uuid(), l.name()));
                            note = new Note(Tone.OK, "You are now playing as " + l.name() + ".");
                            System.out.println("[Cwo] Switched account to " + l.name());
                            loadFaces();
                        }
                    } catch (Throwable e) {
                        fail(e);
                    } finally {
                        done();
                    }
                }));
    }

    private static void ask(String path, JsonObject body, Duration timeout, Consumer<JsonObject> then) {
        send(path, body, timeout).whenComplete((o, error) -> Mc.mc().execute(() -> {
            try {
                if (error != null) fail(error);
                else then.accept(o);
            } catch (Exception e) {
                fail(e);
            } finally {
                done();
            }
        }));
    }

    private static void done() {
        work = Work.NONE;
        target = "";
        if (leftFullscreen) {
            leftFullscreen = false;
            Mc.setFullscreen(true);
        }
    }

    private static void fail(Throwable e) {
        while (e instanceof java.util.concurrent.CompletionException && e.getCause() != null) e = e.getCause();
        if (e instanceof Problem p) {
            note = new Note(p.cancelled ? Tone.INFO : Tone.ERROR, p.getMessage());
        } else if (e instanceof ConnectException) {
            note = new Note(Tone.ERROR, "The Cwo Launcher was closed. Start the game from it again to use this.");
        } else if (e instanceof java.net.http.HttpTimeoutException) {
            note = new Note(Tone.ERROR, "The launcher took too long to answer. Try again.");
        } else {
            System.err.println("[Cwo] Account request failed: " + e);
            note = new Note(Tone.ERROR, "Something went wrong. Try again.");
        }
    }

    private static CompletableFuture<JsonObject> send(String path, JsonObject body, Duration timeout) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Authorization", "Bearer " + key).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()));
        if (timeout != null) b.timeout(timeout);
        return http.sendAsync(b.build(), HttpResponse.BodyHandlers.ofString()).thenApply(r -> {
            JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
            if (r.statusCode() == 200) return o;
            throw new Problem(o.has("error") ? o.get("error").getAsString() : "The launcher could not do that.",
                    o.has("cancelled") && o.get("cancelled").getAsBoolean());
        });
    }

    /** 얼굴(스킨) 정보를 뒤에서 하나씩 받기 */
    private static void loadFaces() {
        List<Account> need = new ArrayList<>();
        for (Account a : list()) if (!faces.containsKey(a.uuid()) && a.uuid().length() == 32) need.add(a);
        if (need.isEmpty()) return;
        CompletableFuture.runAsync(() -> {
            for (Account a : need) {
                GameProfile p = Mc.fetchProfile(SessionSwitch.parseUuid(a.uuid()), a.name());
                if (p != null) Mc.mc().execute(() -> faces.put(a.uuid(), p));
            }
        });
    }
}
