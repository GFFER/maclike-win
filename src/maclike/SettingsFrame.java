package maclike;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;

/**
 * 点开即用的设置窗口（Swing，无外部依赖）。
 */
public final class SettingsFrame {
    private static SettingsFrame instance;
    private static final Font F = pickFont(Font.PLAIN, 13);
    private static final Font FB = pickFont(Font.BOLD, 13);
    private static final Font FT = pickFont(Font.BOLD, 22);
    private static final Color INK = new Color(0x25, 0x30, 0x40);
    private static final Color SUB = new Color(0x5A, 0x67, 0x7A);
    private static final Color ACCENT = new Color(0xF0, 0x7A, 0x45);
    private static final Color CARD = new Color(0xFF, 0xFF, 0xFF);

    private final Engine eng;
    private final Config cfg;
    private final JFrame frame;

    private JCheckBox cbEnabled, cbNight, cbDim, cbTheme;
    private JSlider sStrength, sDay, sNight, sTrans;
    private JLabel lblStrengthVal, lblDayVal, lblNightVal, lblTransVal, lblInfo;
    private JComboBox<String> cmbMode;
    private JTextField tfLat, tfLon, tfSunset, tfSunrise;

    private SettingsFrame(Engine eng, Config cfg) {
        this.eng = eng;
        this.cfg = cfg;
        frame = new JFrame("MacLike 设置");
        frame.setDefaultCloseOperation(WindowConstants.HIDE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(new Color(0xF2, 0xF5, 0xFA));
        root.add(header(), BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(12, 16, 6, 16));
        body.setOpaque(false);
        body.add(switches());
        body.add(Box.createVerticalStrut(10));
        body.add(strengthPanel());
        body.add(Box.createVerticalStrut(10));
        body.add(schedulePanel());
        body.add(Box.createVerticalStrut(8));
        lblInfo = new JLabel(" ");
        lblInfo.setFont(F);
        lblInfo.setForeground(SUB);
        body.add(lblInfo);
        root.add(body, BorderLayout.CENTER);
        root.add(buttons(), BorderLayout.SOUTH);

        frame.setContentPane(root);
        frame.setMinimumSize(new Dimension(680, 640));
        frame.pack();
        frame.setSize(Math.max(700, frame.getWidth()), Math.max(660, frame.getHeight()));
        frame.setLocationRelativeTo(null);
        refreshFromConfig();

        new javax.swing.Timer(5000, e -> {
            if (frame.isVisible()) {
                lblInfo.setText(infoText());
            }
        }).start();
    }

    public static void open(Engine eng, Config cfg) {
        SwingUtilities.invokeLater(() -> {
            if (instance == null) {
                instance = new SettingsFrame(eng, cfg);
            }
            instance.refreshFromConfig();
            instance.frame.setVisible(true);
            if ((instance.frame.getExtendedState() & Frame.ICONIFIED) != 0) {
                instance.frame.setExtendedState(instance.frame.getExtendedState() & ~Frame.ICONIFIED);
            }
            instance.frame.toFront();
        });
    }

    private static Font pickFont(int style, int size) {
        String[] names = {"Microsoft YaHei UI", "Microsoft YaHei", "SimSun", Font.SANS_SERIF};
        for (String n : names) {
            Font f = new Font(n, style, size);
            if (f.getFamily() != null && !f.getFamily().equalsIgnoreCase("Dialog")) {
                return f;
            }
        }
        return new Font(Font.SANS_SERIF, style, size);
    }

    private JPanel header() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(new Color(0x18, 0x22, 0x33));
        p.setBorder(new EmptyBorder(16, 22, 14, 22));
        JLabel t = new JLabel("MacLike");
        t.setForeground(Color.WHITE);
        t.setFont(FT);
        JLabel s = new JLabel("把 macOS 的显示与护眼体验，带到 Windows：夜览 · 节律亮度 · 自动深浅色");
        s.setForeground(new Color(0xB9, 0xC4, 0xD6));
        s.setFont(F);
        p.add(t);
        p.add(Box.createVerticalStrut(2));
        p.add(s);
        return p;
    }

