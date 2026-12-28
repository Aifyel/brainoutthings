package brainout.esp;

import java.awt.Color;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.Writer;
import java.util.Properties;

/**
 * Runtime configuration, loaded from config.properties next to the jar.
 * If the file is missing it is written with these defaults (Russian comments).
 */
public class EspConfig
{
    public int fps = 60;
    public boolean drawTeammates = false;
    public boolean drawLines = true;
    public boolean labelAbove = true;
    public boolean labelOnLine = true;
    public int squareSize = 9;
    public int fontSize = 13;
    public String fontName = "Arial";

    public Color colorLocal = Color.WHITE;
    public Color colorTeammate = new Color(80, 160, 255);
    public Color colorEnemy = new Color(255, 70, 70);
    public Color colorZombie = new Color(120, 255, 120);
    public Color colorLine = new Color(255, 255, 255, 170);

    // item finder
    public boolean itemsLine = true;
    public boolean itemsShowAll = false;
    public boolean itemsAutoOpen = true;
    public Color colorItem = new Color(255, 220, 80);
    public Color colorItemDim = new Color(255, 220, 80, 90);
    public Color colorItemLine = new Color(255, 220, 80, 180);

    /** Detect zombies by the "bot" info flag on the remote client. */
    public boolean zombieByBotFlag = true;
    /** Also treat a player as zombie when its team name contains this substring. */
    public String zombieTeamName = "zombie";

    /** Pixel calibration if the projection is slightly off on your machine. */
    public int calibOffsetX = 0;
    public int calibOffsetY = 0;
    public float calibScale = 1.0f;

    // distance gradient: far -> white, close -> red
    public boolean distanceColorEnabled = true;
    public double distanceColorMax = 35.0;   // at or above this distance: far colour
    public double distanceColorMin = 6.0;    // at or below this distance: near colour
    public Color distanceColorFar = Color.WHITE;
    public Color distanceColorNear = new Color(255, 60, 60);

    /** Show distance in the name label ("Nick • 12.3 ед."). */
    public boolean showDistance = true;

    // mines ("клейморы") — highlight on screen
    public boolean minesEnabled = true;
    /** bright green square size (px) */
    public int minesSquareSize = 16;
    public Color minesColor = new Color(50, 255, 80);
    /** comma-separated keywords matched against class name / content title / tag */
    public String mineKeywords = "клеймор,мина,mine,claymore";
    /** optional exact class name (simple name) — if set, only that class is marked */
    public String mineClassName = "";

    /** remove zombie players from the ESP entirely (squares, lines, labels) */
    public boolean hideZombies = false;
    /** zombies are rendered as a plain green square (like mines), no label/line */
    public boolean zombieGreenSquares = true;

    /** Write a debug log of discovered classes/methods (handy for new forks). */
    public boolean diagnostic = false;

    public static EspConfig load(String path)
    {
        EspConfig c = new EspConfig();
        File f = new File(path);
        if (!f.exists())
        {
            writeTemplate(path);
            return c;
        }
        try (InputStream in = new FileInputStream(f))
        {
            Properties p = new Properties();
            p.load(in);
            c.fps = intOf(p, "fps", c.fps);
            c.drawTeammates = boolOf(p, "drawTeammates", c.drawTeammates);
            c.drawLines = boolOf(p, "drawLines", c.drawLines);
            c.labelAbove = boolOf(p, "labelAbove", c.labelAbove);
            c.labelOnLine = boolOf(p, "labelOnLine", c.labelOnLine);
            c.squareSize = intOf(p, "squareSize", c.squareSize);
            c.fontSize = intOf(p, "fontSize", c.fontSize);
            c.fontName = strOf(p, "fontName", c.fontName);
            c.colorLocal = colorOf(p, "colorLocal", c.colorLocal);
            c.colorTeammate = colorOf(p, "colorTeammate", c.colorTeammate);
            c.colorEnemy = colorOf(p, "colorEnemy", c.colorEnemy);
            c.colorZombie = colorOf(p, "colorZombie", c.colorZombie);
            c.colorLine = colorOf(p, "colorLine", c.colorLine);
            c.itemsLine = boolOf(p, "itemsLine", c.itemsLine);
            c.itemsShowAll = boolOf(p, "itemsShowAll", c.itemsShowAll);
            c.itemsAutoOpen = boolOf(p, "itemsAutoOpen", c.itemsAutoOpen);
            c.colorItem = colorOf(p, "colorItem", c.colorItem);
            c.colorItemDim = colorOf(p, "colorItemDim", c.colorItemDim);
            c.colorItemLine = colorOf(p, "colorItemLine", c.colorItemLine);
            c.zombieByBotFlag = boolOf(p, "zombieByBotFlag", c.zombieByBotFlag);
            c.zombieTeamName = strOf(p, "zombieTeamName", c.zombieTeamName);
            c.calibOffsetX = intOf(p, "calibOffsetX", c.calibOffsetX);
            c.calibOffsetY = intOf(p, "calibOffsetY", c.calibOffsetY);
            c.calibScale = floatOf(p, "calibScale", c.calibScale);
            c.distanceColorEnabled = boolOf(p, "distanceColorEnabled", c.distanceColorEnabled);
            c.distanceColorMax = doubleOf(p, "distanceColorMax", c.distanceColorMax);
            c.distanceColorMin = doubleOf(p, "distanceColorMin", c.distanceColorMin);
            c.distanceColorFar = colorOf(p, "distanceColorFar", c.distanceColorFar);
            c.distanceColorNear = colorOf(p, "distanceColorNear", c.distanceColorNear);
            c.showDistance = boolOf(p, "showDistance", c.showDistance);
            c.minesEnabled = boolOf(p, "minesEnabled", c.minesEnabled);
            c.minesSquareSize = intOf(p, "minesSquareSize", c.minesSquareSize);
            c.minesColor = colorOf(p, "minesColor", c.minesColor);
            c.mineKeywords = strOf(p, "mineKeywords", c.mineKeywords);
            c.mineClassName = strOf(p, "mineClassName", c.mineClassName);
            c.hideZombies = boolOf(p, "hideZombies", c.hideZombies);
            c.zombieGreenSquares = boolOf(p, "zombieGreenSquares", c.zombieGreenSquares);
            c.diagnostic = boolOf(p, "diagnostic", c.diagnostic);
        }
        catch (Exception ignored)
        {
            // keep defaults
        }
        return c;
    }

