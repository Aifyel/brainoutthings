package brainout.esp;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/**
 * Transparent, always-on-top overlay placed exactly over the BrainOut window.
 * Reads entities from {@link GameBridge} on a Swing timer and draws:
 *   - a square on every player (colour = local / teammate / enemy / zombie)
 *   - a line from the local player to every enemy / zombie
 *   - the nickname above each square, and the name/"зомби" on the line
 *
 * The window never takes focus, so the game stays fully playable.
 */
public class EspOverlay
{
    private final EspConfig cfg;
    private final GameBridge bridge;

    private volatile JFrame window;
    private volatile OverlayPanel panel;
    private volatile List<PlayerInfo> latest = new ArrayList<>();

    public EspOverlay(EspConfig cfg, GameBridge bridge)
    {
        this.cfg = cfg;
        this.bridge = bridge;
    }

    public void start()
    {
        SwingUtilities.invokeLater(() ->
        {
            window = new JFrame();
            try { window.setType(Window.Type.POPUP); } catch (Throwable ignored) { }
            window.setAlwaysOnTop(true);
            window.setFocusableWindowState(false); // never steals input from the game
            window.setUndecorated(true);
            window.setBackground(new Color(0, 0, 0, 0)); // per-pixel transparent

            panel = new OverlayPanel();
            panel.setOpaque(false);
            window.add(panel);

            applyBounds();
            window.setVisible(true);

            int delay = Math.max(1, 1000 / cfg.fps);
            // repaint loop: pull fresh state, then redraw
            new Timer(delay, e ->
            {
                try
                {
                    try { latest = bridge.getPlayers(); } catch (Throwable t) { /* keep last frame */ }
                    if (window != null)
                    {
                        try { window.repaint(); } catch (Throwable t) { /* keep last frame */ }
                    }
                }
                catch (Throwable ignored) { /* keep the loop alive */ }
            }).start();

            // keep the overlay glued to the game window if it moves/resizes
            new Timer(1000, e -> {
                try { applyBounds(); } catch (Throwable ignored) { }
            }).start();
        });
    }

    private void applyBounds()
    {
        if (window == null) return;
        int[] b = bridge.getWindowBounds();
        if (b == null || b[2] <= 0 || b[3] <= 0) return;
        window.setBounds(b[0], b[1], b[2], b[3]);
        if (panel != null) panel.setSize(b[2], b[3]);
    }

    private class OverlayPanel extends JPanel
    {
        private float lx = 0f;
        private float ly = 0f;
        private boolean haveLocal = false;

        @Override
        protected void paintComponent(Graphics g)
        {
            super.paintComponent(g);
            try
            {
                drawScene(g);
            }
            catch (Throwable ignored) { }
        }

