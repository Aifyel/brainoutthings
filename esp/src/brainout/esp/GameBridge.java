package brainout.esp;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the running BrainOut client's state entirely through reflection.
 *
 * Data path (verified against the open-source desertkun/brainout):
 *   BrainOutClient.getInstance()
 *     -> ClientController (static) -> getMyRemoteClient()      // you (nick/team)
 *   Map.GetDefault(ClientMap.class)
 *     -> getActives().values()                                 // all ActiveData
 *        filter PlayerData
 *          .getX()/.getY()                                    // world position
 *          .getOwnerId()                                      // matches my remote id
 *          .getComponent(ClientPlayerComponent.class)
 *             .getRemoteClient()                              // nick / team / bot flag
 *   ClientMap root.getCamera() -> OrthographicCamera.project()// world -> screen px
 *   org.lwjgl.opengl.Display.getX/Y/width/height              // game window on screen
 */
public class GameBridge
{
    private final EspConfig cfg;
    private PrintWriter diag;
    private final String logFilePath;

    // cached classes
    private Class<?> cBrainOutClient;
    private Class<?> cClientController;
    private Class<?> cMap;
    private Class<?> cClientMap;
    private Class<?> cPlayerData;
    private Class<?> cClientPlayerComponent;
    private Class<?> cRemoteClient;
    private Class<?> cDisplay;

    // item finder state
    private Class<?> cBrainOut;
    private Class<?> cConsumableContent;
    private Class<?> cItemData;
    private Class<?> cItemPredicate;
    private List<ItemDef> cachedItemList;
    private String wantedId;
    private String wantedName;

    private boolean initialised;

    public GameBridge(EspConfig cfg)
    {
        this(cfg, null);
    }

    public GameBridge(EspConfig cfg, String logFilePath)
    {
        this.cfg = cfg;
        this.logFilePath = logFilePath;
    }

    public void init()
    {
        // always log to a file next to the config so failures are visible
        String diagPath = logFilePath != null ? logFilePath : "esp-debug.log";
        try { diag = new PrintWriter(new java.io.FileWriter(diagPath)); } catch (Exception ignored) { }

        log("GameBridge.init()");

        cBrainOutClient = Reflect.classForName("com.desertkun.brainout.BrainOutClient");
        cClientController = Reflect.classForName("com.desertkun.brainout.client.ClientController");
        cMap = Reflect.classForName("com.desertkun.brainout.data.Map");
        cClientMap = Reflect.classForName("com.desertkun.brainout.data.ClientMap");
        cPlayerData = Reflect.classForName("com.desertkun.brainout.data.active.PlayerData");
        cClientPlayerComponent = Reflect.classForName("com.desertkun.brainout.components.ClientPlayerComponent");
        cRemoteClient = Reflect.classForName("com.desertkun.brainout.client.RemoteClient");
        cDisplay = Reflect.classForName("org.lwjgl.opengl.Display");

        // item finder
        cBrainOut = Reflect.classForName("com.desertkun.brainout.BrainOut");
        cConsumableContent = Reflect.classForName("com.desertkun.brainout.content.consumable.ConsumableContent");
        cItemData = Reflect.classForName("com.desertkun.brainout.data.active.ItemData");
        cItemPredicate = Reflect.classForName("com.desertkun.brainout.data.consumable.ConsumableContainer$Predicate");

        log("classes: BOC=" + cBrainOutClient + " CC=" + cClientController + " Map=" + cMap +
            " ClientMap=" + cClientMap + " PlayerData=" + cPlayerData +
            " CPC=" + cClientPlayerComponent + " RC=" + cRemoteClient + " Display=" + cDisplay +
            " ItemData=" + cItemData + " ContentMgr=" + cBrainOut + " List=" + cConsumableContent);

        initialised = cMap != null && cPlayerData != null;
        log("initialised=" + initialised);
        log("mines: enabled=" + cfg.minesEnabled
            + " keywords=" + (cfg.mineKeywords == null ? "" : cfg.mineKeywords.trim())
            + " classFilter=" + (cfg.mineClassName == null || cfg.mineClassName.trim().isEmpty() ? "(any)" : cfg.mineClassName.trim()));
        log("summary: BOC=" + (cBrainOutClient != null ? "OK" : "MISS")
            + " CC=" + (cClientController != null ? "OK" : "MISS")
            + " Map=" + (cMap != null ? "OK" : "MISS")
            + " ClientMap=" + (cClientMap != null ? "OK" : "MISS")
            + " PlayerData=" + (cPlayerData != null ? "OK" : "MISS")
            + " PComponent=" + (cClientPlayerComponent != null ? "OK" : "MISS")
            + " RemoteClient=" + (cRemoteClient != null ? "OK" : "MISS")
            + " Display=" + (cDisplay != null ? "OK" : "MISS")
            + " ItemData=" + (cItemData != null ? "OK" : "MISS"));
        flush();
    }

