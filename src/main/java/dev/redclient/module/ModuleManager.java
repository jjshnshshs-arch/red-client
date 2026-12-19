package dev.redclient.module;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ModuleManager {
    private ModuleManager() {}

    private static final List<Module> ALL = new ArrayList<>();
    private static final Map<String, Module> BY_NAME = new HashMap<>();

    public static void register(Module m) {
        ALL.add(m);
        BY_NAME.put(m.name.toLowerCase(), m);
    }

    public static Module get(String name) {
        return BY_NAME.get(name.toLowerCase());
    }

    public static List<Module> all() {
        return ALL;
    }

    public static List<Module> byTab(Tab tab) {
        List<Module> out = new ArrayList<>();
        for (Module m : ALL) if (m.tab == tab) out.add(m);
        return out;
    }

    public static boolean scannerNeeded() {
        for (Module m : ALL) if (m.usesScan && m.isEnabled()) return true;
        return false;
    }

    public static void init() {
        // Registration order = HUD draw order (left-hand panels stack top to bottom)
        UiModules.register();
        EspModules.register();
        BaseModules.register();
        MovementModules.register();
    }
}
