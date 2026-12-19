package me.anas.badutils;

import java.util.ArrayList;
import java.util.List;

public class ExplosionPreset {

    public String id;
    public String name = "";
    public String icon = "TNT";
    public double radius = 4.0;
    public boolean blockDamage = true;
    public boolean fire;
    public boolean entityDamage = true;
    public boolean knockback = true;
    public boolean particles = true;
    public boolean sound = true;
    public int fuseSeconds;

    // Who may use this preset / its item. Blank = badutils.explosion.<id>
    public String permission = "";
    // How the preset item looks. Blank name = preset name, blank lore =
    // the default flavor line.
    public String itemName = "";
    public List<String> itemLore = new ArrayList<>();
    public boolean itemGlow;
    public int itemModelData = 2200;

    public ExplosionPreset(String id) {
        this.id = id;
    }

    public String permissionNode() {
        return permission.isBlank() ? "badutils.explosion." + id : permission;
    }

    public ExplosionPreset copy() {
        ExplosionPreset p = new ExplosionPreset(id);
        p.name = name;
        p.icon = icon;
        p.radius = radius;
        p.blockDamage = blockDamage;
        p.fire = fire;
        p.entityDamage = entityDamage;
        p.knockback = knockback;
        p.particles = particles;
        p.sound = sound;
        p.fuseSeconds = fuseSeconds;
        p.permission = permission;
        p.itemName = itemName;
        p.itemLore = new ArrayList<>(itemLore);
        p.itemGlow = itemGlow;
        p.itemModelData = itemModelData;
        return p;
    }
}
