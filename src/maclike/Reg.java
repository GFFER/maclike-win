package maclike;

import java.lang.foreign.*;
import java.lang.invoke.*;

/**
 * Minimal registry helper (advapi32) built on FFM.
 */
public final class Reg {
    public static final MemorySegment HKCU = MemorySegment.ofAddress(0xFFFFFFFF80000001L);
    public static final MemorySegment HKLM = MemorySegment.ofAddress(0xFFFFFFFF80000002L);

    private static final int KEY_QUERY_VALUE = 0x0001;
    private static final int KEY_SET_VALUE = 0x0002;
    private static final int KEY_READ = 0x20019;
    private static final int REG_SZ = 1;
    private static final int REG_DWORD = 4;

    private static final MethodHandle REG_OPEN;
    private static final MethodHandle REG_CREATE;
    private static final MethodHandle REG_SET;
    private static final MethodHandle REG_QUERY;
    private static final MethodHandle REG_CLOSE;

    static {
        try {
            REG_OPEN = Win.downcall(Win.ADVAPI32, "RegOpenKeyExW", FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
            REG_CREATE = Win.downcall(Win.ADVAPI32, "RegCreateKeyExW", FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS));
            REG_SET = Win.downcall(Win.ADVAPI32, "RegSetValueExW", FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
            REG_QUERY = Win.downcall(Win.ADVAPI32, "RegQueryValueExW", FunctionDescriptor.of(
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
            REG_CLOSE = Win.downcall(Win.ADVAPI32, "RegCloseKey",
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        } catch (Throwable t) {
            throw new ExceptionInInitializerError(t);
        }
    }

    private Reg() {
    }

    private static MemorySegment open(MemorySegment root, String sub, int sam) {
        try (Arena a = Arena.ofConfined()) {
            MemorySegment subSeg = Win.wstr(a, sub);
            MemorySegment out = a.allocate(8);
            int r = Win.i(REG_OPEN, root, subSeg, 0, sam, out);
            if (r != 0) {
                return null;
            }
            return out.get(ValueLayout.ADDRESS, 0);
        }
    }

    private static MemorySegment create(MemorySegment root, String sub, int sam) {
        try (Arena a = Arena.ofConfined()) {
            MemorySegment subSeg = Win.wstr(a, sub);
            MemorySegment out = a.allocate(8);
            int r = Win.i(REG_CREATE, root, subSeg, 0, MemorySegment.NULL, 0, sam, MemorySegment.NULL,
                    out, MemorySegment.NULL);
            if (r != 0) {
                return null;
            }
            return out.get(ValueLayout.ADDRESS, 0);
        }
    }

    public static int getDword(MemorySegment root, String sub, String name, int def) {
        MemorySegment h = open(root, sub, KEY_READ);
        if (h == null) {
            return def;
        }
        try (Arena a = Arena.ofConfined()) {
            MemorySegment nameSeg = Win.wstr(a, name);
            MemorySegment data = a.allocate(4);
            MemorySegment sz = a.allocate(4);
            sz.set(ValueLayout.JAVA_INT, 0, 4);
            int r = Win.i(REG_QUERY, h, nameSeg, MemorySegment.NULL, MemorySegment.NULL, data, sz);
            Win.i(REG_CLOSE, h);
            if (r != 0) {
                return def;
            }
            return data.get(ValueLayout.JAVA_INT, 0);
        }
    }

    public static boolean setDword(MemorySegment root, String sub, String name, int value) {
        MemorySegment h = create(root, sub, KEY_SET_VALUE);
        if (h == null) {
            return false;
        }
        try (Arena a = Arena.ofConfined()) {
            MemorySegment nameSeg = Win.wstr(a, name);
            MemorySegment data = a.allocate(4);
            data.set(ValueLayout.JAVA_INT, 0, value);
            int r = Win.i(REG_SET, h, nameSeg, 0, REG_DWORD, data, 4);
            Win.i(REG_CLOSE, h);
            return r == 0;
        }
    }

    public static String getString(MemorySegment root, String sub, String name) {
        MemorySegment h = open(root, sub, KEY_READ);
        if (h == null) {
            return null;
        }
        try (Arena a = Arena.ofConfined()) {
            MemorySegment nameSeg = Win.wstr(a, name);
            MemorySegment data = a.allocate(4096);
            MemorySegment sz = a.allocate(4);
            sz.set(ValueLayout.JAVA_INT, 0, 4096);
            int r = Win.i(REG_QUERY, h, nameSeg, MemorySegment.NULL, MemorySegment.NULL, data, sz);
            Win.i(REG_CLOSE, h);
            if (r != 0) {
                return null;
            }
            int n = Math.min(sz.get(ValueLayout.JAVA_INT, 0), 4096);
            byte[] bytes = new byte[n];
            MemorySegment.copy(data, ValueLayout.JAVA_BYTE, 0, bytes, 0, n);
            String s = new String(bytes, java.nio.charset.StandardCharsets.UTF_16LE);
            int zero = s.indexOf('\0');
            return zero >= 0 ? s.substring(0, zero) : s;
        }
    }

    public static boolean setString(MemorySegment root, String sub, String name, String value) {
        MemorySegment h = create(root, sub, KEY_SET_VALUE);
        if (h == null) {
            return false;
        }
        try (Arena a = Arena.ofConfined()) {
            MemorySegment nameSeg = Win.wstr(a, name);
            MemorySegment data = Win.wstr(a, value);
            long cb = value.getBytes(java.nio.charset.StandardCharsets.UTF_16LE).length + 2L;
            int r = Win.i(REG_SET, h, nameSeg, 0, REG_SZ, data, (int) cb);
            Win.i(REG_CLOSE, h);
            return r == 0;
        }
    }

    private static final MethodHandle REG_DELETE;
    static {
        try {
            REG_DELETE = Win.downcall(Win.ADVAPI32, "RegDeleteValueW",
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        } catch (Throwable t) {
            throw new ExceptionInInitializerError(t);
        }
    }

    public static boolean deleteValue(MemorySegment root, String sub, String name) {
        MemorySegment h = open(root, sub, KEY_SET_VALUE);
        if (h == null) {
            return false;
        }
        try (Arena a = Arena.ofConfined()) {
            MemorySegment nameSeg = Win.wstr(a, name);
            int r = Win.i(REG_DELETE, h, nameSeg);
            Win.i(REG_CLOSE, h);
            return r == 0;
        }
    }
}
