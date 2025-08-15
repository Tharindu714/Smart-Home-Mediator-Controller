import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.*;
import java.util.List;

/**
 * SmartHome — Mediator Pattern Demo
 * Single-file Java Swing application demonstrating the Mediator design pattern
 * where devices (lights, thermostat, camera, notifier) communicate only via a Hub.

 * Key ideas:
 *  - Hub is the Mediator that brokers events among devices.
 *  - Devices implement Device interface and register with Hub (no direct device-to-device calls).
 *  - Devices can subscribe to event types (e.g., "MOTION_DETECTED") and the hub will forward events.
 *  - UI lets you simulate events (camera motion), add devices, view logs and device states.

 * Run:
 * javac SmartHome_Mediator_GUI.java * SmartHome_Mediator_GUI
 */

/* ---------------- Mediator (Hub) ---------------- */
interface Hub {
    void registerDevice(Device d);
    void unregisterDevice(Device d);
    void subscribe(String eventType, Device d);
    void unsubscribe(String eventType, Device d);
    void publishEvent(Device source, String eventType, Object data);
    List<Device> getAllDevices();
}

class CentralHub implements Hub {
    private final Map<String, Set<Device>> subscribers = new HashMap<>();
    private final Map<String, Device> devicesById = new LinkedHashMap<>();

    @Override
    public synchronized void registerDevice(Device d) {
        devicesById.put(d.getId(), d);
        log("Hub: Registered device -> " + d.getName());
    }

    @Override
    public synchronized void unregisterDevice(Device d) {
        devicesById.remove(d.getId());
        subscribers.values().forEach(set -> set.remove(d));
        log("Hub: Unregistered device -> " + d.getName());
    }

    @Override
    public synchronized void subscribe(String eventType, Device d) {
        subscribers.computeIfAbsent(eventType, k -> new LinkedHashSet<>()).add(d);
        log("Hub: " + d.getName() + " subscribed to " + eventType);
    }

    @Override
    public synchronized void unsubscribe(String eventType, Device d) {
        if (subscribers.containsKey(eventType)) subscribers.get(eventType).remove(d);
        log("Hub: " + d.getName() + " unsubscribed from " + eventType);
    }

    @Override
    public synchronized void publishEvent(Device source, String eventType, Object data) {
        log("Event published: " + eventType + " from " + source.getName());
        Set<Device> targets = subscribers.getOrDefault(eventType, Collections.emptySet());
        for (Device d : targets) {
            // avoid delivering back to source unless explicitly subscribed
            if (d.getId().equals(source.getId())) continue;
            d.onEvent(eventType, data);
        }
    }

    @Override
    public synchronized List<Device> getAllDevices() {
        return new ArrayList<>(devicesById.values());
    }

    // Simple console/log bridge. In real apps, inject logger or UI callback.
    private void log(String s) {
        System.out.println(s);
    }
}

/* ---------------- Device abstraction ---------------- */
interface Device {
    String getId();
    String getName();
    String getType();
    void onEvent(String eventType, Object data);
    void sendEvent(String eventType, Object data);
    Map<String, Object> getState();
}

abstract class AbstractDevice implements Device {
    protected final String id = UUID.randomUUID().toString();
    protected final String name;
    protected final String type;
    protected final Hub hub;
    protected final Map<String,Object> state = new LinkedHashMap<>();

    public AbstractDevice(String name, String type, Hub hub) {
        this.name = name;
        this.type = type;
        this.hub = hub;
    }

    @Override public String getId() { return id; }
    @Override public String getName() { return name; }
    @Override public String getType() { return type; }
    @Override public Map<String, Object> getState() { return Collections.unmodifiableMap(state); }

    @Override
    public void sendEvent(String eventType, Object data) {
        hub.publishEvent(this, eventType, data);
    }
}

