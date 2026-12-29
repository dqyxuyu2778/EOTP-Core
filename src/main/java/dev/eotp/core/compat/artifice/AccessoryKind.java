package dev.eotp.core.compat.artifice;
public enum AccessoryKind {
 GOLDEN_FURY(0xffd34d), ELECTINATOR(0xffed64), COLOUR_CANNON(0xff4865), TERRA_BLADE(0x62d458),
 LIGHTNING_STRIKE(0x97dcff), ECHO_ROUND_II(0xad65ed), EXTENDED_MAGAZINE_I(0xc08c55),
 EXTENDED_MAGAZINE_II(0xc9e7ed), EXTENDED_MAGAZINE_III(0xf9cf54), MALEDICTUS(0x6cf3cd),
 IGNIS(0x53dce9), EMBER_RAY(0xff7226), POTION_BULLET(0xd252e9);
 public final int color; AccessoryKind(int color){this.color=color;}
 public String id(){return name().toLowerCase(java.util.Locale.ROOT);}
 public boolean singleShot(){return this==MALEDICTUS||this==IGNIS;}
 public int extraCapacity(){return switch(this){case EXTENDED_MAGAZINE_I->10;case EXTENDED_MAGAZINE_II->20;case EXTENDED_MAGAZINE_III->30;default->0;};}
}
