package brainout.esp;

/** A mine ("клеймор") found on the map, highlighted by the overlay. */
public class MineHit
{
    public final float worldX;
    public final float worldY;

    public MineHit(float worldX, float worldY)
    {
        this.worldX = worldX;
        this.worldY = worldY;
    }
}
