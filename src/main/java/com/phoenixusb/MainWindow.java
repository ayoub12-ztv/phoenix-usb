package com.phoenixusb;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** The Ventoy-style main window of Phoenix USB. */
public final class MainWindow extends JFrame {
    private static final Color ACCENT = new Color(0xFF8A00);
    private static final Color HEADER_BG = new Color(0x1B1B1F);

    private final List<Runnable> relabel = new ArrayList<>();
    private final List<JComponent> busyControls = new ArrayList<>();

    private final JComboBox<Drive> driveBox = new JComboBox<>();
    private final JRadioButton multiRadio = new JRadioButton();
    private final JRadioButton singleRadio = new JRadioButton();
    private final JCheckBox installedChk = new JCheckBox();
    private final JCheckBox secureChk = new JCheckBox();
    private final JCheckBox gptChk = new JCheckBox();
    private final DefaultListModel<Path> isoModel = new DefaultListModel<>();
    private final JList<Path> isoList = new JList<>(isoModel);
    private final JTextField bgField = new JTextField();
    private final JComboBox<String> resBox = new JComboBox<>(
            new String[]{"1920x1080", "1280x720", "1366x768", "1600x900", "2560x1440", "3840x2160"});
    private final JCheckBox applyBgChk = new JCheckBox();
    private final JTextField ventoyField = new JTextField();
    private final JTextField rufusField = new JTextField();
    private final JProgressBar bar = new JProgressBar(0, 100);
    private final JLabel status = new JLabel(I18n.t("st.ready"));
    private File lastDir;

    private interface Task {
        void run(Progress p) throws Exception;
    }

    /** Content panel that always matches the scroll pane's width (needed for right-to-left layouts). */
    @SuppressWarnings("serial")
    private static final class ScrollBody extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    public MainWindow() {
        super("Phoenix USB");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel body = new ScrollBody();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        body.add(deviceSection());
        body.add(modeSection());
        body.add(isoSection());
        body.add(backgroundSection());
        body.add(toolsSection());

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(header(), BorderLayout.NORTH);
        getContentPane().add(scroll, BorderLayout.CENTER);
        getContentPane().add(footer(), BorderLayout.SOUTH);

        setSize(780, 800);
        setMinimumSize(new Dimension(640, 560));
        setLocationRelativeTo(null);

        updateModeControls();
        applyLang();
        refreshDrives();

        Path v = ToolLocator.findVentoy(null);
        if (v != null) ventoyField.setText(v.toString());
        Path r = ToolLocator.findRufus(null);
        if (r != null) rufusField.setText(r.toString());
    }

    // ---------------------------------------------------------------- building blocks

    private void bind(Runnable r) {
        relabel.add(r);
        r.run();
    }

    private <T extends AbstractButton> T text(T c, String key) {
        bind(() -> c.setText(I18n.t(key)));
        return c;
    }

    private JLabel label(String key) {
        JLabel l = new JLabel();
        bind(() -> l.setText(I18n.t(key)));
        return l;
    }

    private JButton button(String key, Runnable action) {
        JButton b = text(new JButton(), key);
        b.addActionListener(e -> action.run());
        return b;
    }

