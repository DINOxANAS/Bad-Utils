package me.anas.badutils;

import java.util.ArrayList;
import java.util.List;

// A scene chains director presets with delays: step 1 runs after its
// delay, step 2 after its delay, and so on (delays are cumulative).
public class Scene {

    public static class Step {
        public String presetId;
        public int delaySeconds;

        public Step(String presetId, int delaySeconds) {
            this.presetId = presetId;
            this.delaySeconds = delaySeconds;
        }

        public Step copy() {
            return new Step(presetId, delaySeconds);
        }
    }

    public String id;
    public String name = "";
    public String icon = "NETHER_STAR";

    // Who may run this scene / its item. Blank = badutils.scene.<id>
    public String permission = "";
    // How the scene item looks. Blank name = scene name.
    public String itemName = "";
    public List<String> itemLore = new ArrayList<>();
    public boolean itemGlow;
    public int itemModelData = 2300;

    public List<Step> steps = new ArrayList<>();

    public Scene(String id) {
        this.id = id;
    }

    public String permissionNode() {
        return permission.isBlank() ? "badutils.scene." + id : permission;
    }

    public int totalSeconds() {
        int total = 0;
        for (Step step : steps) {
            total += step.delaySeconds;
        }
        return total;
    }

    public Scene copy() {
        Scene s = new Scene(id);
        s.name = name;
        s.icon = icon;
        s.permission = permission;
        s.itemName = itemName;
        s.itemLore = new ArrayList<>(itemLore);
        s.itemGlow = itemGlow;
        s.itemModelData = itemModelData;
        for (Step step : steps) {
            s.steps.add(step.copy());
        }
        return s;
    }
}