        private void drawScene(Graphics g)
        {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(new Font(cfg.fontName, Font.PLAIN, cfg.fontSize));

            int w = getWidth();
            int h = getHeight();

            lx = 0f; ly = 0f; haveLocal = false;
            PlayerInfo local = null;
            for (PlayerInfo p : latest) if (p.local) { local = p; break; }
            if (local != null)
            {
                lx = local.worldX; ly = local.worldY; haveLocal = true;
            }

            int[] localScreen = (local != null) ? bridge.project(local.worldX, local.worldY)
                                                : new int[]{w / 2, h / 2};
            if (localScreen == null) localScreen = new int[]{w / 2, h / 2};

            // ---- lines first (drawn under the squares) ----
            if (cfg.drawLines)
            {
                for (PlayerInfo p : latest)
                {
                    if (p.local) continue;
                    if (p.greenOnly) continue;               // zombie / mine-style entities
                    if (p.teammate && !cfg.drawTeammates) continue;
                    if (!(p.enemy || p.zombie)) continue; // lines only to hostiles

                    int[] s = bridge.project(p.worldX, p.worldY);
                    if (s == null) continue;

                    Color base = p.zombie ? cfg.colorZombie : cfg.colorEnemy;
                    double d = distTo(p.worldX, p.worldY);
                    Color line = (cfg.distanceColorEnabled && haveLocal)
                            ? distanceColor(d) : cfg.colorLine;
                    g2.setColor(line);
                    g2.drawLine(localScreen[0], localScreen[1], s[0], s[1]);

                    if (cfg.labelOnLine)
                    {
                        Color labelColor = (cfg.distanceColorEnabled && haveLocal)
                                ? distanceColor(d) : base;
                        drawLabel(g2, labelWithDistance(p.name, d),
                                (localScreen[0] + s[0]) / 2,
                                (localScreen[1] + s[1]) / 2, labelColor);
                    }
                }
            }

            // ---- item finder: nearest storage holding the wanted item ----
            List<ItemHit> hits = bridge.scanItems();
            if (!hits.isEmpty())
            {
                ItemHit nearest = hits.get(0);
                int[] ns = bridge.project(nearest.worldX, nearest.worldY);
                if (ns != null)
                {
                    if (cfg.itemsLine)
                    {
                        g2.setColor(cfg.colorItemLine);
                        g2.setStroke(new java.awt.BasicStroke(2f, java.awt.BasicStroke.CAP_ROUND,
                                java.awt.BasicStroke.JOIN_ROUND, 0, new float[]{6f, 4f}, 0));
                        g2.drawLine(localScreen[0], localScreen[1], ns[0], ns[1]);
                        g2.setStroke(new java.awt.BasicStroke(1f));
                    }
                    drawDiamond(g2, ns[0], ns[1], 7, cfg.colorItem);
                    String dist = nearest.distance >= 0 ? String.format("%.1f ед.", nearest.distance) : "?";
                    drawLabel(g2, nearest.name + "  •  " + dist, ns[0], ns[1] - 13, cfg.colorItem);
                }

                if (cfg.itemsShowAll)
                {
                    g2.setColor(cfg.colorItemDim);
                    g2.setStroke(new java.awt.BasicStroke(1f));
                    for (int i = 1; i < hits.size(); i++)
                    {
                        int[] s = bridge.project(hits.get(i).worldX, hits.get(i).worldY);
                        if (s == null) continue;
                        drawDiamond(g2, s[0], s[1], 5, cfg.colorItemDim);
                    }
                }
            }

            // ---- squares + above-label ----
            for (PlayerInfo p : latest)
            {
                if (p.local)
                {
                    g2.setColor(cfg.colorLocal);
                    g2.fillRect(localScreen[0] - 3, localScreen[1] - 3, 6, 6);
                    continue;
                }
                if (p.teammate && !cfg.drawTeammates) continue;

                int[] s = bridge.project(p.worldX, p.worldY);
                if (s == null) continue;

                // zombies render as a plain bright-green square, exactly like mines
                if (p.greenOnly)
                {
                    g2.setColor(cfg.minesColor);
                    int sz = cfg.minesSquareSize;
                    g2.drawRect(s[0] - sz / 2, s[1] - sz / 2, sz, sz);
                    continue;
                }

                double d = distTo(p.worldX, p.worldY);
                Color base = p.zombie ? cfg.colorZombie
                        : p.enemy ? cfg.colorEnemy
                        : cfg.colorTeammate;
                Color c = (cfg.distanceColorEnabled && haveLocal)
                        ? distanceColor(d) : base;

                int sz = cfg.squareSize;
                g2.setColor(c);
                g2.drawRect(s[0] - sz / 2, s[1] - sz / 2, sz, sz);

                if (cfg.labelAbove)
                {
                    drawLabel(g2, labelWithDistance(p.name, d), s[0], s[1] - sz / 2 - 4, c);
                }
            }

            // ---- mines ("клеймор"): always bright green squares ----
            List<MineHit> mines = bridge.scanMines();
            if (!mines.isEmpty())
            {
                g2.setStroke(new java.awt.BasicStroke(2f));
                g2.setColor(cfg.minesColor);
                int msz = cfg.minesSquareSize;
                for (MineHit m : mines)
                {
                    int[] s = bridge.project(m.worldX, m.worldY);
                    if (s == null) continue;
                    g2.drawRect(s[0] - msz / 2, s[1] - msz / 2, msz, msz);
                }
                g2.setStroke(new java.awt.BasicStroke(1f));
            }

        }

        private double distTo(float wx, float wy)
        {
            if (!haveLocal) return -1.0;
            return Math.hypot(wx - lx, wy - ly);
        }

        private String labelWithDistance(String name, double d)
        {
            if (!cfg.showDistance || d < 0) return name;
            return name + " • " + String.format("%.1f ед.", d);
        }

        /** Far -> white, close -> red, based on world distance from the local player. */
        private Color distanceColor(double d)
        {
            if (d < 0) return cfg.distanceColorFar;
            double min = cfg.distanceColorMin;
            double max = cfg.distanceColorMax;
            double t;
            if (max <= min)
            {
                t = (d <= min) ? 0.0 : 1.0;
            }
            else
            {
                t = (d - min) / (max - min);
                t = Math.max(0.0, Math.min(1.0, t));
            }
            int r = (int) Math.round(cfg.distanceColorNear.getRed()   * (1 - t) + cfg.distanceColorFar.getRed()   * t);
            int g = (int) Math.round(cfg.distanceColorNear.getGreen() * (1 - t) + cfg.distanceColorFar.getGreen() * t);
            int b = (int) Math.round(cfg.distanceColorNear.getBlue()  * (1 - t) + cfg.distanceColorFar.getBlue()  * t);
            int a = (int) Math.round(cfg.distanceColorNear.getAlpha() * (1 - t) + cfg.distanceColorFar.getAlpha() * t);
            return new Color(r, g, b, a);
        }

        /** Draw a diamond outline (used for storage markers). */
        private void drawDiamond(Graphics2D g2, int cx, int cy, int r, Color c)
        {
            g2.setColor(c);
            int[] xs = {cx, cx + r, cx, cx - r};
            int[] ys = {cy - r, cy, cy + r, cy};
            g2.drawPolygon(xs, ys, 4);
        }

        /** Draw text with a small dark background so it stays readable over the game. */
        private void drawLabel(Graphics2D g2, String text, int cx, int cy, Color c)
        {
            if (text == null || text.isEmpty()) return;
            java.awt.FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(text);
            int th = fm.getHeight();
            int x = cx - tw / 2;
            int y = cy - th / 2;
            g2.setColor(new Color(0, 0, 0, 150));
            g2.fillRect(x - 2, y - 1, tw + 4, th + 2);
            g2.setColor(c);
            g2.drawString(text, x, y + fm.getAscent());
        }
    }
}
