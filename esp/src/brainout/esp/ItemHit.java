package brainout.esp;

/** A matching ItemData (storage) on the map, found by {@link GameBridge#scanItems()}. */
public class ItemHit
{
    public final float worldX;
    public final float worldY;
    /** Distance from the local player in world units; -1 if not yet known. */
    public final double distance;
    /** Display name of the searched item (as shown in the marker label). */
    public final String name;
    /** Total amount of the searched item inside this container. */
    public final int amount;

    public ItemHit(float worldX, float worldY, double distance, String name, int amount)
    {
        this.worldX = worldX;
        this.worldY = worldY;
        this.distance = distance;
        this.name = name;
        this.amount = amount;
    }
}
