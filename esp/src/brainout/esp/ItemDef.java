package brainout.esp;

/** A single pickable item from the game's content list. */
public final class ItemDef
{
    public final String id;
    public final String name;

    public ItemDef(String id, String name)
    {
        this.id = id;
        this.name = name;
    }

    @Override
    public String toString()
    {
        return name;
    }
}