    private static String DEFAULTS =
            "# brainout-esp — настройки\n" +
            "# fps обновления оверлея\n" +
            "fps=60\n" +
            "# рисовать квадратики союзников (по умолчанию только враги/зомби)\n" +
            "drawTeammates=false\n" +
            "# рисовать линию от игрока до квадрата врага\n" +
            "drawLines=true\n" +
            "# подписывать никнейм над квадратом\n" +
            "labelAbove=true\n" +
            "# подписывать никнейм/зомби на линии\n" +
            "labelOnLine=true\n" +
            "squareSize=9\n" +
            "fontSize=13\n" +
            "fontName=Arial\n" +
            "# цвета в формате R,G,B или R,G,B,A (0-255)\n" +
            "colorLocal=255,255,255\n" +
            "colorTeammate=80,160,255\n" +
            "colorEnemy=255,70,70\n" +
            "colorZombie=120,255,120\n" +
            "colorLine=255,255,255,170\n" +
            "# поиск предметов по карте\n" +
            "itemsLine=true\n" +
            "itemsShowAll=false\n" +
            "itemsAutoOpen=true\n" +
            "colorItem=255,220,80\n" +
            "colorItemDim=255,220,80,90\n" +
            "colorItemLine=255,220,80,180\n" +
            "# определение зомби\n" +
            "zombieByBotFlag=true\n" +
            "zombieTeamName=zombie\n" +
            "# калибровка, если картинка чуть съезжает (подстрой под свой экран)\n" +
            "calibOffsetX=0\n" +
            "calibOffsetY=0\n" +
            "calibScale=1.0\n" +
            "# градиент цвета по расстоянию: далеко -> белый, близко -> красный\n" +
            "distanceColorEnabled=true\n" +
            "distanceColorMax=35\n" +
            "distanceColorMin=6\n" +
            "distanceColorFar=255,255,255\n" +
            "distanceColorNear=255,60,60\n" +
            "# показывать расстояние в подписи имени\n" +
            "showDistance=true\n" +
            "# клейморы / мины: всегда подсвечиваются зелёным квадратом\n" +
            "minesEnabled=true\n" +
            "minesSquareSize=16\n" +
            "minesColor=50,255,80\n" +
            "# ключевые слова для поиска мин (по имени класса и названию контента)\n" +
            "mineKeywords=клеймор,мина,mine,claymore\n" +
            "# опционально: точный простой класс мин (например ThrowableActiveData) — если задан, матч только по этому\n" +
            "mineClassName=\n" +
            "# зомби — просто зелёные квадраты (как у клейморов), без подписей и линий\n" +
            "zombieGreenSquares=true\n" +
            "# убрать зомби из ESP совсем (игнорирует zombieGreenSquares)\n" +
            "hideZombies=false\n" +
            "# отладочный лог (esp-debug.log) — полезно для новых версий игры\n" +
            "diagnostic=false\n";

    private static void writeTemplate(String path)
    {
        try (Writer w = new FileWriter(path))
        {
            w.write(DEFAULTS);
        }
        catch (Exception ignored)
        {
        }
    }

    private static int intOf(Properties p, String k, int d)
    {
        String v = p.getProperty(k);
        if (v == null) return d;
        try { return Integer.parseInt(v.trim()); } catch (Exception e) { return d; }
    }

    private static float floatOf(Properties p, String k, float d)
    {
        String v = p.getProperty(k);
        if (v == null) return d;
        try { return Float.parseFloat(v.trim()); } catch (Exception e) { return d; }
    }

    private static double doubleOf(Properties p, String k, double d)
    {
        String v = p.getProperty(k);
        if (v == null) return d;
        try { return Double.parseDouble(v.trim()); } catch (Exception e) { return d; }
    }

    private static boolean boolOf(Properties p, String k, boolean d)
    {
        String v = p.getProperty(k);
        if (v == null) return d;
        return Boolean.parseBoolean(v.trim());
    }

    private static String strOf(Properties p, String k, String d)
    {
        String v = p.getProperty(k);
        return v == null ? d : v.trim();
    }

    private static Color colorOf(Properties p, String k, Color d)
    {
        String v = p.getProperty(k);
        if (v == null) return d;
        try
        {
            String[] a = v.split(",");
            int r = Integer.parseInt(a[0].trim());
            int g = Integer.parseInt(a[1].trim());
            int b = Integer.parseInt(a[2].trim());
            int al = a.length > 3 ? Integer.parseInt(a[3].trim()) : 255;
            return new Color(r, g, b, al);
        }
        catch (Exception e)
        {
            return d;
        }
    }
}
