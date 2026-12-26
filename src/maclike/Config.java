package maclike;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Properties;

/**
 * 配置文件：%APPDATA%\MacLike\config.properties（UTF-8）。
 */
public final class Config {
    public static final Path DIR = Paths.get(System.getenv("APPDATA"), "MacLike");
    public static final Path FILE = DIR.resolve("config.properties");

    public boolean enabled = true;
    public boolean nightEnabled = true;   // 夜览 Night Shift
    public boolean dimEnabled = true;     // 节律亮度
    public boolean autoTheme = true;      // 自动深浅色
    public int nightStrength = 55;        // 0..100 夜览强度（暖色覆盖率）
    public int dayBrightness = 100;       // 60..100 白天亮度
    public int nightBrightness = 78;      // 50..100 夜间亮度
    public String scheduleMode = "auto";  // auto = 经纬度日出日落；fixed = 固定时间
    public String fixedSunset = "18:30";
    public String fixedSunrise = "06:30";
    public double lat = 39.90;
    public double lon = 116.40;
    public int transitionMinutes = 30;    // 日出/日落前后过渡时长
    public int tickSeconds = 30;          // 轮询间隔
    public boolean autostart = false;

    public static Config load() {
        Config c = new Config();
        try {
            if (!Files.exists(FILE)) {
                c.save();
                return c;
            }
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                p.load(r);
            }
            c.enabled = bool(p, "enabled", c.enabled);
            c.nightEnabled = bool(p, "night.enabled", c.nightEnabled);
            c.dimEnabled = bool(p, "dim.enabled", c.dimEnabled);
            c.autoTheme = bool(p, "auto.theme.enabled", c.autoTheme);
            c.nightStrength = clampInt(p, "night.strength", c.nightStrength, 0, 100);
            c.dayBrightness = clampInt(p, "brightness.day", c.dayBrightness, 60, 100);
            c.nightBrightness = clampInt(p, "brightness.night", c.nightBrightness, 50, 100);
            c.scheduleMode = p.getProperty("schedule.mode", c.scheduleMode).trim();
            c.fixedSunset = p.getProperty("schedule.sunset", c.fixedSunset).trim();
            c.fixedSunrise = p.getProperty("schedule.sunrise", c.fixedSunrise).trim();
            c.lat = clampDouble(p, "location.lat", c.lat, -90, 90);
            c.lon = clampDouble(p, "location.lon", c.lon, -180, 180);
            c.transitionMinutes = clampInt(p, "transition.minutes", c.transitionMinutes, 0, 120);
            c.tickSeconds = clampInt(p, "tick.seconds", c.tickSeconds, 5, 600);
            c.autostart = bool(p, "autostart", c.autostart);
        } catch (Exception e) {
            System.err.println("[MacLike] 读取配置失败，使用默认值: " + e);
        }
        return c;
    }

    public synchronized void save() {
        try {
            Files.createDirectories(DIR);
            StringBuilder sb = new StringBuilder();
            sb.append("# MacLike 配置（UTF-8）。修改后保存即可，或在托盘/设置窗口里改。\n");
            sb.append("enabled=").append(enabled).append('\n');
            sb.append("night.enabled=").append(nightEnabled).append('\n');
            sb.append("dim.enabled=").append(dimEnabled).append('\n');
            sb.append("auto.theme.enabled=").append(autoTheme).append('\n');
            sb.append("night.strength=").append(nightStrength).append('\n');
            sb.append("brightness.day=").append(dayBrightness).append('\n');
            sb.append("brightness.night=").append(nightBrightness).append('\n');
            sb.append("schedule.mode=").append(scheduleMode).append('\n');
            sb.append("schedule.sunset=").append(fixedSunset).append('\n');
            sb.append("schedule.sunrise=").append(fixedSunrise).append('\n');
            sb.append("location.lat=").append(lat).append('\n');
            sb.append("location.lon=").append(lon).append('\n');
            sb.append("transition.minutes=").append(transitionMinutes).append('\n');
            sb.append("tick.seconds=").append(tickSeconds).append('\n');
            sb.append("autostart=").append(autostart).append('\n');
            Files.writeString(FILE, sb.toString(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[MacLike] 写入配置失败: " + e);
        }
    }

    private static boolean bool(Properties p, String k, boolean def) {
        String v = p.getProperty(k);
        return v == null ? def : "true".equalsIgnoreCase(v.trim()) || "1".equals(v.trim()) || "on".equalsIgnoreCase(v.trim());
    }

    private static int clampInt(Properties p, String k, int def, int lo, int hi) {
        try {
            int v = Integer.parseInt(p.getProperty(k, String.valueOf(def)).trim());
            return Math.max(lo, Math.min(hi, v));
        } catch (Exception e) {
            return def;
        }
    }

    private static double clampDouble(Properties p, String k, double def, double lo, double hi) {
        try {
            double v = Double.parseDouble(p.getProperty(k, String.valueOf(def)).trim());
            return Math.max(lo, Math.min(hi, v));
        } catch (Exception e) {
            return def;
        }
    }

    /** 解析 "HH:mm" 为分钟数；失败返回 def。 */
    public static int parseHHmm(String s, int def) {
        try {
            String[] p = s.trim().split(":");
            int h = Integer.parseInt(p[0].trim());
            int m = Integer.parseInt(p[1].trim());
            if (h < 0 || h > 23 || m < 0 || m > 59) {
                return def;
            }
            return h * 60 + m;
        } catch (Exception e) {
            return def;
        }
    }

    public static String formatMinutes(double mins) {
        int t = (int) Math.round(mins);
        t = ((t % 1440) + 1440) % 1440;
        return String.format("%02d:%02d", t / 60, t % 60);
    }
}
