package brainout.esp;

import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;

import javax.swing.JOptionPane;
import java.awt.EventQueue;
import java.io.File;

/**
 * One-click runner: finds the running BrainOut client JVM, attaches the agent
 * to it, and shows a short status dialog. No console window output is needed
 * when launched via Run.vbs (windowless) — this class owns the only UI.
 *
 * Usage:
 *   java --add-modules jdk.attach -cp brainout-esp.jar brainout.esp.QuickRun [config.properties]
 */
public class QuickRun
{
    public static void main(String[] args)
    {
        try
        {
            String cfg = (args.length >= 1 && args[0] != null && !args[0].trim().isEmpty())
                    ? args[0].trim()
                    : "config.properties";
            final String jarPath = jarPath();

            VirtualMachine vm = null;
            long selfPid = -1;
            try { selfPid = ProcessHandle.current().pid(); } catch (Throwable ignored) { }
            String selfId = String.valueOf(selfPid);
            try
            {
                for (VirtualMachineDescriptor d : VirtualMachine.list())
                {
                    String name = d.displayName() == null ? "" : d.displayName();
                    String low = name.toLowerCase();

                    // skip QuickRun itself — its display name contains "brainout" too
                    if (selfId.equals(d.id())) continue;
                    if (low.contains("quickrun")) continue;

                    if (low.contains("brainout"))
                    {
                        try
                        {
                            vm = VirtualMachine.attach(d.id());
                            break;
                        }
                        catch (Exception ignored)
                        {
                            // skip this VM and try the next candidate
                        }
                    }
                }
            }
            catch (Exception ignored)
            {
                // attach can fail for sandboxed JVMs; show the raw list below
            }

            if (vm == null)
            {
                StringBuilder list = new StringBuilder();
                try
                {
                    for (VirtualMachineDescriptor d : VirtualMachine.list())
                    {
                        String name = d.displayName() == null ? "?" : d.displayName();
                        list.append("  ").append(d.id()).append("  ").append(name).append("\n");
                    }
                }
                catch (Exception ignored)
                {
                }

                show("Игра BrainOut не найдена.\n\n" +
                      "Запусти игру через Play.cmd, а затем повтори запуск.\n\n" +
                      "Запущенные JVM (ищите BrainOut):\n" +
                      (list.length() > 0 ? list : "  (список недоступен)"),
                      JOptionPane.WARNING_MESSAGE);
                return;
            }

            try
            {
                vm.loadAgent(jarPath, cfg);
            }
            finally
            {
                try { vm.detach(); } catch (Exception ignored) { }
            }

            show("ESP успешно внедрён в игру!\n\n" +
                 "Оверлей появится поверх окна игры.\n" +
                 "Окно «Поиск предметов» откроется автоматически\n" +
                 "его можно закрыть — игра продолжится.\n\n" +
                 "Если чего-то не хватает — открой esp-debug.log\n" +
                 "(включите diagnostic=true и перезапустите).",
                 JOptionPane.INFORMATION_MESSAGE);
        }
        catch (Exception e)
        {
            String hint = "";
            String msg = e.getMessage() == null ? "" : e.getMessage();
            if (msg.contains("java.instrument") || msg.contains("Module"))
            {
                hint = "\n\nПричина: целевая JVM не имеет модуля java.instrument " +
                       "в разрешённом графе (ограниченный --limit-modules или без него).\n" +
                       "Решение: запускайте игру через Способ 1 — -javaagent в Play.cmd:\n" +
                       "  java --add-modules java.instrument -javaagent:\"<jar>=config.properties\" -jar brainout.jar\n" +
                       "или запустите её без --limit-modules/--add-modules с перечнем модулей.";
            }
            show("Ошибка внедрения:\n" + msg + hint, JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String jarPath()
    {
        try
        {
            return new File(QuickRun.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getPath();
        }
        catch (Exception e)
        {
            return "brainout-esp.jar";
        }
    }

    private static void show(String msg, int messageType)
    {
        try
        {
            JOptionPane.showMessageDialog(null, msg, "BrainOut — чит-оверлей", messageType);
        }
        catch (Throwable t)
        {
            System.err.println(msg);
        }
    }
}
