package maclike;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 节律引擎：把「当前时刻 → 夜览暖色层 + 节律亮度层 + 深浅色」算出来并应用。
 *
 * 关键曲线：以日出/日落为中心、前后各 transitionMinutes/2 的平滑过渡区间；
 * 夜间系数 f ∈ [0,1]，f=1 表示深夜，f=0 表示白天。
 */
public final class Engine {
    private static final Logger LOG = Logger.getLogger("MacLike");
    public static volatile boolean dryRun = false;

    private final Config cfg;
    private final ScheduledExecutorService exec;
    private volatile boolean running = false;

    private volatile double sunrise = 6.5 * 60;
    private volatile double sunset = 18.5 * 60;
    private volatile double nightFactor = 0;
    private volatile int warmAlpha = 0;
    private volatile int dimAlpha = 0;
    private volatile int combinedAlpha = 0;
    private volatile String sunriseText = "--:--";
    private volatile String sunsetText = "--:--";

    public Engine(Config cfg) {
        this.cfg = cfg;
        this.exec = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "MacLike-Engine");
            t.setDaemon(true);
            return t;
        });
    }

    public synchronized void start() {
        if (running) {
            return;
        }
        running = true;
        long tick = Math.max(5, cfg.tickSeconds);
        exec.scheduleWithFixedDelay(this::safeTick, 0, tick, TimeUnit.SECONDS);
    }

    public void kick() {
        if (running) {
            exec.execute(this::safeTick);
        }
    }

    public void stop() {
        running = false;
        exec.shutdownNow();
    }

    private void safeTick() {
        try {
            tick();
        } catch (Exception e) {
            LOG.log(Level.WARNING, "tick 失败: " + e, e);
        }
    }

    synchronized void tick() {
        LocalDateTime now = LocalDateTime.now();
        computeSun(now.toLocalDate());
        double minute = now.getHour() * 60.0 + now.getMinute() + now.getSecond() / 60.0;
        nightFactor = nightFactorAt(minute);
        double f = nightFactor;

        int aw = 0;
        int ad = 0;
        if (cfg.enabled) {
            if (cfg.nightEnabled) {
                aw = (int) Math.round(cfg.nightStrength * 0.9 * f);
            }
            if (cfg.dimEnabled) {
                double b = cfg.dayBrightness + (cfg.nightBrightness - cfg.dayBrightness) * f;
                ad = (int) Math.round((100 - b) * 1.5);
            }
        }
        warmAlpha = aw;
        dimAlpha = ad;

        if (dryRun) {
            LOG.info(String.format("dry-run: nightFactor=%.2f warmAlpha=%d dimAlpha=%d sunrise=%s sunset=%s",
                    f, aw, ad, sunriseText, sunsetText));
            return;
        }

        // 把「暖色层」和「黑色调暗层」合成为一层：先盖暖色 aw，再盖黑 ad
        double wa = aw / 255.0;
        double da = ad / 255.0;
        double a = 1.0 - (1.0 - wa) * (1.0 - da);
        if (a < 0.004) {
            combinedAlpha = 0;
            Overlay.hide();
        } else {
            int cr = clamp255((int) Math.round(255 * wa / a));
            int cg = clamp255((int) Math.round(150 * wa / a));
            int cb = clamp255((int) Math.round(70 * wa / a));
            int alpha = clamp255((int) Math.round(a * 255));
            combinedAlpha = alpha;
            Overlay.apply(cr, cg, cb, alpha);
        }

        if (cfg.autoTheme) {
            boolean targetDark = f >= 0.5;
            if (Theme.isDark() != targetDark) {
                boolean ok = Theme.setDark(targetDark);
                LOG.info("自动深浅色 → " + (targetDark ? "深色" : "浅色") + " (ok=" + ok + ", f=" + String.format("%.2f", f) + ")");
            }
        }
    }

    private void computeSun(LocalDate date) {
        if ("fixed".equalsIgnoreCase(cfg.scheduleMode)) {
            sunrise = Config.parseHHmm(cfg.fixedSunrise, 6 * 60 + 30);
            sunset = Config.parseHHmm(cfg.fixedSunset, 18 * 60 + 30);
        } else {
            double[] st = Solar.sunTimes(date, cfg.lat, cfg.lon);
            if (st == null) {
                sunrise = Config.parseHHmm(cfg.fixedSunrise, 6 * 60 + 30);
                sunset = Config.parseHHmm(cfg.fixedSunset, 18 * 60 + 30);
            } else {
                sunrise = st[0];
                sunset = st[1];
            }
        }
        sunriseText = Config.formatMinutes(sunrise);
        sunsetText = Config.formatMinutes(sunset);
    }

    /** 给定当天分钟数，返回夜间系数 0..1（含日出日落前后的平滑过渡，跨午夜安全）。 */
    public double nightFactorAt(double t) {
        double half = Math.max(0, cfg.transitionMinutes) / 2.0;
        double s = sunset;
        double r = sunrise;

        double relS = cdiff(t, s - half);
        if (relS < 2 * half) {
            return relS / (2 * half);
        }
        double relR = cdiff(t, r - half);
        if (relR < 2 * half) {
            return 1.0 - relR / (2 * half);
        }
        double relNight = cdiff(t, s + half);
        double nightLen = cdiff(r - half, s + half);
        return relNight < nightLen ? 1.0 : 0.0;
    }

    /** (a - b) mod 1440，结果在 [0,1440)。 */
    private static double cdiff(double a, double b) {
        double d = (a - b) % 1440.0;
        return d < 0 ? d + 1440.0 : d;
    }

    private static int clamp255(int v) {
        return Math.max(0, Math.min(255, v));
    }

    public double getSunrise() {
        return sunrise;
    }

    public double getSunset() {
        return sunset;
    }

    public String getSunriseText() {
        return sunriseText;
    }

    public String getSunsetText() {
        return sunsetText;
    }

    public double getNightFactor() {
        return nightFactor;
    }

    public int getWarmAlpha() {
        return warmAlpha;
    }

    public int getDimAlpha() {
        return dimAlpha;
    }

    public int getCombinedAlpha() {
        return combinedAlpha;
    }
}