/* ---------------- Concrete devices ---------------- */
class LightDevice extends AbstractDevice {
    public LightDevice(String name, Hub hub) {
        super(name, "Light", hub);
        state.put("on", false);
        state.put("brightness", 80);
    }

    public void turnOn() { state.put("on", true); log(name + " turned ON"); }
    public void turnOff() { state.put("on", false); log(name + " turned OFF"); }
    public void setBrightness(int b) { state.put("brightness", b); log(name + " brightness=" + b); }

    @Override
    public void onEvent(String eventType, Object data) {
        if ("MOTION_DETECTED".equals(eventType)) {
            // basic reaction: turn on lights for motion
            turnOn();
        } else if ("NIGHT_MODE".equals(eventType)) {
            turnOn(); setBrightness(40);
        } else if ("ALL_OFF".equals(eventType)) {
            turnOff();
        }
    }

    private void log(String s) { System.out.println("[Light] " + s); }
}

class ThermostatDevice extends AbstractDevice {
    public ThermostatDevice(String name, Hub hub) {
        super(name, "Thermostat", hub);
        state.put("temperature", 22.0); // Celsius
        state.put("mode", "AUTO");
    }

    public void adjustTemperature(double delta) {
        double cur = (double) state.get("temperature");
        double next = cur + delta;
        state.put("temperature", next);
        log(name + " adjusted temp by " + delta + " -> " + next);
    }

    @Override
    public void onEvent(String eventType, Object data) {
        if ("MOTION_DETECTED".equals(eventType)) {
            // example: slightly raise temp when someone is detected
            adjustTemperature(0.5);
        } else if ("AWAY_MODE".equals(eventType)) {
            state.put("mode", "ECO"); log(name + " set to ECO mode");
        }
    }

    private void log(String s) { System.out.println("[Thermostat] " + s); }
}

class CameraDevice extends AbstractDevice {
    public CameraDevice(String name, Hub hub) {
        super(name, "Camera", hub);
        state.put("armed", true);
    }

    public void detectMotion() {
        log(name + " detected motion!");
        sendEvent("MOTION_DETECTED", Collections.singletonMap("source", name));
    }

    @Override
    public void onEvent(String eventType, Object data) {
        if ("ARM".equals(eventType)) { state.put("armed", true); log(name + " armed"); }
        else if ("DISARM".equals(eventType)) { state.put("armed", false); log(name + " disarmed"); }
    }

    private void log(String s) { System.out.println("[Camera] " + s); }
}

class NotificationDevice extends AbstractDevice {
    public NotificationDevice(String name, Hub hub) {
        super(name, "Notifier", hub);
    }

    @Override
    public void onEvent(String eventType, Object data) {
        if ("MOTION_DETECTED".equals(eventType)) {
            Map<String, String> map = data instanceof Map ? (Map<String, String>) data : null;
            String src = map != null ? map.getOrDefault("source", "unknown") : "unknown";
            sendNotification("Motion detected by " + src);
        }
    }

    public void sendNotification(String msg) {
        log(name + " -> Notification: " + msg);
    }

    private void log(String s) { System.out.println("[Notifier] " + s); }
}

/* -------------------- GUI -------------------- */
class SmartHomeFrame extends JFrame {
    private final CentralHub hub = new CentralHub();
    private final DefaultListModel<String> deviceListModel = new DefaultListModel<>();
    private final JTextArea logArea = new JTextArea();
    private final JPanel statePanel = new JPanel();

