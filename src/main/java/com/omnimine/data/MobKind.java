package com.omnimine.data;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/**
 * Les vingt-six mobs que la pioche sait miner. Chacun donne un item avec un seul pouvoir. L'Ender Dragon se mine
 * aussi, mais il n'a ni pouvoir ni objet : le miner le tue (voir {@link #isDragon}).
 */
public enum MobKind {
    SKELETON("skeleton", EntityType.SKELETON, 0xE6E6D2, 50, 20 * 6),
    CREEPER("creeper", EntityType.CREEPER, 0x58E04A, 50, 20 * 9),
    ZOMBIE("zombie", EntityType.ZOMBIE, 0x7CB85A, 45, 20 * 7),
    SPIDER("spider", EntityType.SPIDER, 0xD03A3A, 45, 20 * 8),
    GUARDIAN("guardian", EntityType.GUARDIAN, 0x3FE0D0, 70, 20 * 10),
    VILLAGER("villager", EntityType.VILLAGER, 0x39D36B, 40, 20 * 7),
    IRON_GOLEM("iron_golem", EntityType.IRON_GOLEM, 0xD9D9E6, 110, 20 * 9),
    ENDERMAN("enderman", EntityType.ENDERMAN, 0xB04CFF, 80, 20 * 6),

    // ---- v6 : seize mobs de plus
    BLAZE("blaze", EntityType.BLAZE, 0xFF9A1E, 60, 20 * 8),
    GHAST("ghast", EntityType.GHAST, 0xFF6A2A, 90, 20 * 10),
    WITHER_SKELETON("wither_skeleton", EntityType.WITHER_SKELETON, 0x7A68A8, 75, 20 * 9),
    WITCH("witch", EntityType.WITCH, 0x9B4FD6, 55, 20 * 8),
    SLIME("slime", EntityType.SLIME, 0x7EE05A, 45, 20 * 9),
    PHANTOM("phantom", EntityType.PHANTOM, 0x4FA8E8, 60, 20 * 9),
    WARDEN("warden", EntityType.WARDEN, 0x28D3C0, 160, 20 * 12),
    SHULKER("shulker", EntityType.SHULKER, 0xB88CD8, 50, 20 * 8),
    EVOKER("evoker", EntityType.EVOKER, 0xD8E8A0, 70, 20 * 8),
    RAVAGER("ravager", EntityType.RAVAGER, 0xB08A64, 100, 20 * 9),
    DROWNED("drowned", EntityType.DROWNED, 0x3C9BFF, 55, 20 * 10),
    CHICKEN("chicken", EntityType.CHICKEN, 0xFFF0C8, 30, 20 * 7),
    COW("cow", EntityType.COW, 0xC48A4A, 40, 20 * 10),
    WOLF("wolf", EntityType.WOLF, 0xD8D8D8, 40, 20 * 12),
    BEE("bee", EntityType.BEE, 0xF5C518, 35, 20 * 10),
    SNOW_GOLEM("snow_golem", EntityType.SNOW_GOLEM, 0xBFE8FF, 45, 20 * 10),
    PIG("pig", EntityType.PIG, 0xF5A0B0, 30, 20 * 9),
    SHEEP("sheep", EntityType.SHEEP, 0xF2F2F2, 35, 20 * 12);

    public final String id;
    public final EntityType<?> type;
    /** Couleur des effets visuels. */
    public final int color;
    /** Temps de minage de base, en ticks. */
    public final int mineTicks;
    /** Recharge du pouvoir, en ticks. */
    public final int cooldown;

    MobKind(String id, EntityType<?> type, int color, int mineTicks, int cooldown) {
        this.id = id;
        this.type = type;
        this.color = color;
        this.mineTicks = mineTicks;
        this.cooldown = cooldown;
    }

    /** Temps de minage de l'Ender Dragon, en ticks. */
    public static final int DRAGON_TICKS = 200;
    /** Couleur des effets visuels du dragon. */
    public static final int DRAGON_COLOR = 0xC060FF;

    /** L'Ender Dragon ou l'une de ses parties (la tete, le corps, les ailes sont des entites a part). */
    public static boolean isDragon(Entity e) {
        return e.getType() == EntityType.ENDER_DRAGON;
    }

    /** Une entite que la pioche sait miner : l'un des vingt-six mobs, ou le dragon. */
    public static boolean minable(Entity e) {
        return of(e) != null || isDragon(e);
    }

    public static MobKind of(Entity e) {
        for (MobKind k : values()) {
            if (e.getType() == k.type) {
                return k;
            }
        }
        return null;
    }
}