    private void log(String s)
    {
        if (diag != null) diag.println(s);
    }

    private void flush()
    {
        if (diag != null) diag.flush();
    }

    public boolean isReady() { return initialised; }

    // ----------------------------------------------------------------- client

    private Object getBrainOutClientInstance()
    {
        if (cBrainOutClient == null) return null;
        return Reflect.callStatic(cBrainOutClient, "getInstance", new Class[0]);
    }

    private Object getClientController()
    {
        Object boc = getBrainOutClientInstance();
        Object cc = Reflect.getStaticField(cBrainOutClient, "ClientController");
        if (cc == null && boc != null) cc = Reflect.call(boc, "getController", new Class[0]);
        return cc;
    }

    private Object getMyRemoteClient()
    {
        Object cc = getClientController();
        if (cc == null) return null;
        return Reflect.call(cc, "getMyRemoteClient", new Class[0]);
    }

    private Object getMyTeam()
    {
        Object me = getMyRemoteClient();
        if (me == null) return null;
        return Reflect.call(me, "getTeam", new Class[0]);
    }

    // ----------------------------------------------------------------- map/camera

    private Object getActiveMap()
    {
        if (cMap == null) return null;
        // Map.GetDefault() — no-arg (v1.1+) preferred
        Object m = Reflect.callStatic(cMap, "GetDefault", new Class[0]);
        if (m == null && cClientMap != null)
            m = Reflect.callStatic(cMap, "GetDefault", new Class[]{Class.class}, cClientMap);
        if (m == null) m = Reflect.callStatic(cMap, "GetFirst", new Class[0]);
        return m;
    }

    private Object getCamera()
    {
        Object map = getActiveMap();
        if (map == null) return null;
        // try Map/ClientMap.getCamera()
        Object cam = Reflect.call(map, "getCamera", new Class[0]);
        if (cam == null)
        {
            // fallback: root.getCamera()  (root is a CameraDataContainer)
            Object root = Reflect.getField(map, "root");
            if (root != null) cam = Reflect.call(root, "getCamera", new Class[0]);
        }
        return cam;
    }

    /** Project a world coordinate to screen pixels (top-left origin). */
    public int[] project(float worldX, float worldY)
    {
        Object cam = getCamera();
        if (cam == null) return null;
        Object v = Reflect.newVector3(worldX, worldY, 0f);
        if (v == null) return null;
        try
        {
            java.lang.reflect.Method m = cam.getClass().getMethod("project",
                    Class.forName("com.badlogic.gdx.math.Vector3"));
            m.invoke(cam, v);
        }
        catch (Throwable t)
        {
            return null;
        }
        try
        {
            float px = v.getClass().getField("x").getFloat(v);
            float py = v.getClass().getField("y").getFloat(v);
            int h = getWindowHeight();
            int sx = Math.round(px * cfg.calibScale + cfg.calibOffsetX);
            int sy = Math.round((h - py) * cfg.calibScale + cfg.calibOffsetY);
            return new int[]{sx, sy};
        }
        catch (Throwable t)
        {
            return null;
        }
    }

    // ----------------------------------------------------------------- window

