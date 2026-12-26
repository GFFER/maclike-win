package maclike;

import java.time.*;

/**
 * 日出日落近似计算（NOAA 太阳位置算法，精度约 ±2 分钟，足够做昼夜节律）。
 */
public final class Solar {
    private Solar() {
    }

    /**
     * @return double[]{sunriseMinutes, sunsetMinutes}（当天 0:00 起的分钟数）；极昼/极夜返回 null
     */
    public static double[] sunTimes(LocalDate date, double lat, double lon) {
        ZoneOffset offset = ZoneId.systemDefault().getRules().getOffset(date.atStartOfDay());
        double rise = event(true, date.getDayOfYear(), lat, lon, offset);
        double set = event(false, date.getDayOfYear(), lat, lon, offset);
        if (Double.isNaN(rise) || Double.isNaN(set)) {
            return null;
        }
        return new double[]{rise, set};
    }

    private static double event(boolean sunrise, int day, double lat, double lon, ZoneOffset offset) {
        double lngHour = lon / 15.0;
        double t = day + ((sunrise ? 6.0 : 18.0) - lngHour) / 24.0;
        double m = 0.9856 * t - 3.289;
        double l = m + 1.916 * Math.sin(rad(m)) + 0.020 * Math.sin(rad(2 * m)) + 282.634;
        l = norm360(l);
        double ra = Math.toDegrees(Math.atan(0.91764 * Math.tan(rad(l))));
        ra = norm360(ra);
        double lq = Math.floor(l / 90.0) * 90.0;
        double raq = Math.floor(ra / 90.0) * 90.0;
        ra = (ra + (lq - raq)) / 15.0;
        double sinDec = 0.39782 * Math.sin(rad(l));
        double cosDec = Math.cos(Math.asin(sinDec));
        double cosH = (Math.cos(rad(90.833)) - sinDec * Math.sin(rad(lat)))
                / (cosDec * Math.cos(rad(lat)));
        if (cosH > 1.0 || cosH < -1.0) {
            return Double.NaN;
        }
        double h = sunrise ? 360.0 - Math.toDegrees(Math.acos(cosH)) : Math.toDegrees(Math.acos(cosH));
        h = h / 15.0;
        double tt = h + ra - 0.06571 * t - 6.622;
        double ut = normHour(tt - lngHour);
        double local = normHour(ut + offset.getTotalSeconds() / 3600.0);
        return local * 60.0;
    }

    private static double rad(double d) {
        return Math.toRadians(d);
    }

    private static double norm360(double v) {
        v = v % 360.0;
        return v < 0 ? v + 360.0 : v;
    }

    private static double normHour(double v) {
        v = v % 24.0;
        return v < 0 ? v + 24.0 : v;
    }
}
