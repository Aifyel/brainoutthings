package brainout.esp;

/**
 * Java agent entry points. Works both as:
 *   -javaagent:brainout-esp.jar[=path/to/config.properties]   (premain, add to launch)
 *   - attached at runtime via the Injector (agentmain)
 *
 * On load it spins up the overlay on a daemon thread. The overlay reads the
 * game's live state through reflection, so no game classes are needed at
 * compile time.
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

    private static void start(String args)
    {
        final String configPath = (args != null && !args.trim().isEmpty())
                ? args.trim() : "config.properties";

        Thread t = new Thread(() ->
        {
            try
            {
                EspConfig cfg = EspConfig.load(configPath);
                GameBridge bridge = new GameBridge(cfg);
                bridge.init();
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
                t2.printStackTrace();
            }
        }, "brainout-esp");
        t.setDaemon(true);
        t.start();
    }
}