    private static TitledBorder tb(String title) {
        TitledBorder b = new TitledBorder(new LineBorder(new Color(0xC9, 0xD2, 0xE0), 1, true), title,
                TitledBorder.LEFT, TitledBorder.TOP, FB, INK);
        b.setTitleColor(new Color(0x2A, 0x36, 0x48));
        return b;
    }

    private static JCheckBox check(String text, boolean sel) {
        JCheckBox c = new JCheckBox(text, sel);
        c.setFont(F);
        c.setOpaque(false);
        c.setForeground(INK);
        return c;
    }

    private static JLabel lab(String s) {
        JLabel l = new JLabel(s);
        l.setFont(F);
        l.setForeground(INK);
        return l;
    }

    private JPanel switches() {
        JPanel p = new JPanel(new GridLayout(2, 2, 10, 4));
        p.setBorder(tb("开关"));
        p.setOpaque(false);
        cbEnabled = check("启用 MacLike（总开关）", cfg.enabled);
        cbNight = check("夜览 Night Shift（暖色）", cfg.nightEnabled);
        cbDim = check("节律亮度（按昼夜自动调暗）", cfg.dimEnabled);
        cbTheme = check("自动深浅色外观", cfg.autoTheme);
        p.add(cbEnabled);
        p.add(cbNight);
        p.add(cbDim);
        p.add(cbTheme);
        return p;
    }