    public int[] getWindowBounds()
    {
        int w = -1, h = -1, x = 0, y = 0;
        if (cDisplay != null)
        {
            Object ow = Reflect.callStatic(cDisplay, "getWidth", new Class[0]);
            Object oh = Reflect.callStatic(cDisplay, "getHeight", new Class[0]);
            Object ox = Reflect.callStatic(cDisplay, "getX", new Class[0]);
            Object oy = Reflect.callStatic(cDisplay, "getY", new Class[0]);
            if (ow instanceof Number) w = ((Number) ow).intValue();
            if (oh instanceof Number) h = ((Number) oh).intValue();
            if (ox instanceof Number) x = ((Number) ox).intValue();
            if (oy instanceof Number) y = ((Number) oy).intValue();
        }
        if (w <= 0 || h <= 0)
        {
            // fallback to Gdx dimensions via BrainOutClient static methods
            Object bw = Reflect.callStatic(cBrainOutClient, "getWidth", new Class[0]);
            Object bh = Reflect.callStatic(cBrainOutClient, "getHeight", new Class[0]);
            if (bw instanceof Number) w = ((Number) bw).intValue();
            if (bh instanceof Number) h = ((Number) bh).intValue();
            if (w <= 0) w = 1280;
            if (h <= 0) h = 720;
        }
        return new int[]{x, y, w, h};
    }

    public int getWindowWidth() { return getWindowBounds()[2]; }
    public int getWindowHeight() { return getWindowBounds()[3]; }

    // ----------------------------------------------------------------- players

    @SuppressWarnings("unchecked")
    public List<PlayerInfo> getPlayers()
    {
        List<PlayerInfo> out = new ArrayList<>();
        if (!initialised) return out;

        Object map = getActiveMap();
        if (map == null) return out;

        Object actives = Reflect.call(map, "getActives", new Class[0]);
        if (actives == null) return out;
        Object values = Reflect.call(actives, "values", new Class[0]);
        if (!(values instanceof Iterable)) return out;

        Object myRc = getMyRemoteClient();
        int myId = -1;
        if (myRc != null)
        {
            Object id = Reflect.call(myRc, "getId", new Class[0]);
            if (id instanceof Number) myId = ((Number) id).intValue();
        }
        Object myTeam = getMyTeam();
        int myTeamId = teamId(myTeam);

        for (Object active : (Iterable<Object>) values)
        {
            if (active == null || !cPlayerData.isInstance(active)) continue;

            Object ox = Reflect.call(active, "getX", new Class[0]);
            Object oy = Reflect.call(active, "getY", new Class[0]);
            Object oid = Reflect.call(active, "getOwnerId", new Class[0]);
            if (!(ox instanceof Number) || !(oy instanceof Number) || !(oid instanceof Number)) continue;

            float x = ((Number) ox).floatValue();
            float y = ((Number) oy).floatValue();
            int ownerId = ((Number) oid).intValue();
            boolean local = (myId >= 0 && ownerId == myId);

            Object cpc = Reflect.call(active, "getComponent",
                    new Class[]{Class.class}, cClientPlayerComponent);
            Object rc = (cpc != null) ? Reflect.call(cpc, "getRemoteClient", new Class[0]) : null;

            String name = null;
            boolean zombie = false;
            boolean enemy = false;
            boolean teammate = false;

            if (rc != null)
            {
                name = (String) Reflect.call(rc, "getName", new Class[0]);
                Object team = Reflect.call(rc, "getTeam", new Class[0]);
                // Team objects are content singletons, so reference equality is reliable.
                if (team != null && myTeam != null)
                {
                    if (team == myTeam) teammate = true;
                    else enemy = true;
                }
                // fall back to id comparison if reference equality didn't resolve
                if (!teammate && !enemy)
                {
                    int tid = teamId(team);
                    if (myTeamId >= 0 && tid >= 0)
                    {
                        teammate = (tid == myTeamId);
                        enemy = (tid != myTeamId);
                    }
                }
                if (cfg.zombieByBotFlag)
                {
                    Object b = Reflect.call(rc, "getInfoBoolean",
                            new Class[]{String.class, boolean.class}, "bot", false);
                    if (b instanceof Boolean && (Boolean) b) zombie = true;
                }
                if (!zombie && cfg.zombieTeamName != null && !cfg.zombieTeamName.isEmpty())
                {
                    String tn = teamName(team);
                    if (tn != null && tn.toLowerCase().contains(cfg.zombieTeamName.toLowerCase()))
                        zombie = true;
                }
            }
            else
            {
                // no remote client at all -> server-controlled bot / zombie
                zombie = true;
            }

            if (cfg.hideZombies && zombie) continue; // fully remove zombies from ESP

            if (name == null || name.isEmpty()) name = zombie ? "зомби" : "???";

            boolean greenOnly = zombie && cfg.zombieGreenSquares;
            out.add(new PlayerInfo(x, y, name, local, enemy, zombie, teammate, greenOnly));
        }

        if (cfg.diagnostic) { log("getPlayers -> " + out.size() + " entities"); flush(); }
        return out;
    }

