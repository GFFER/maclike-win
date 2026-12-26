package maclike;

import java.lang.foreign.*;
import java.lang.invoke.*;

/**
 * A click-through, always-on-top, per-pixel-dimmed color veil built as a Win32 layered window.
 *
 * Why not gamma ramps? {@code SetDeviceGammaRamp} is refused by many display drivers and by
 * remote/virtual sessions (tested: returns 0 here). A layered overlay window works everywhere.
 */
public final class Overlay {
    private static final int WS_POPUP = 0x80000000;
    private static final int WS_EX_LAYERED = 0x00080000;
    private static final int WS_EX_TRANSPARENT = 0x00000020;
    private static final int WS_EX_TOPMOST = 0x00000008;
    private static final int WS_EX_TOOLWINDOW = 0x00000080;
    private static final int WS_EX_NOACTIVATE = 0x08000000;
    private static final int LWA_ALPHA = 0x2;
    private static final int SM_XVIRTUALSCREEN = 76;
    private static final int SM_YVIRTUALSCREEN = 77;
    private static final int SM_CXVIRTUALSCREEN = 78;
    private static final int SM_CYVIRTUALSCREEN = 79;
    private static final int SW_SHOWNOACTIVATE = 4;
    private static final int SW_HIDE = 0;
    private static final int SWP_NOSIZE = 0x1;
    private static final int SWP_NOMOVE = 0x2;
    private static final int SWP_NOACTIVATE = 0x10;
    private static final int WM_ERASEBKGND = 0x0014;
    private static final int WM_NCHITTEST = 0x0084;
    private static final int HTTRANSPARENT = -1;

    private static final MethodHandle GET_METRICS;
    private static final MethodHandle REGISTER_CLASS;
    private static final MethodHandle CREATE_WINDOW;
    private static final MethodHandle SET_LAYERED;
    private static final MethodHandle SHOW_WINDOW;
    private static final MethodHandle SET_WINDOW_POS;
    private static final MethodHandle INVALIDATE_RECT;
    private static final MethodHandle GET_MESSAGE;
    private static final MethodHandle TRANSLATE_MESSAGE;
    private static final MethodHandle DISPATCH_MESSAGE;
    private static final MethodHandle DEF_WINDOW_PROC;
    private static final MethodHandle GET_MODULE_HANDLE;
    private static final MethodHandle CREATE_SOLID_BRUSH;
    private static final MethodHandle DELETE_OBJECT;
    private static final MethodHandle FILL_RECT;
    private static final MethodHandle GET_CLIENT_RECT;
    private static final MethodHandle KERNEL32_GET_LAST_ERROR;
    private static final MemorySegment WNDPROC_STUB;