    public SmartHomeFrame() {
        setTitle("SmartHome Hub — Mediator Pattern Demo");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(new Header(), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout());
        center.setBorder(new EmptyBorder(12,12,12,12));

        // left: device list and actions
        JPanel left = new JPanel(new BorderLayout());
        left.setPreferredSize(new Dimension(320, 0));
        left.setBorder(BorderFactory.createTitledBorder("Devices"));
        JList<String> deviceList = new JList<>(deviceListModel);
        left.add(new JScrollPane(deviceList), BorderLayout.CENTER);

        JPanel leftButtons = new JPanel(new GridLayout(0,1,6,6));
        JButton addLight = new JButton("Add Light");
        JButton addTherm = new JButton("Add Thermostat");
        JButton addCam = new JButton("Add Camera");
        JButton addNot = new JButton("Add Notifier");
        JButton removeBtn = new JButton("Remove Selected");
        leftButtons.add(addLight); leftButtons.add(addTherm); leftButtons.add(addCam); leftButtons.add(addNot); leftButtons.add(removeBtn);
        left.add(leftButtons, BorderLayout.SOUTH);

        center.add(left, BorderLayout.WEST);

        // center: state panel
        statePanel.setLayout(new BoxLayout(statePanel, BoxLayout.Y_AXIS));
        statePanel.setBorder(BorderFactory.createTitledBorder("Device States"));
        center.add(new JScrollPane(statePanel), BorderLayout.CENTER);

        // right: controls and logs
        JPanel right = new JPanel(new BorderLayout());
        right.setPreferredSize(new Dimension(360,0));
        right.setBorder(BorderFactory.createTitledBorder("Controls & Logs"));

        JPanel controls = new JPanel(new GridLayout(0,1,6,6));
        JButton simMotion = new JButton("Simulate Motion (Camera)");
        JButton allOff = new JButton("All Lights Off");
        JButton nightMode = new JButton("Night Mode");
        JButton awayMode = new JButton("Away Mode");
        controls.add(simMotion); controls.add(allOff); controls.add(nightMode); controls.add(awayMode);

        right.add(controls, BorderLayout.NORTH);

        logArea.setEditable(false);
        logArea.setRows(10);
        right.add(new JScrollPane(logArea), BorderLayout.CENTER);

        center.add(right, BorderLayout.EAST);

        add(center, BorderLayout.CENTER);

        // wiring behaviour
        // default sample devices
        LightDevice livingLight = new LightDevice("Living Room Light", hub);
        ThermostatDevice mainTherm = new ThermostatDevice("Main Thermostat", hub);
        CameraDevice frontCam = new CameraDevice("Front Door Camera", hub);
        NotificationDevice notifier = new NotificationDevice("Phone Notifier", hub);

        registerDeviceInUI(livingLight, new String[]{"MOTION_DETECTED","NIGHT_MODE","ALL_OFF"});
        registerDeviceInUI(mainTherm, new String[]{"MOTION_DETECTED","AWAY_MODE"});
        registerDeviceInUI(frontCam, new String[]{});
        registerDeviceInUI(notifier, new String[]{"MOTION_DETECTED"});

        // buttons
        addLight.addActionListener(e -> registerDeviceInUI(new LightDevice("Light " + (hub.getAllDevices().size()+1), hub), new String[]{"MOTION_DETECTED","NIGHT_MODE","ALL_OFF"}));
        addTherm.addActionListener(e -> registerDeviceInUI(new ThermostatDevice("Therm " + (hub.getAllDevices().size()+1), hub), new String[]{"MOTION_DETECTED","AWAY_MODE"}));
        addCam.addActionListener(e -> registerDeviceInUI(new CameraDevice("Cam " + (hub.getAllDevices().size()+1), hub), new String[]{}));
        addNot.addActionListener(e -> registerDeviceInUI(new NotificationDevice("Notifier " + (hub.getAllDevices().size()+1), hub), new String[]{"MOTION_DETECTED"}));

        removeBtn.addActionListener(e -> {
            int idx = deviceList.getSelectedIndex();
            if (idx >= 0) {
                String id = hub.getAllDevices().get(idx).getId();
                Device d = hub.getAllDevices().stream().filter(x -> x.getId().equals(id)).findFirst().orElse(null);
                if (d != null) {
                    hub.unregisterDevice(d);
                    refreshDeviceList(); refreshStatePanel(); log("Removed " + d.getName());
                }
            }
        });

        simMotion.addActionListener(e -> {
            // find the first camera
            Optional<Device> cam = hub.getAllDevices().stream().filter(d -> d.getType().equals("Camera")).findFirst();
            if (cam.isPresent()) {
                ((CameraDevice)cam.get()).detectMotion();
                refreshStatePanel();
                log("Simulated motion from " + cam.get().getName());
            } else log("No camera registered to simulate motion");
        });

        allOff.addActionListener(e -> {
            hub.publishEvent(new SystemDevice(hub), "ALL_OFF", null);
            refreshStatePanel();
        });

        nightMode.addActionListener(e -> {
            hub.publishEvent(new SystemDevice(hub), "NIGHT_MODE", null);
            refreshStatePanel();
        });

        awayMode.addActionListener(e -> {
            hub.publishEvent(new SystemDevice(hub), "AWAY_MODE", null);
            refreshStatePanel();
        });

        // refresh timers
        Timer t = new Timer(600, ev -> refreshStatePanel());
        t.start();

        refreshDeviceList(); refreshStatePanel();
    }