    private int teamId(Object team)
    {
        if (team == null) return -1;
        Object id = Reflect.call(team, "getId", new Class[0]);
        if (id instanceof Number) return ((Number) id).intValue();
        return -1;
    }

    private String teamName(Object team)
    {
        if (team == null) return null;
        return (String) Reflect.call(team, "getName", new Class[0]);
    }

    // ----------------------------------------------------------------- mines

    private String[] mineKeywords()
    {
        if (cfg.mineKeywords == null || cfg.mineKeywords.trim().isEmpty())
        {
            return new String[]{};
        }
        String[] parts = cfg.mineKeywords.split(",");
        String[] out = new String[parts.length];
        for (int i = 0; i < parts.length; i++) out[i] = parts[i].trim().toLowerCase();
        return out;
    }

    private boolean isMine(Object active)
    {
        if (!cfg.minesEnabled) return false;

        String simple = active.getClass().getSimpleName();

        // exact simple class name (optional, precise)
        if (cfg.mineClassName != null && !cfg.mineClassName.trim().isEmpty())
        {
            return simple.toLowerCase().contains(cfg.mineClassName.trim().toLowerCase());
        }

        String low = simple.toLowerCase();
        String[] keywords = mineKeywords();
        for (String kw : keywords)
        {
            if (kw.isEmpty()) continue;
            if (low.contains(kw)) return true;
        }

        // content-based fallback: getCreator().getID() / getTitle()
        // (ComponentObject.getContent() is the same object on data classes)
        Object content = Reflect.call(active, "getContent", new Class[0]);
        if (content == null) content = Reflect.call(active, "getCreator", new Class[0]);
        if (content != null)
        {
            String id = (String) Reflect.call(content, "getID", new Class[0]);
            Object titleObj = Reflect.call(content, "getTitle", new Class[0]);
            String title = titleObj != null ? (String) Reflect.call(titleObj, "get", new Class[0]) : null;
            String hay = ((id == null ? "" : id) + " " + (title == null ? "" : title)).toLowerCase();
            for (String kw : keywords)
            {
                if (!kw.isEmpty() && hay.contains(kw)) return true;
            }
        }

        // active-level fallback: editor title / name id (e.g. placed mine with a nick)
        String title = (String) Reflect.call(active, "getEditorTitle", new Class[0]);
        String nameId = (String) Reflect.call(active, "getNameId", new Class[0]);
        String hay = ((title == null ? "" : title) + " " + (nameId == null ? "" : nameId)).toLowerCase();
        for (String kw : keywords)
        {
            if (!kw.isEmpty() && hay.contains(kw)) return true;
        }

        // tag fallback
        Object tag = Reflect.call(active, "getTag", new Class[0]);
        if (tag != null)
        {
            String t = String.valueOf(tag).toLowerCase();
            for (String kw : keywords)
            {
                if (!kw.isEmpty() && t.contains(kw)) return true;
            }
        }

        return false;
    }

