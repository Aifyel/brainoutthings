package brainout.esp;

/** One tracked entity, produced by {@link GameBridge}. */
public class PlayerInfo
{
    public final float worldX;
    public final float worldY;
    public final String name;
    public final boolean local;   // is this the player running the cheat
    public final boolean enemy;   // on a different team than local player
    public final boolean zombie;  // flagged as bot / zombie-team / no remote client
    public final boolean teammate;
    /** true = render as a plain green square (mines/zombies), no label or line */
    public final boolean greenOnly;

    public PlayerInfo(float worldX, float worldY, String name,
                      boolean local, boolean enemy, boolean zombie, boolean teammate)
    {
        this(worldX, worldY, name, local, enemy, zombie, teammate, false);
    }

    public PlayerInfo(float worldX, float worldY, String name,
                      boolean local, boolean enemy, boolean zombie, boolean teammate,
                      boolean greenOnly)
    {
        this.worldX = worldX;
        this.worldY = worldY;
        this.name = name;
        this.local = local;
        this.enemy = enemy;
        this.zombie = zombie;
        this.teammate = teammate;
        this.greenOnly = greenOnly;
    }
}
