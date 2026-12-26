package maclike;

import javax.swing.*;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * MacLike —— 把 macOS 的显示与护眼体验，带到 Windows。
 *
 * 命令行：
 *   MacLike.exe                 打开设置窗口并常驻托盘
 *   MacLike.exe --minimized     只驻留托盘（开机自启用）
 *   MacLike.exe --dry-run       只计算并写日志，不实际改变屏幕（调试用，1 秒后退出）
 *   MacLike.exe --version / --help
 */
public final class MacLike {
    public static final String VERSION = "0.1.0";
    private static final Logger LOG = Logger.getLogger("MacLike");

    private static FileChannel lockChannel;
    private static FileLock instanceLock;

    public static void main(String[] args) {
        boolean minimized = false;
        boolean dryRun = false;
        for (String a : args) {
            switch (a) {
                case "--minimized":
                    minimized = true;
                    break;
                case "--dry-run":
                    dryRun = true;
                    break;
                case "--version":
                case "-v":
                    System.out.println("MacLike " + VERSION);
                    return;
                case "--help":
                case "-h":
                    System.out.println(help());
                    return;
                default:
                    break;
            }
        }

        if (!dryRun && !acquireSingleInstance()) {
            if (!minimized) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                        "MacLike 已在运行，请查看系统托盘（右下角）里的月亮图标。",
                        "MacLike", JOptionPane.INFORMATION_MESSAGE));
            }
            return;
        }

        setupLogging();
        LOG.info("MacLike " + VERSION + " 启动 " + java.util.Arrays.toString(args));

        Config cfg = Config.load();
        cfg.autostart = Startup.isEnabled();

        if (!dryRun) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            try {
                Overlay.start();
            } catch (Throwable t) {
                LOG.log(Level.SEVERE, "覆盖层启动失败", t);
            }
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    Overlay.hide();
                } catch (Throwable ignored) {
                }
            }, "MacLike-Shutdown"));
        }

        Engine.dryRun = dryRun;
        Engine engine = new Engine(cfg);
        engine.start();

        if (dryRun) {
            try {
                Thread.sleep(1500);
            } catch (InterruptedException ignored) {
            }
            System.exit(0);
        }

        try {
            Tray.install(engine, cfg);
        } catch (Throwable t) {
            LOG.log(Level.WARNING, "托盘初始化失败: " + t, t);
        }
        if (!minimized) {
            SettingsFrame.open(engine, cfg);
        }
    }

    private static boolean acquireSingleInstance() {
        try {
            Path dir = Config.DIR;
            Files.createDirectories(dir);
            lockChannel = FileChannel.open(dir.resolve("instance.lock"), StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE);
            instanceLock = lockChannel.tryLock();
            return instanceLock != null;
        } catch (Exception e) {
            return true;
        }
    }

    private static void setupLogging() {
        try {
            Files.createDirectories(Config.DIR);
            LOG.setUseParentHandlers(false);
            FileHandler fh = new FileHandler(Config.DIR.resolve("maclike.log").toString(), 1_000_000, 3, true);
            fh.setEncoding("UTF-8");
            fh.setFormatter(new SimpleFormatter());
            LOG.addHandler(fh);
            LOG.setLevel(Level.INFO);
        } catch (Exception e) {
            System.err.println("[MacLike] 日志初始化失败: " + e);
        }
    }

    private static String help() {
        return String.join(System.lineSeparator(),
                "MacLike " + VERSION + " — 把 macOS 的显示与护眼体验，带到 Windows",
                "",
                "用法：MacLike [选项]",
                "  --minimized   启动后只驻留系统托盘，不弹设置窗口（开机自启用）",
                "  --dry-run     只计算并写日志，不改屏幕（调试）",
                "  --version     显示版本",
                "  --help        显示本帮助",
                "",
                "配置文件：%APPDATA%\\MacLike\\config.properties",
                "日志：    %APPDATA%\\MacLike\\maclike.log");
    }
}