    /** Scan the map for mines ("клейморы"). Empty when none match. */
    @SuppressWarnings("unchecked")
    public List<MineHit> scanMines()
    {
        List<MineHit> out = new ArrayList<>();
        if (!cfg.minesEnabled || !initialised) return out;

        Object map = getActiveMap();
        if (map == null) return out;
        Object actives = Reflect.call(map, "getActives", new Class[0]);
        if (actives == null) return out;
        Object values = Reflect.call(actives, "values", new Class[0]);
        if (!(values instanceof Iterable)) return out;

        for (Object active : (Iterable<Object>) values)
        {
            if (active == null) continue;
            if (cPlayerData != null && cPlayerData.isInstance(active)) continue;
            if (cItemData != null && cItemData.isInstance(active)) continue;
            if (!isMine(active)) continue;

            Object ox = Reflect.call(active, "getX", new Class[0]);
            Object oy = Reflect.call(active, "getY", new Class[0]);
            if (!(ox instanceof Number) || !(oy instanceof Number)) continue;
            out.add(new MineHit(((Number) ox).floatValue(), ((Number) oy).floatValue()));
        }

        if (cfg.diagnostic) { log("scanMines -> " + out.size() + " mines"); flush(); }
        return out;
    }

    // ----------------------------------------------------------------- items

    /** Set the item the finder is looking for (called by the GUI). */
    public void setWantedItem(String id, String displayName)
    {
        this.wantedId = (id == null || id.isEmpty()) ? null : id;
        this.wantedName = (displayName == null || displayName.isEmpty()) ? id : displayName;
        cachedItemList = null; // keep everything consistent
    }

    public void clearWantedItem()
    {
        this.wantedId = null;
        this.wantedName = null;
    }

    public boolean hasWantedItem()
    {
        return wantedId != null;
    }

    public String getWantedName()
    {
        return wantedName;
    }

