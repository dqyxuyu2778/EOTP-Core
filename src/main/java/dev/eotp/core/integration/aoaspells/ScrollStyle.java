package dev.eotp.core.integration.aoaspells;

import java.util.*;

/** The scroll id selects both the visual vocabulary and the matching Iron spell profile. */
public enum ScrollStyle {
    FIRE("fire_staff", 0xff341f, 0xffc033, Route.BOLT, true),
    FIREFLY("firefly_staff", 0xffab08, 0xecff8d, Route.BOLT, true),
    AQUATIC("aquatic_staff", 0x225cff, 0x71faff, Route.BOLT, true),
    WATER("water_staff", 0x1538ff, 0x5abfff, Route.BOLT, true),
    WIND("wind_staff", 0xe9fbff, 0x8bffe3, Route.BOLT, true),
    BARON("baron_staff", 0xe91830, 0xffa497, Route.BOLT, true),
    POWER("power_staff", 0xffe619, 0xff9851, Route.BOLT, true),
    MECHA("mecha_staff", 0xffbe1e, 0xfff2b0, Route.BOLT, true),
    GHOUL("ghoul_staff", 0xc140d7, 0xff83f0, Route.BOLT, false),
    HAUNTERS("haunters_staff", 0xb533ee, 0xeec1ff, Route.BOLT, true),
    POISON("poison_staff", 0x52f207, 0xd7ff65, Route.BOLT, true),
    NOXIOUS("noxious_staff", 0x35eb08, 0xbcf80b, Route.BOLT, true),
    WITHER("wither_staff", 0x251932, 0xa686cf, Route.BOLT, true),
    PRIMORDIAL("primordial_staff", 0xf8ffff, 0xbcaeff, Route.BOLT, true),
    UNDERWORLD("underworld_staff", 0x242239, 0xea564a, Route.BOLT, true),
    CELESTIAL("celestial_staff", 0xffe92b, 0xfff7d3, Route.FALL, false),
    METEOR("meteor_staff", 0xff910d, 0xffd379, Route.FALL, false),
    FIRESTORM("firestorm_staff", 0xff2010, 0xff813d, Route.FALL, false),
    NIGHTMARE("nightmare_staff", 0xbd37d3, 0x5efa5c, Route.FALL, false),
    TANGLE("tangle_staff", 0x3df40a, 0xc7ff76, Route.FALL, false),
    LUNAR("lunar_staff", 0xf5ffff, 0xb8d5ff, Route.FALL, false),
    MOONLIGHT("moonlight_staff", 0x14eeff, 0xb2fff7, Route.FALL, false),
    STRIKER("striker_staff", 0x82bfff, 0xf6ffff, Route.MARK, false),
    LIGHTNING("lightning_staff", 0xa589ff, 0xc8eeff, Route.MARK, false),
    DESTRUCTION("destruction_staff", 0xe95638, 0x912eff, Route.BOLT, true),
    SUN("sun_staff", 0xffda1c, 0xff6724, Route.BOLT, true),
    CANDY("candy_staff", 0xff6abc, 0x81fcff, Route.FIELD, false),
    JOKER("joker_staff", 0xae62ff, 0xff897a, Route.FIELD, false),
    CONCUSSION("concussion_staff", 0xffa33c, 0xfff6c7, Route.FIELD, false),
    ATLANTIC("atlantic_staff", 0x036aff, 0x55efeb, Route.FIELD, false),
    SHOW("show_staff", 0xf66bff, 0x62eaff, Route.FIELD, false),
    LIGHTSHINE("lightshine", 0xffe570, 0xfffadc, Route.FIELD, false),
    ROSIDIAN("rosidian_staff", 0x99603e, 0xff497d, Route.BOLT, true),
    SHYRE("shyre_staff", 0x0fffff, 0xf8e1a2, Route.BOLT, true),
    ULTIMATUM("ultimatum_staff", 0x1cefff, 0x755fff, Route.BOLT, true),
    AMBER("amber_staff", 0xff9827, 0xfff188, Route.FIELD, false),
    CORAL("coral_staff", 0xff795e, 0x55edd9, Route.FIELD, false),
    REJUVENATION("rejuvenation_staff", 0x45f697, 0xffea9f, Route.FIELD, false),
    NATURE("nature_staff", 0x77fb49, 0xf5ff8e, Route.FIELD, false),
    FUNGAL("fungal_staff", 0xb47dd7, 0xf79064, Route.FIELD, false),
    SURGE("surge_staff", 0x1db9ff, 0x86fff1, Route.FIELD, false),
    WIZARDS("wizards_staff", 0x9e65ff, 0xfbe285, Route.FIELD, false),
    RUNIC("runic_staff", 0x41e3ba, 0x9b64f5, Route.FIELD, false);

    public enum Route { BOLT, FALL, MARK, FIELD }
    public final String staff, spell;
    public final int color, accent;
    public final Route route;
    public final boolean ring;
    ScrollStyle(String id, int a, int b, Route route, boolean ring) {
        staff=id;
        spell="eotp_core:aoa_"+id;
        color=a;
        accent=b;
        this.route=route;
        this.ring=ring;
    }
    private static final Map<String,ScrollStyle> NAMES = new HashMap<>();
    private static final ScrollStyle[] ORDER=values();
    public static final Set<String> RING;
    static {
        var allowed = new LinkedHashSet<String>();
        for (ScrollStyle style:ORDER) {
            if (NAMES.put(style.staff,style)!=null || NAMES.put(style.spell,style)!=null)
                throw new IllegalStateException(style.spell);
            if (style.ring) allowed.add(style.staff);
        }
        RING=Collections.unmodifiableSet(allowed);
    }
    public static ScrollStyle get(String id) { return NAMES.get(id); }
    public static ScrollStyle fromWire(int id) { return id>=0 && id<ORDER.length ? ORDER[id] : null; }
    public boolean shot() { return route==Route.BOLT || route==Route.FALL; }
    public boolean sustained() { return this==SUN || this==DESTRUCTION || this==HAUNTERS; }
    public double scale(boolean channel) { return channel ? .65 : 1.; }
    public double trail(boolean channel) { return channel ? .60 : 1.; }
    public int holdTicks(boolean channel) {
        if (route==Route.FIELD || route==Route.MARK) return this==RUNIC?36:32;
        if (this==ROSIDIAN || this==ULTIMATUM || this==NOXIOUS) return channel?14:28;
        return channel?7:18;
    }
}
