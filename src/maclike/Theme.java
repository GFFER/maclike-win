package maclike;

import java.lang.foreign.*;
import java.lang.invoke.*;

/**
 * macOS「自动外观」在 Windows 上的等价物：
 * 写 Themes\Personalize\AppsUseLightTheme / SystemUsesLightTheme，并广播 WM_SETTINGCHANGE("ImmersiveColorSet")。
 */
public final class Theme {
    private static final String PERSONALIZE = "Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize";
    private static final int WM_SETTINGCHANGE = 0x001A;
    private static final int SMTO_ABORTIFHUNG = 0x0002;

    private static final MethodHandle SEND_MESSAGE_TIMEOUT;

    static {
        try {
            SEND_MESSAGE_TIMEOUT = Win.downcall(Win.USER32, "SendMessageTimeoutW", FunctionDescriptor.of(
                    ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG,
                    ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        } catch (Throwable t) {
            throw new ExceptionInInitializerError(t);
        }
    }

    private Theme() {
    }

    /** true = 当前为深色外观。 */
    public static boolean isDark() {
        return Reg.getDword(Reg.HKCU, PERSONALIZE, "AppsUseLightTheme", 1) == 0;
    }

    /** 切换 Windows 应用/系统外观（0=深色，1=浅色）并通知外壳。 */
    public static boolean setDark(boolean dark) {
        int v = dark ? 0 : 1;
        boolean a = Reg.setDword(Reg.HKCU, PERSONALIZE, "AppsUseLightTheme", v);
        boolean b = Reg.setDword(Reg.HKCU, PERSONALIZE, "SystemUsesLightTheme", v);
        broadcast();
        return a && b;
    }

    private static void broadcast() {
        try (Arena a = Arena.ofConfined()) {
            MemorySegment msg = Win.wstr(a, "ImmersiveColorSet");
            MemorySegment res = a.allocate(8);
            Win.l(SEND_MESSAGE_TIMEOUT, MemorySegment.ofAddress(0xFFFFL), WM_SETTINGCHANGE, 0L, msg,
                    SMTO_ABORTIFHUNG, 2000, res);
        } catch (Throwable ignored) {
            // 广播失败不影响注册表已经写入
        }
    }
}