    private JPanel section(String key) {
        JPanel p = new JPanel();
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        bind(() -> p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(I18n.t(key)), BorderFactory.createEmptyBorder(2, 6, 6, 6))));
        return p;
    }

    private static JPanel finish(JPanel p) {
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }

    private static GridBagConstraints gc(int x, int y, double wx, int w) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.weightx = wx;
        c.gridwidth = w;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(3, 4, 3, 4);
        return c;
    }

    private JPanel header() {
        JPanel h = new JPanel(new BorderLayout());
        h.setBackground(HEADER_BG);
        h.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel title = new JLabel("Phoenix USB");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        title.setForeground(ACCENT);
        JLabel sub = new JLabel();
        sub.setForeground(new Color(0xBBBBBB));
        bind(() -> sub.setText(I18n.t("app.subtitle")));
        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);
        left.add(title, BorderLayout.NORTH);
        left.add(sub, BorderLayout.SOUTH);

        JLabel lang = label("lang");
        lang.setForeground(new Color(0xBBBBBB));
        JComboBox<String> langBox = new JComboBox<>(new String[]{"English", "العربية"});
        langBox.setSelectedIndex(I18n.get());
        langBox.addActionListener(e -> {
            I18n.set(langBox.getSelectedIndex());
            applyLang();
        });
        JPanel right = new JPanel();
        right.setOpaque(false);
        right.add(lang);
        right.add(langBox);

        h.add(left, BorderLayout.CENTER);
        h.add(right, BorderLayout.EAST);
        return h;
    }

    private JPanel deviceSection() {
        JPanel p = section("sec.device");
        p.setLayout(new BorderLayout(8, 0));
        JButton refresh = button("btn.refresh", this::refreshDrives);
        busyControls.add(refresh);
        p.add(driveBox, BorderLayout.CENTER);
        p.add(refresh, BorderLayout.EAST);
        return finish(p);
    }

    private JPanel modeSection() {
        JPanel p = section("sec.mode");
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        text(multiRadio, "mode.multi");
        text(singleRadio, Os.CURRENT == Os.WINDOWS ? "mode.single.win" : "mode.single.dd");
        ButtonGroup g = new ButtonGroup();
        g.add(multiRadio);
        g.add(singleRadio);
        multiRadio.setSelected(true);
        multiRadio.addActionListener(e -> updateModeControls());
        singleRadio.addActionListener(e -> updateModeControls());
        text(installedChk, "opt.installed");
        text(secureChk, "opt.secure");
        text(gptChk, "opt.gpt");
        secureChk.setSelected(true);
        installedChk.setSelected(Os.CURRENT == Os.MAC);
        installedChk.addActionListener(e -> updateModeControls());
        for (JComponent c : new JComponent[]{multiRadio, singleRadio, installedChk, secureChk, gptChk}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(c);
        }
        return finish(p);
    }

    private JPanel isoSection() {
        JPanel p = section("sec.iso");
        p.setLayout(new BorderLayout(8, 0));
        isoList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                super.getListCellRendererComponent(l, v, i, s, f);
                File file = ((Path) v).toFile();
                setText(file.getName() + "   (" + (file.length() / 1_048_576) + " MB)");
                return this;
            }
        });
        JScrollPane sp = new JScrollPane(isoList);
        sp.setPreferredSize(new Dimension(300, 110));
        JPanel btns = new JPanel(new GridBagLayout());
        JButton add = button("btn.add", this::addIsos);
        JButton rem = button("btn.remove", () -> {
            for (Path x : new ArrayList<>(isoList.getSelectedValuesList())) isoModel.removeElement(x);
        });
        busyControls.add(add);
        busyControls.add(rem);
        btns.add(add, gc(0, 0, 1, 1));
        btns.add(rem, gc(0, 1, 1, 1));
        JPanel top = new JPanel(new BorderLayout());
        top.add(btns, BorderLayout.NORTH);
        p.add(sp, BorderLayout.CENTER);
        p.add(top, BorderLayout.EAST);
        return finish(p);
    }

    private JPanel backgroundSection() {
        JPanel p = section("sec.bg");
        p.setLayout(new GridBagLayout());
        JButton browse = button("btn.browse", () -> {
            File f = chooseFile(false, "Images", "png", "jpg", "jpeg", "gif", "bmp");
            if (f != null) bgField.setText(f.getPath());
        });
        p.add(label("bg.image"), gc(0, 0, 0, 1));
        p.add(bgField, gc(1, 0, 1, 1));
        p.add(browse, gc(2, 0, 0, 1));
        p.add(label("bg.res"), gc(0, 1, 0, 1));
        resBox.setEditable(true);
        p.add(resBox, gc(1, 1, 1, 1));
        p.add(text(applyBgChk, "opt.applyBg"), gc(0, 2, 1, 3));

        JButton only = button("btn.applyBgOnly", this::applyBackgroundOnly);
        JButton reset = button("btn.resetBg", this::resetBackground);
        busyControls.add(only);
        busyControls.add(reset);
        JPanel row = new JPanel();
        row.add(only);
        row.add(reset);
        p.add(row, gc(0, 3, 1, 3));
        return finish(p);
    }

    private JPanel toolsSection() {
        JPanel p = section("sec.tools");
        p.setLayout(new GridBagLayout());
        JButton bv = button("btn.browse", () -> {
            File f = chooseFile(true, null);
            if (f != null) ventoyField.setText(f.getPath());
        });
        p.add(label("tools.ventoy"), gc(0, 0, 0, 1));
        p.add(ventoyField, gc(1, 0, 1, 1));
        p.add(bv, gc(2, 0, 0, 1));
        if (Os.CURRENT == Os.WINDOWS) {
            JButton br = button("btn.browse", () -> {
                File f = chooseFile(false, "Rufus", "exe");
                if (f != null) rufusField.setText(f.getPath());
            });
            p.add(label("tools.rufus"), gc(0, 1, 0, 1));
            p.add(rufusField, gc(1, 1, 1, 1));
            p.add(br, gc(2, 1, 0, 1));
        }
        return finish(p);
    }

    private JPanel footer() {
        JPanel f = new JPanel(new BorderLayout(8, 4));
        f.setBorder(BorderFactory.createEmptyBorder(8, 12, 12, 12));
        JButton start = button("btn.start", this::start);
        start.setFont(start.getFont().deriveFont(Font.BOLD, 16f));
        start.setBackground(ACCENT);
        start.setForeground(Color.BLACK);
        start.setPreferredSize(new Dimension(140, 40));
        busyControls.add(start);
        bar.setStringPainted(false);
        JPanel mid = new JPanel(new BorderLayout(0, 4));
        mid.add(bar, BorderLayout.NORTH);
        mid.add(status, BorderLayout.SOUTH);
        f.add(mid, BorderLayout.CENTER);
        f.add(start, BorderLayout.EAST);
        return f;
    }

    // ---------------------------------------------------------------- behavior

    private void applyLang() {
        relabel.forEach(Runnable::run);
        applyComponentOrientation(I18n.rtl() ? ComponentOrientation.RIGHT_TO_LEFT : ComponentOrientation.LEFT_TO_RIGHT);
        revalidate();
        repaint();
    }

    private void updateModeControls() {
        boolean single = singleRadio.isSelected();
        installedChk.setEnabled(!single && Os.CURRENT != Os.MAC);
        boolean willFormat = !single && !installedChk.isSelected();
        secureChk.setEnabled(willFormat);
        gptChk.setEnabled(willFormat);
        applyBgChk.setEnabled(!single);
    }

    private File chooseFile(boolean dirsOnly, String filterName, String... exts) {
        JFileChooser fc = new JFileChooser(lastDir);
        if (dirsOnly) fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        else if (filterName != null) fc.setFileFilter(new FileNameExtensionFilter(filterName, exts));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return null;
        lastDir = fc.getCurrentDirectory();
        return fc.getSelectedFile();
    }

    private void addIsos() {
        JFileChooser fc = new JFileChooser(lastDir);
        fc.setMultiSelectionEnabled(true);
        fc.setFileFilter(new FileNameExtensionFilter("ISO", "iso", "ISO"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        lastDir = fc.getCurrentDirectory();
        for (File f : fc.getSelectedFiles()) {
            Path p = f.toPath();
            if (!isoModel.contains(p)) isoModel.addElement(p);
        }
    }

    private void refreshDrives() {
        progress(I18n.t("st.scanning"), -1);
        Thread t = new Thread(() -> {
            try {
                List<Drive> ds = DriveDetector.detect();
                SwingUtilities.invokeLater(() -> {
                    driveBox.removeAllItems();
                    ds.forEach(driveBox::addItem);
                    progress(ds.isEmpty() ? I18n.t("msg.noDrive") : I18n.t("st.ready"), 0);
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> progress(String.valueOf(e.getMessage()), 0));
            }
        }, "scan");
        t.setDaemon(true);
        t.start();
    }

    private void progress(String msg, double f) {
        SwingUtilities.invokeLater(() -> {
            if (msg != null) status.setText(msg);
            if (!Double.isNaN(f)) {
                if (f < 0) {
                    bar.setIndeterminate(true);
                } else {
                    bar.setIndeterminate(false);
                    bar.setValue((int) Math.round(f * 100));
                }
            }
        });
    }

    private void setBusy(boolean busy) {
        for (JComponent c : busyControls) c.setEnabled(!busy);
        driveBox.setEnabled(!busy);
        if (!busy) updateModeControls();
    }

    private void runTask(Task t) {
        setBusy(true);
        Thread th = new Thread(() -> {
            try {
                t.run(this::progress);
                progress(I18n.t("st.done"), 1.0);
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, I18n.t("msg.done")));
            } catch (Exception e) {
                progress(I18n.t("st.failed"), 0);
                String msg = e.getMessage() == null ? e.toString() : e.getMessage();
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, msg, "Phoenix USB", JOptionPane.ERROR_MESSAGE));
            } finally {
                SwingUtilities.invokeLater(() -> setBusy(false));
            }
        }, "worker");
        th.setDaemon(true);
        th.start();
    }

    private void warn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Phoenix USB", JOptionPane.WARNING_MESSAGE);
    }

    private boolean confirmWipe(Drive d) {
        int a = JOptionPane.showConfirmDialog(this, I18n.f("warn.wipe", d), "Phoenix USB",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (a != JOptionPane.YES_OPTION) return false;
        return JOptionPane.showConfirmDialog(this, I18n.f("warn.confirm2", d), "Phoenix USB",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private Path pathOf(JTextField f) {
        String s = f.getText().trim();
        return s.isEmpty() ? null : Path.of(s);
    }

    private VentoyService ventoyService() {
        return new VentoyService(ToolLocator.findVentoy(pathOf(ventoyField)));
    }

    private void start() {
        Drive d = (Drive) driveBox.getSelectedItem();
        if (d == null) {
            warn(I18n.t("msg.noDrive"));
            return;
        }
        if (singleRadio.isSelected()) startSingle(d);
        else startMulti(d);
    }

    private void startSingle(Drive d) {
        if (isoModel.isEmpty()) {
            warn(I18n.t("msg.noIso"));
            return;
        }
        if (isoModel.size() > 1) {
            warn(I18n.t("msg.oneIso"));
            return;
        }
        // On Windows, Rufus shows its own confirmation before it formats anything.
        if (Os.CURRENT != Os.WINDOWS && !confirmWipe(d)) return;
        Path iso = isoModel.get(0);
        Path rufus = ToolLocator.findRufus(pathOf(rufusField));
        runTask(p -> IsoWriter.write(d, iso, rufus, p));
    }

    private void startMulti(Drive d) {
        boolean installed = installedChk.isSelected();
        Path bg = null;
        if (applyBgChk.isSelected()) {
            bg = pathOf(bgField);
            if (bg == null) {
                warn(I18n.t("msg.noBg"));
                return;
            }
        }
        if (!installed && !confirmWipe(d)) return;

        List<Path> isos = new ArrayList<>();
        for (int i = 0; i < isoModel.size(); i++) isos.add(isoModel.get(i));
        VentoyService vs = ventoyService();
        VentoyService.InstallOptions opts = new VentoyService.InstallOptions(gptChk.isSelected(), secureChk.isSelected());
        Path bgFinal = bg;
        String res = String.valueOf(resBox.getSelectedItem());

        runTask(p -> {
            if (!installed) vs.install(d, opts, p);
            p.update(I18n.t("st.mount"), -1);
            Path mount = vs.findMount(d);
            if (!isos.isEmpty()) vs.copyIsos(mount, isos, p, 0.1, 0.95);
            if (bgFinal != null) {
                p.update(I18n.t("st.theme"), 0.96);
                VentoyTheme.apply(mount, bgFinal, res);
            }
            vs.finish(p);
        });
    }

    private void applyBackgroundOnly() {
        Drive d = (Drive) driveBox.getSelectedItem();
        if (d == null) {
            warn(I18n.t("msg.noDrive"));
            return;
        }
        Path bg = pathOf(bgField);
        if (bg == null) {
            warn(I18n.t("msg.noBg"));
            return;
        }
        VentoyService vs = ventoyService();
        String res = String.valueOf(resBox.getSelectedItem());
        runTask(p -> {
            p.update(I18n.t("st.mount"), -1);
            Path mount = vs.findMount(d);
            p.update(I18n.t("st.theme"), -1);
            VentoyTheme.apply(mount, bg, res);
            vs.finish(p);
        });
    }

    private void resetBackground() {
        Drive d = (Drive) driveBox.getSelectedItem();
        if (d == null) {
            warn(I18n.t("msg.noDrive"));
            return;
        }
        VentoyService vs = ventoyService();
        runTask(p -> {
            p.update(I18n.t("st.mount"), -1);
            Path mount = vs.findMount(d);
            p.update(I18n.t("st.resetTheme"), -1);
            VentoyTheme.remove(mount);
            vs.finish(p);
        });
    }
}