    static {
        try {
            FunctionDescriptor i_i = FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT);
            GET_METRICS = Win.downcall(Win.USER32, "GetSystemMetrics", i_i);
            REGISTER_CLASS = Win.downcall(Win.USER32, "RegisterClassW",
                    FunctionDescriptor.of(ValueLayout.JAVA_SHORT, ValueLayout.ADDRESS));
            CREATE_WINDOW = Win.downcall(Win.USER32, "CreateWindowExW", FunctionDescriptor.of(
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
            SET_LAYERED = Win.downcall(Win.USER32, "SetLayeredWindowAttributes",
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                            ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
            SHOW_WINDOW = Win.downcall(Win.USER32, "ShowWindow",
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
            SET_WINDOW_POS = Win.downcall(Win.USER32, "SetWindowPos",
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                            ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                            ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
            INVALIDATE_RECT = Win.downcall(Win.USER32, "InvalidateRect",
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                            ValueLayout.JAVA_INT));
            GET_MESSAGE = Win.downcall(Win.USER32, "GetMessageW", FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
            TRANSLATE_MESSAGE = Win.downcall(Win.USER32, "TranslateMessage",
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
            DISPATCH_MESSAGE = Win.downcall(Win.USER32, "DispatchMessageW",
                    FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
            DEF_WINDOW_PROC = Win.downcall(Win.USER32, "DefWindowProcW", FunctionDescriptor.of(
                    ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));
            GET_MODULE_HANDLE = Win.downcall(Win.KERNEL32, "GetModuleHandleW",
                    FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
            CREATE_SOLID_BRUSH = Win.downcall(Win.GDI32, "CreateSolidBrush",
                    FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
            DELETE_OBJECT = Win.downcall(Win.GDI32, "DeleteObject",
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
            FILL_RECT = Win.downcall(Win.USER32, "FillRect", FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
            GET_CLIENT_RECT = Win.downcall(Win.USER32, "GetClientRect",
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
            KERNEL32_GET_LAST_ERROR = Win.downcall(Win.KERNEL32, "GetLastError",
                    FunctionDescriptor.of(ValueLayout.JAVA_INT));

            MethodHandle wp = MethodHandles.lookup().findStatic(Overlay.class, "wndProc",
                    MethodType.methodType(long.class, MemorySegment.class, int.class, long.class, long.class));
            WNDPROC_STUB = Win.LINKER.upcallStub(wp, FunctionDescriptor.of(ValueLayout.JAVA_LONG,
                    ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG), Arena.global());
        } catch (Throwable t) {
            throw new ExceptionInInitializerError(t);
        }
    }

    private static final Object LOCK = new Object();
    private static volatile long hwnd = 0L;
    private static volatile long brush = 0L;
    private static volatile int alpha = 0;
    private static volatile int lastR = -1, lastG = -1, lastB = -1;
    private static volatile int lastW = -1, lastH = -1, lastX = -99999, lastY = -99999;
    private static volatile boolean shown = false;
    private static volatile boolean started = false;

    private Overlay() {
    }

    public static void start() {
        synchronized (LOCK) {
            if (started) {
                return;
            }
            started = true;
        }
        Thread t = new Thread(Overlay::pump, "MacLike-Overlay");
        t.setDaemon(true);
        t.start();
        long deadline = System.currentTimeMillis() + 5000L;
        while (hwnd == 0L && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public static boolean isReady() {
        return hwnd != 0L;
    }

    private static void pump() {
        try {
            createWindow();
            try (Arena arena = Arena.ofConfined()) {
                MemorySegment msg = arena.allocate(64);
                while (true) {
                    int r = Win.i(GET_MESSAGE, msg, MemorySegment.NULL, 0, 0);
                    if (r <= 0) {
                        break;
                    }
                    Win.i(TRANSLATE_MESSAGE, msg);
                    Win.l(DISPATCH_MESSAGE, msg);
                }
            }
        } catch (Throwable t) {
            System.err.println("[MacLike] overlay pump stopped: " + t);
        }
    }

    private static void createWindow() {
        try (Arena arena = Arena.ofConfined()) {
            int vw = Win.i(GET_METRICS, SM_CXVIRTUALSCREEN);
            int vh = Win.i(GET_METRICS, SM_CYVIRTUALSCREEN);
            MemorySegment className = Win.wstr(arena, "MacLikeOverlayWindow");
            MemorySegment wc = arena.allocate(72);
            wc.set(ValueLayout.ADDRESS, 8, WNDPROC_STUB); // lpfnWndProc
            MemorySegment hInst = Win.p(GET_MODULE_HANDLE, MemorySegment.NULL);
            wc.set(ValueLayout.ADDRESS, 24, hInst); // hInstance
            wc.set(ValueLayout.ADDRESS, 64, className); // lpszClassName
            short atom = Win.s(REGISTER_CLASS, wc);
            if (atom == 0) {
                System.err.println("[MacLike] RegisterClassW failed: " + Win.l(KERNEL32_GET_LAST_ERROR));
            }
            int exStyle = WS_EX_LAYERED | WS_EX_TRANSPARENT | WS_EX_TOPMOST | WS_EX_TOOLWINDOW | WS_EX_NOACTIVATE;
            MemorySegment title = Win.wstr(arena, "MacLike Overlay");
            MemorySegment h = Win.p(CREATE_WINDOW, exStyle, className, title, WS_POPUP,
                    0, 0, Math.max(vw, 1), Math.max(vh, 1),
                    MemorySegment.NULL, MemorySegment.NULL, hInst, MemorySegment.NULL);
            hwnd = h.address();
            Win.i(SET_LAYERED, h, 0, 0, LWA_ALPHA);
            if (hwnd == 0L) {
                System.err.println("[MacLike] CreateWindowExW failed: " + Win.l(KERNEL32_GET_LAST_ERROR));
            }
        }
    }

    /**
     * Paints a translucent veil (RGB 0..255, alpha 0..255) across the whole virtual desktop.
     * alpha &lt;= 0 hides the veil completely.
     */
    public static void apply(int r, int g, int b, int a) {
        long h = hwnd;
        if (h == 0L) {
            return;
        }
        synchronized (LOCK) {
            if (a <= 0) {
                if (shown) {
                    Win.i(SHOW_WINDOW, MemorySegment.ofAddress(h), SW_HIDE);
                    shown = false;
                }
                alpha = 0;
                return;
            }
            a = Math.min(a, 255);
            if (r != lastR || g != lastG || b != lastB) {
                long nb = Win.p(CREATE_SOLID_BRUSH, (r & 0xFF) | ((g & 0xFF) << 8) | ((b & 0xFF) << 16)).address();
                long old = brush;
                brush = nb;
                if (old != 0L) {
                    Win.i(DELETE_OBJECT, MemorySegment.ofAddress(old));
                }
                lastR = r;
                lastG = g;
                lastB = b;
                Win.i(INVALIDATE_RECT, MemorySegment.ofAddress(h), MemorySegment.NULL, 1);
            }
            int w = Win.i(GET_METRICS, SM_CXVIRTUALSCREEN);
            int hh = Win.i(GET_METRICS, SM_CYVIRTUALSCREEN);
            int x = Win.i(GET_METRICS, SM_XVIRTUALSCREEN);
            int y = Win.i(GET_METRICS, SM_YVIRTUALSCREEN);
            int flags = SWP_NOACTIVATE;
            if (w == lastW && hh == lastH) {
                flags |= SWP_NOSIZE;
            }
            if (x == lastX && y == lastY) {
                flags |= SWP_NOMOVE;
            }
            Win.i(SET_WINDOW_POS, MemorySegment.ofAddress(h), MemorySegment.ofAddress(-1L), x, y,
                    Math.max(w, 1), Math.max(hh, 1), flags);
            lastW = w;
            lastH = hh;
            lastX = x;
            lastY = y;
            if (alpha != a) {
                Win.i(SET_LAYERED, MemorySegment.ofAddress(h), 0, a, LWA_ALPHA);
                alpha = a;
            }
            if (!shown) {
                Win.i(SHOW_WINDOW, MemorySegment.ofAddress(h), SW_SHOWNOACTIVATE);
                shown = true;
            }
        }
    }

    public static void hide() {
        apply(0, 0, 0, 0);
    }

    static long wndProc(MemorySegment hwndSeg, int msg, long wparam, long lparam) {
        try {
            switch (msg) {
                case WM_ERASEBKGND: {
                    long b = brush;
                    if (b != 0L && wparam != 0L) {
                        try (Arena a = Arena.ofConfined()) {
                            MemorySegment rc = a.allocate(16);
                            Win.i(GET_CLIENT_RECT, hwndSeg, rc);
                            Win.i(FILL_RECT, MemorySegment.ofAddress(wparam), rc, MemorySegment.ofAddress(b));
                        }
                    }
                    return 1L;
                }
                case WM_NCHITTEST:
                    return HTTRANSPARENT;
                default:
                    return Win.l(DEF_WINDOW_PROC, hwndSeg, msg, wparam, lparam);
            }
        } catch (Throwable t) {
            return 0L;
        }
    }
}
