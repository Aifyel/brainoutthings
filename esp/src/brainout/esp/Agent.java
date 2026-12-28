package brainout.esp;

/**
 * Java agent entry point. Loaded via:
 *   -javaagent:brainout-esp.jar[=path/to/config.properties]
 *
 * On load it spins up the overlay on a daemon thread. The overlay reads the
 * game's live state through reflection, so no game classes are needed at
 * compile time.
 *
 * Diagnostics: every load writes esp-debug.log next to the config file;
 * if the bridge cannot initialize the agent, shows a short dialog so the
 * failure is visible instead of silent.
 */
public class Agent
{
    public static void premain(String args, java.lang.instrument.Instrumentation inst)
    {
        start(args);
    }

    public static void agentmain(String args, java.lang.instrument.Instrumentation inst)
    {
        start(args);
    }

    private static void start(final String args)
    {
        final String configPath = (args != null && !args.trim().isEmpty())
                ? args.trim() : "config.properties";
        final String logPath = logPathFor(configPath);

        Thread t = new Thread(() ->
        {
            try
            {
                EspConfig cfg = EspConfig.load(configPath);
                GameBridge bridge = new GameBridge(cfg, logPath);
                bridge.init();

                if (!bridge.isReady())
                {
                    javax.swing.SwingUtilities.invokeLater(() ->
                            javax.swing.JOptionPane.showMessageDialog(null,
                                    "ESP: game classes were not found (readiness issue).\n" +
                                    "Check esp-debug.log next to this config.\n" +
                                    "If the game was rebuilt or renamed, the classes in\n" +
                                    "the friend's fork may differ — see README.",
                                    "BrainOut ESP",
                                    javax.swing.JOptionPane.WARNING_MESSAGE));
                }

                EspOverlay overlay = new EspOverlay(cfg, bridge);
                overlay.start();

                if (cfg.itemsAutoOpen)
                {
                    javax.swing.SwingUtilities.invokeLater(() ->
                    {
                        try
                        {
                            ItemsGui gui = new ItemsGui(bridge);
                            gui.setLocationRelativeTo(null);
                            gui.setVisible(true);
                        }
                        catch (Throwable t3)
                        {
                            t3.printStackTrace();
                        }
                    });
                }
            }
            catch (Throwable t2)
            {
                try
                {
                    javax.swing.SwingUtilities.invokeLater(() ->
                            javax.swing.JOptionPane.showMessageDialog(null,
                                    "ESP failed to start:\n" + t2.getMessage(),
                                    "BrainOut ESP",
                                    javax.swing.JOptionPane.ERROR_MESSAGE));
                }
                catch (Throwable ignored) { }
                t2.printStackTrace();
            }
        }, "brainout-esp");
        t.setDaemon(true);
        t.start();
    }

    private static String logPathFor(String configPath)
    {
        try
        {
            java.io.File f = new java.io.File(configPath);
            String parent = f.getParentFile() == null ? "." : f.getParentFile().getAbsolutePath();
            return parent + java.io.File.separator + "esp-debug.log";
        }
        catch (Throwable ignored)
        {
            return "esp-debug.log";
        }
    }
}
