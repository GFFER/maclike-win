package maclike;

import java.lang.foreign.*;
import java.lang.invoke.*;
import java.nio.charset.StandardCharsets;

/**
 * Thin Win32 bridge built on the Java 22+ Foreign Function &amp; Memory API.
 * No JNI, no JNA, no native compiler required.
 */
public final class Win {
    public static final Linker LINKER = Linker.nativeLinker();
    public static final SymbolLookup USER32 = SymbolLookup.libraryLookup("user32", Arena.global());
    public static final SymbolLookup GDI32 = SymbolLookup.libraryLookup("gdi32", Arena.global());
    public static final SymbolLookup KERNEL32 = SymbolLookup.libraryLookup("kernel32", Arena.global());
    public static final SymbolLookup ADVAPI32 = SymbolLookup.libraryLookup("advapi32", Arena.global());

    private Win() {
    }

    public static MethodHandle downcall(SymbolLookup lib, String name, FunctionDescriptor fd) {
        return LINKER.downcallHandle(
                lib.find(name).orElseThrow(() -> new IllegalStateException("Win32 API not found: " + name)), fd);
    }

    /** UTF-16LE, null-terminated wide string allocated in the given arena. */
    public static MemorySegment wstr(Arena arena, String s) {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_16LE);
        MemorySegment seg = arena.allocate(bytes.length + 2L);
        MemorySegment.copy(bytes, 0, seg, ValueLayout.JAVA_BYTE, 0, bytes.length);
        seg.set(ValueLayout.JAVA_SHORT, bytes.length, (short) 0);
        return seg;
    }

    public static int i(MethodHandle mh, Object... args) {
        try {
            return ((Number) mh.invokeWithArguments(args)).intValue();
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }

    public static long l(MethodHandle mh, Object... args) {
        try {
            return ((Number) mh.invokeWithArguments(args)).longValue();
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }

    public static short s(MethodHandle mh, Object... args) {
        try {
            return ((Number) mh.invokeWithArguments(args)).shortValue();
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }

    public static MemorySegment p(MethodHandle mh, Object... args) {
        try {
            return (MemorySegment) mh.invokeWithArguments(args);
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }
}