    private void registerDeviceInUI(Device d, String[] subscribeEvents) {
        hub.registerDevice(d);
        for (String ev : subscribeEvents) hub.subscribe(ev, d);
        refreshDeviceList(); refreshStatePanel(); log("Registered: " + d.getName() + " (" + d.getType() + ")");
    }

    private void refreshDeviceList() {
        deviceListModel.clear();
        for (Device d : hub.getAllDevices()) deviceListModel.addElement(d.getName() + " [" + d.getType() + "]");
    }

    private void refreshStatePanel() {
        statePanel.removeAll();
        for (Device d : hub.getAllDevices()) {
            JPanel p = new JPanel(new BorderLayout());
            p.setBorder(BorderFactory.createTitledBorder(d.getName()));
            JTextArea ta = new JTextArea();
            ta.setEditable(false);
            StringBuilder sb = new StringBuilder();
            sb.append("Type: ").append(d.getType()).append("\n");
            d.getState().forEach((k,v) -> sb.append(k).append(": ").append(v).append("\n"));
            ta.setText(sb.toString());
            p.add(ta, BorderLayout.CENTER);
            statePanel.add(p);
        }
        statePanel.revalidate(); statePanel.repaint();
    }

    private void log(String s) {
        String ts = new Date().toString();
        logArea.append("[" + ts + "] " + s + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
        System.out.println(s);
    }

    // a pseudo-device used to publish system-level events (no registration)
    static class SystemDevice extends AbstractDevice {
        public SystemDevice(Hub hub) { super("System", "System", hub); }
        @Override public void onEvent(String eventType, Object data) {}
    }
}

class Header extends JPanel {

    public Header() {
        setLayout(new BorderLayout());
        setBackground(new Color(33, 150, 243)); // Nice blue tone
        setPreferredSize(new Dimension(0, 60)); // Fixed height

        // Left-side Title
        JLabel titleLabel = new JLabel("\uD83C\uDFE0︎ Smart Home Security Dashboard");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 15, 0, 0));

        // Right-side status or logo
        JLabel statusLabel = new JLabel("\uD83D\uDCC8 Monitoring Active");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        statusLabel.setForeground(Color.WHITE);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 15));

        // Optional gradient effect
        setOpaque(false);
        JPanel bgPanel = getJPanel();
        bgPanel.add(titleLabel, BorderLayout.WEST);
        bgPanel.add(statusLabel, BorderLayout.EAST);
        add(bgPanel, BorderLayout.CENTER);
    }

    private JPanel getJPanel() {
        JPanel bgPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(33, 150, 243),
                        getWidth(), 0, new Color(30, 136, 229)
                );
                g2d.setPaint(gp);
                g2d.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        bgPanel.setLayout(new BorderLayout());
        return bgPanel;
    }
}

public class SmartHome_Mediator_GUI {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SmartHomeFrame().setVisible(true));
    }
}