    private JPanel strengthPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(tb("强度"));
        p.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 6);

        sStrength = new JSlider(0, 100, cfg.nightStrength);
        sStrength.setOpaque(false);
        lblStrengthVal = lab(cfg.nightStrength + " %");
        sStrength.addChangeListener(e -> lblStrengthVal.setText(sStrength.getValue() + " %"));
        sliderRow(p, c, 0, "夜览强度（暖色浓度）", sStrength, lblStrengthVal);

        sDay = new JSlider(60, 100, cfg.dayBrightness);
        sDay.setOpaque(false);
        lblDayVal = lab(cfg.dayBrightness + " %");
        sDay.addChangeListener(e -> lblDayVal.setText(sDay.getValue() + " %"));
        sliderRow(p, c, 1, "白天亮度", sDay, lblDayVal);

        sNight = new JSlider(50, 100, cfg.nightBrightness);
        sNight.setOpaque(false);
        lblNightVal = lab(cfg.nightBrightness + " %");
        sNight.addChangeListener(e -> lblNightVal.setText(sNight.getValue() + " %"));
        sliderRow(p, c, 2, "夜间亮度", sNight, lblNightVal);

        sTrans = new JSlider(0, 60, cfg.transitionMinutes);
        sTrans.setOpaque(false);
        lblTransVal = lab(cfg.transitionMinutes + " 分钟");
        sTrans.addChangeListener(e -> lblTransVal.setText(sTrans.getValue() + " 分钟"));
        sliderRow(p, c, 3, "日出日落过渡时长", sTrans, lblTransVal);
        return p;
    }

    private static void sliderRow(JPanel p, GridBagConstraints c, int row, String title, JSlider s, JLabel val) {
        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.WEST;
        JLabel l = lab(title);
        l.setPreferredSize(new Dimension(150, 22));
        p.add(l, c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        p.add(s, c);

        c.gridx = 2;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        val.setPreferredSize(new Dimension(70, 22));
        p.add(val, c);
    }

    private JPanel schedulePanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(tb("自动计划"));
        p.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 6);
        c.anchor = GridBagConstraints.WEST;

        cmbMode = new JComboBox<>(new String[]{"按经纬度计算日出日落（推荐）", "固定时间"});
        cmbMode.setFont(F);
        c.gridx = 0;
        c.gridy = 0;
        p.add(lab("计划模式"), c);
        c.gridx = 1;
        c.gridwidth = 3;
        c.fill = GridBagConstraints.HORIZONTAL;
        p.add(cmbMode, c);
        c.gridwidth = 1;
        c.fill = GridBagConstraints.NONE;

        tfLat = new JTextField(7);
        tfLon = new JTextField(7);
        tfSunset = new JTextField(6);
        tfSunrise = new JTextField(6);
        for (JTextField tf : new JTextField[]{tfLat, tfLon, tfSunset, tfSunrise}) {
            tf.setFont(F);
        }

        c.gridy = 1;
        c.gridx = 0;
        p.add(lab("纬度 / 经度"), c);
        c.gridx = 1;
        p.add(tfLat, c);
        c.gridx = 2;
        p.add(lab("经度"), c);
        c.gridx = 3;
        p.add(tfLon, c);

        c.gridy = 2;
        c.gridx = 0;
        p.add(lab("日落 / 日出（固定）"), c);
        c.gridx = 1;
        p.add(tfSunset, c);
        c.gridx = 2;
        p.add(lab("日出"), c);
        c.gridx = 3;
        p.add(tfSunrise, c);

        JLabel hint = new JLabel("固定时间格式 HH:mm；选择“按经纬度”时忽略这两个时间。默认坐标北京（39.90, 116.40）。");
        hint.setFont(new Font(F.getFamily(), Font.PLAIN, 11));
        hint.setForeground(SUB);
        c.gridy = 3;
        c.gridx = 0;
        c.gridwidth = 4;
        p.add(hint, c);
        return p;
    }

    private JPanel buttons() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(0, 12, 2, 12));
        JButton apply = new JButton("应用");
        apply.setFont(FB);
        apply.setBackground(ACCENT);
        apply.setForeground(Color.WHITE);
        apply.setFocusPainted(false);
        apply.addActionListener(e -> applyValues());

        JButton defaults = new JButton("恢复默认");
        defaults.setFont(F);
        defaults.addActionListener(e -> {
            setFields(new Config());
            lblInfo.setText("已填入默认值，点「应用」后生效。");
        });

        JButton close = new JButton("关闭");
        close.setFont(F);
        close.addActionListener(e -> frame.setVisible(false));

        p.add(apply);
        p.add(defaults);
        p.add(close);
        return p;
    }

    private void setFields(Config c) {
        cbEnabled.setSelected(c.enabled);
        cbNight.setSelected(c.nightEnabled);
        cbDim.setSelected(c.dimEnabled);
        cbTheme.setSelected(c.autoTheme);
        sStrength.setValue(c.nightStrength);
        sDay.setValue(c.dayBrightness);
        sNight.setValue(c.nightBrightness);
        sTrans.setValue(c.transitionMinutes);
        cmbMode.setSelectedIndex("fixed".equalsIgnoreCase(c.scheduleMode) ? 1 : 0);
        tfLat.setText(String.valueOf(c.lat));
        tfLon.setText(String.valueOf(c.lon));
        tfSunset.setText(c.fixedSunset);
        tfSunrise.setText(c.fixedSunrise);
    }

    private void refreshFromConfig() {
        setFields(cfg);
        lblInfo.setText(infoText());
    }

    private void applyValues() {
        cfg.enabled = cbEnabled.isSelected();
        cfg.nightEnabled = cbNight.isSelected();
        cfg.dimEnabled = cbDim.isSelected();
        cfg.autoTheme = cbTheme.isSelected();
        cfg.nightStrength = sStrength.getValue();
        cfg.dayBrightness = sDay.getValue();
        cfg.nightBrightness = sNight.getValue();
        cfg.transitionMinutes = sTrans.getValue();
        cfg.scheduleMode = cmbMode.getSelectedIndex() == 1 ? "fixed" : "auto";
        try {
            cfg.lat = Double.parseDouble(tfLat.getText().trim());
        } catch (Exception ignored) {
        }
        try {
            cfg.lon = Double.parseDouble(tfLon.getText().trim());
        } catch (Exception ignored) {
        }
        String ss = tfSunset.getText().trim();
        String sr = tfSunrise.getText().trim();
        if (ss.matches("\\d{1,2}:\\d{2}")) {
            cfg.fixedSunset = ss;
        }
        if (sr.matches("\\d{1,2}:\\d{2}")) {
            cfg.fixedSunrise = sr;
        }
        cfg.save();
        eng.kick();
        Tray.sync(cfg);
        refreshFromConfig();
        lblInfo.setText(infoText() + "  · 已应用");
    }

    private String infoText() {
        double f = eng.getNightFactor();
        return String.format("今日 日出 %s · 日落 %s    当前夜间系数 %d%%    配置：%s",
                eng.getSunriseText(), eng.getSunsetText(), (int) Math.round(f * 100), Config.FILE);
    }
}
