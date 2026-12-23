package brainout.esp;

import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;

import java.io.File;

/**
 * Standalone launcher (Main-Class) that injects the agent into a running
 * BrainOut client at runtime, without editing the launch script.
 *
 * Usage:
 *   java --add-modules jdk.attach -cp brainout-esp.jar brainout.esp.Injector
 *        -> lists running JVMs, pick the BrainOut one
 *   java --add-modules jdk.attach -cp brainout-esp.jar brainout.esp.Injector <PID>
 *        -> injects into that PID
 *   java --add-modules jdk.attach -cp brainout-esp.jar brainout.esp.Injector <PID> <config>
 */
public class Injector
{
    public static void main(String[] args) throws Exception
    {
        String jar = new File(Injector.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI()).getPath();
        String cfg = (args.length > 1) ? args[1] : "config.properties";

        if (args.length == 0)
        {
            System.out.println("Running JVMs (find the BrainOut client):");
            for (VirtualMachineDescriptor d : VirtualMachine.list())
            {
                System.out.println("  " + d.id() + "  " + d.displayName());
            }
            System.out.println("\nThen run: java --add-modules jdk.attach -cp brainout-esp.jar " +
                    "brainout.esp.Injector <PID>");
            return;
        }

        String pid = args[0];
        System.out.println("Attaching to " + pid + " ...");
        VirtualMachine vm = VirtualMachine.attach(pid);
        try
        {
            vm.loadAgent(jar, cfg);
        }
        finally
        {
            vm.detach();
        }
        System.out.println("OK: agent loaded. The ESP overlay should appear over the game window.");
    }
}
