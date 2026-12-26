package maclike;

/**
 * 开机自启动（HKCU\...\Run）。
 */
public final class Startup {
    private static final String RUN = "Software\\Microsoft\\Windows\\CurrentVersion\\Run";
    private static final String NAME = "MacLike";

    private Startup() {
    }

    public static boolean isEnabled() {
        return Reg.getString(Reg.HKCU, RUN, NAME) != null;
    }

    public static String currentCommand() {
        return Reg.getString(Reg.HKCU, RUN, NAME);
    }

    public static boolean set(boolean on) {
        if (on) {
            return Reg.setString(Reg.HKCU, RUN, NAME, selfCommand());
        }
        return Reg.deleteValue(Reg.HKCU, RUN, NAME);
    }

    /** 当前可执行文件路径 + --minimized（jpackage 启动器优先）。 */
    public static String selfCommand() {
        String exe = System.getProperty("jpackage.app-path");
        if (exe == null || exe.isBlank()) {
            exe = ProcessHandle.current().info().command().orElse("MacLike.exe");
        }
        return "\"" + exe + "\" --minimized";
    }
}
