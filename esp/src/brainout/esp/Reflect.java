package brainout.esp;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Small reflection helpers. Everything is done reflectively on purpose:
 * the ESP must not have a compile-time dependency on the game (BrainOut) or
 * LibGDX/LWJGL, so it keeps working when the friend's fork changes class names
 * slightly. Every call swallows exceptions and returns null on failure.
 */
public final class Reflect
{
    private Reflect() {}

    public static Class<?> classForName(String name)
    {
        try
        {
            return Class.forName(name);
        }
        catch (Throwable t)
        {
            return null;
        }
    }

    public static Object getStaticField(Class<?> clazz, String name)
    {
        try
        {
            Field f = clazz.getField(name);
            f.setAccessible(true);
            return f.get(null);
        }
        catch (Throwable t)
        {
            return null;
        }
    }

    public static Object callStatic(Class<?> clazz, String method, Class<?>[] paramTypes, Object... args)
    {
        try
        {
            Method m = clazz.getMethod(method, paramTypes);
            m.setAccessible(true);
            return m.invoke(null, args);
        }
        catch (Throwable t)
        {
            return null;
        }
    }

    public static Object call(Object obj, String method, Class<?>[] paramTypes, Object... args)
    {
        if (obj == null) return null;
        try
        {
            Method m = obj.getClass().getMethod(method, paramTypes);
            m.setAccessible(true);
            return m.invoke(obj, args);
        }
        catch (Throwable t)
        {
            return null;
        }
    }

    /** Read a (possibly inherited) field. Returns null on any failure. */
    public static Object getField(Object obj, String name)
    {
        if (obj == null) return null;
        Class<?> c = obj.getClass();
        while (c != null)
        {
            try
            {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(obj);
            }
            catch (NoSuchFieldException e)
            {
                c = c.getSuperclass();
            }
            catch (Throwable t)
            {
                return null;
            }
        }
        return null;
    }

    public static Object newInstance(Class<?> clazz, Class<?>[] paramTypes, Object... args)
    {
        try
        {
            return clazz.getConstructor(paramTypes).newInstance(args);
        }
        catch (Throwable t)
        {
            return null;
        }
    }

    public static Object newVector3(float x, float y, float z)
    {
        try
        {
            // referenced only by name so the agent has no compile-time dep on LibGDX
            Class<?> v = classForName("com.badlogic.gdx.math.Vector3");
            if (v == null) return null;
            return v.getConstructor(float.class, float.class, float.class).newInstance(x, y, z);
        }
        catch (Throwable t)
        {
            return null;
        }
    }
}
