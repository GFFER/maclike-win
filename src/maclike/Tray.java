package maclike;

import java.awt.*;
import java.awt.event.ItemListener;
import java.awt.image.BufferedImage;

/**
 * 系统托盘：所有开关都能在这里一键切换。
 */
public final class Tray {
    private static TrayIcon icon;
    private static CheckboxMenuItem enabledItem;
    private static CheckboxMenuItem nightItem;
    private static CheckboxMenuItem dimItem;
    private static CheckboxMenuItem themeItem;
    private static CheckboxMenuItem autostartItem;

    private Tray() {
    }

    public static void install(Engine eng, Config cfg) throws AWTException {
        if (!SystemTray.isSupported()) {
            return;
        }
        PopupMenu menu = new PopupMenu();

        MenuItem open = new MenuItem("打开设置…");
        open.addActionListener(e -> SettingsFrame.open(eng, cfg));
        menu.add(open);
        menu.addSeparator();

        enabledItem = item("启用 MacLike（总开关）", cfg.enabled, e -> {
            cfg.enabled = enabledItem.getState();
            cfg.save();
            eng.kick();
        });
        nightItem = item("夜览 Night Shift", cfg.nightEnabled, e -> {
            cfg.nightEnabled = nightItem.getState();
            cfg.save();
            eng.kick();
        });
        dimItem = item("节律亮度", cfg.dimEnabled, e -> {
            cfg.dimEnabled = dimItem.getState();
            cfg.save();
            eng.kick();
        });
        themeItem = item("自动深浅色", cfg.autoTheme, e -> {
            cfg.autoTheme = themeItem.getState();
            cfg.save();
            eng.kick();
        });
        menu.add(enabledItem);
        menu.add(nightItem);
        menu.add(dimItem);
        menu.add(themeItem);
        menu.addSeparator();

        autostartItem = item("开机自启动", cfg.autostart, e -> {
            cfg.autostart = autostartItem.getState();
            cfg.save();
            boolean ok = Startup.set(cfg.autostart);
            if (!ok) {
                autostartItem.setState(!cfg.autostart);
                cfg.autostart = autostartItem.getState();
                cfg.save();
            }
        });
        menu.add(autostartItem);
        menu.addSeparator();

        MenuItem about = new MenuItem("关于 MacLike");
        about.addActionListener(e -> showAbout());
        menu.add(about);

        MenuItem exit = new MenuItem("退出");
        exit.addActionListener(e -> {
            eng.stop();
            try {
                Overlay.hide();
            } catch (Throwable ignored) {
            }
            System.exit(0);
        });
        menu.add(exit);

        icon = new TrayIcon(makeIcon(), "MacLike · 夜览 / 节律亮度 / 自动深浅色", menu);
        icon.setImageAutoSize(true);
        icon.addActionListener(e -> SettingsFrame.open(eng, cfg));
        SystemTray.getSystemTray().add(icon);
        sync(cfg);
    }

    public static void sync(Config cfg) {
        if (icon == null) {
            return;
        }
        enabledItem.setState(cfg.enabled);
        nightItem.setState(cfg.nightEnabled);
        dimItem.setState(cfg.dimEnabled);
        themeItem.setState(cfg.autoTheme);
        autostartItem.setState(cfg.autostart);
    }

    private static CheckboxMenuItem item(String label, boolean state, ItemListener l) {
        CheckboxMenuItem mi = new CheckboxMenuItem(label, state);
        mi.addItemListener(l);
        return mi;
    }

    private static void showAbout() {
        String msg = "<html><body style='width:280px'>"
                + "<h3 style='margin:0'>MacLike " + MacLike.VERSION + "</h3>"
                + "<p>把 macOS 的显示与护眼体验带到 Windows：<br/>"
                + "夜览（Night Shift）· 节律亮度 · 自动深浅色外观</p>"
                + "<p style='color:#666'>MIT License · 仅使用 Windows 自带 API，无联网、无遥测。</p>"
                + "</body></html>";
        javax.swing.SwingUtilities.invokeLater(() -> javax.swing.JOptionPane.showMessageDialog(
                null, msg, "关于 MacLike", javax.swing.JOptionPane.INFORMATION_MESSAGE));
    }

    /** 用代码画一个 32x32 的月牙图标（无需外部图片资源）。 */
    private static Image makeIcon() {
        int n = 32;
        BufferedImage img = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        GradientPaint gp = new GradientPaint(2, 2, new Color(0xFF, 0xC1, 0x6E), 30, 30, new Color(0xFF, 0x7A, 0x4C));
        g.setPaint(gp);
        g.fillOval(2, 4, 26, 26);
        g.setComposite(AlphaComposite.Clear);
        g.fillOval(12, 0, 24, 24);
        g.setComposite(AlphaComposite.SrcOver);
        g.setColor(new Color(0xFF, 0xE2, 0xB0));
        g.fillOval(23, 6, 4, 4);
        g.fillOval(20, 14, 2, 2);
        g.dispose();
        return img;
    }
}