    /** All pickable consumable items in the map content (dedup by id, sorted). */
    public List<ItemDef> getItemList()
    {
        if (cachedItemList != null) return cachedItemList;
        List<ItemDef> out = new ArrayList<>();
        if (cBrainOut == null || cConsumableContent == null) return out;

        Object mgr = Reflect.getStaticField(cBrainOut, "ContentMgr");
        if (mgr == null) return out;

        Object arr = Reflect.call(mgr, "queryContent", new Class[]{Class.class}, cConsumableContent);
        if (!(arr instanceof Iterable)) return out;

        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Object content : (Iterable<Object>) arr)
        {
            if (content == null) continue;
            String id = (String) Reflect.call(content, "getID", new Class[0]);
            if (id == null || id.isEmpty()) continue;
            Object titleObj = Reflect.call(content, "getTitle", new Class[0]);
            String title = titleObj != null ? (String) Reflect.call(titleObj, "get", new Class[0]) : null;
            String display = (title != null && !title.isEmpty()) ? title : id;
            if (!seen.add(id.toLowerCase())) continue;
            out.add(new ItemDef(id, display));
        }
        out.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
        cachedItemList = out;
        if (cfg.diagnostic) { log("getItemList -> " + out.size() + " items"); flush(); }
        return out;
    }

    /** Forget the cached list (game may reload content). */
    public void reloadItemList()
    {
        cachedItemList = null;
        getItemList();
    }

    private int getMyRemoteClientId()
    {
        Object rc = getMyRemoteClient();
        if (rc == null) return -1;
        Object id = Reflect.call(rc, "getId", new Class[0]);
        return (id instanceof Number) ? ((Number) id).intValue() : -1;
    }

    private Object getItemPredicate()
    {
        if (wantedId == null || cItemPredicate == null) return null;
        String wantId = wantedId.toLowerCase();
        String wantName = wantedName != null ? wantedName.toLowerCase() : "";
        try
        {
            return java.lang.reflect.Proxy.newProxyInstance(
                    cItemPredicate.getClassLoader(),
                    new Class[]{cItemPredicate},
                    (proxy, method, args) -> {
                        if (method.getName().equals("isValid")
                                && args != null && args.length == 1 && args[0] != null)
                        {
                            Object item = Reflect.call(args[0], "getItem", new Class[0]);
                            Object content = item != null ? Reflect.call(item, "getContent", new Class[0]) : null;
                            if (content == null) return false;
                            String id = (String) Reflect.call(content, "getID", new Class[0]);
                            Object title = Reflect.call(content, "getTitle", new Class[0]);
                            String titleStr = title != null ? (String) Reflect.call(title, "get", new Class[0]) : null;
                            String idl = id != null ? id.toLowerCase() : "";
                            String t = titleStr != null ? titleStr.toLowerCase() : "";
                            return (!wantId.isEmpty() && idl.equals(wantId))
                                    || (!wantName.isEmpty() && t.contains(wantName));
                        }
                        return false;
                    });
        }
        catch (Throwable t)
        {
            return null;
        }
    }

    /**
     * Find every ItemData container on the map holding the wanted item,
     * sorted nearest-first. Empty when nothing is wanted.
     */
    @SuppressWarnings("unchecked")
    public List<ItemHit> scanItems()
    {
        List<ItemHit> out = new ArrayList<>();
        if (!initialised || wantedId == null) return out;
        if (cItemData == null || cPlayerData == null) return out;

        Object map = getActiveMap();
        if (map == null) return out;
        Object actives = Reflect.call(map, "getActives", new Class[0]);
        if (actives == null) return out;
        Object values = Reflect.call(actives, "values", new Class[0]);
        if (!(values instanceof Iterable)) return out;

        int myId = getMyRemoteClientId();
        float lx = 0, ly = 0;
        boolean haveLocal = false;

        // first pass: remember the local player position
        for (Object active : (Iterable<Object>) values)
        {
            if (active == null) continue;
            if (cPlayerData.isInstance(active))
            {
                Object oid = Reflect.call(active, "getOwnerId", new Class[0]);
                if (oid instanceof Number && myId >= 0
                        && ((Number) oid).intValue() == myId)
                {
                    Object ox = Reflect.call(active, "getX", new Class[0]);
                    Object oy = Reflect.call(active, "getY", new Class[0]);
                    if (ox instanceof Number && oy instanceof Number)
                    {
                        lx = ((Number) ox).floatValue();
                        ly = ((Number) oy).floatValue();
                        haveLocal = true;
                    }
                }
            }
        }

        // second pass: find matching containers
        Object predicate = getItemPredicate();
        if (predicate == null) return out;

        for (Object active : (Iterable<Object>) values)
        {
            if (active == null) continue;
            if (!cItemData.isInstance(active)) continue;

            Object ox = Reflect.call(active, "getX", new Class[0]);
            Object oy = Reflect.call(active, "getY", new Class[0]);
            if (!(ox instanceof Number) || !(oy instanceof Number)) continue;
            float x = ((Number) ox).floatValue();
            float y = ((Number) oy).floatValue();

            Object container = Reflect.call(active, "getRecords", new Class[0]);
            if (container == null) continue;

            Object sizeObj = Reflect.call(container, "size", new Class[0]);
            int size = sizeObj instanceof Number ? ((Number) sizeObj).intValue() : 0;
            if (size == 0) continue;

            Object records = Reflect.call(container, "queryRecords", new Class[]{Class.class}, predicate);
            if (!(records instanceof Iterable)) continue;

            int totalAmount = 0;
            int matched = 0;
            for (Object rec : (Iterable<Object>) records)
            {
                if (rec == null) continue;
                Object amt = Reflect.call(rec, "getAmount", new Class[0]);
                if (amt instanceof Number) totalAmount += ((Number) amt).intValue();
                matched++;
            }
            if (matched == 0) continue;

            double dist = haveLocal
                    ? Math.sqrt((x - lx) * (x - lx) + (y - ly) * (y - ly))
                    : -1.0;

            String displayName = wantedName != null ? wantedName : "???";
            out.add(new ItemHit(x, y, dist, displayName, totalAmount));
        }

        out.sort((a, b) -> Double.compare(a.distance < 0 ? Double.MAX_VALUE : a.distance,
                                          b.distance < 0 ? Double.MAX_VALUE : b.distance));
        if (cfg.diagnostic) { log("scanItems -> " + out.size() + " matches"); flush(); }
        return out;
    }
}
