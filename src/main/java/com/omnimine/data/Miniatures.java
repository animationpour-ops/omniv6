package com.omnimine.data;

import java.util.Base64;
import java.util.EnumMap;
import java.util.Map;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * GENERE par gen_structures.py a partir de structs_dsl.py : ne pas modifier a la main.
 * Vignettes de secours des objets « Structure : X » qui n'ont pas de vignette de la vraie structure (objet du
 * mode creatif ou donne par commande) : meme format que Thumb, cases compressees (zlib) puis codees en base64.
 */
public final class Miniatures {
    private static final Map<StructureKind, Thumb> CACHE = new EnumMap<>(StructureKind.class);

    public static synchronized Thumb of(StructureKind kind) {
        Thumb t = CACHE.get(kind);
        if (t == null) {
            t = build(kind);
            CACHE.put(kind, t);
        }
        return t;
    }

    private static Thumb build(StructureKind kind) {
        if (kind == StructureKind.VILLAGE) {
            return village();
        }
        if (kind == StructureKind.PILLAGER_OUTPOST) {
            return pillager_outpost();
        }
        if (kind == StructureKind.WOODLAND_MANSION) {
            return woodland_mansion();
        }
        if (kind == StructureKind.OCEAN_MONUMENT) {
            return ocean_monument();
        }
        if (kind == StructureKind.DESERT_PYRAMID) {
            return desert_pyramid();
        }
        if (kind == StructureKind.JUNGLE_TEMPLE) {
            return jungle_temple();
        }
        if (kind == StructureKind.NETHER_FORTRESS) {
            return nether_fortress();
        }
        if (kind == StructureKind.BASTION) {
            return bastion();
        }
        if (kind == StructureKind.END_CITY) {
            return end_city();
        }
        if (kind == StructureKind.STRONGHOLD) {
            return stronghold();
        }
        if (kind == StructureKind.ANCIENT_CITY) {
            return ancient_city();
        }
        return make(1, 1, 1, new String[0], "");
    }

    private static Thumb village() {
        return make(21, 15, 21, new String[] {
            "minecraft:cobblestone",
            "minecraft:spruce_planks",
            "minecraft:oak_planks",
            "minecraft:stone_bricks",
            "minecraft:oak_log",
            "minecraft:ladder[facing=south]",
            "minecraft:glass"
        }, 
            "eNrtl4EOgyAMRFuB7f//eNN2BLQ6GIol60vIcgeptecSRWS89xhxM9FkdYX5uTSBCTtm+oPZEb/iuynWrGip75RWGYFIeJ8Pa+WA"
            + "FsGq3AwOspqpKkdsGuEBggmlJsLeIA4R76h5SsLka1oqDe4JtAhWFlzDlDoF1+1ZujQ4/DG4G6c0EbkiGU3emncTc1E1plRTurrC"
            + "4IaZUr7FakpKRlVhSjWH/sfpndK20a2aIDNJiSdPQVNweqdU1uiBOh/9wWmYkkJGDe7vWT5Jt+ZDMl2LaZxL4KW9pmHBWXAWXJ+3"
            + "VelD817TuCDkFnNEXjtbCiY="
        );
    }

    private static Thumb pillager_outpost() {
        return make(9, 21, 9, new String[] {
            "minecraft:dark_oak_planks",
            "minecraft:cobblestone",
            "minecraft:dark_oak_log",
            "minecraft:ladder[facing=south]"
        }, 
            "eNrtktEKgCAMRXe9/v835yZcorKihAw8isyNHR9cSp0xwbjTrORynLV4HtAj79rzAyGcUkIIEduuAnVNYRVaQyg+F85fHkOIQzIe"
            + "w/KML25GYz0udzLyUIl3yDO+EL1ZAP+kA6A="
        );
    }

    private static Thumb woodland_mansion() {
        return make(21, 19, 15, new String[] {
            "minecraft:dark_oak_planks",
            "minecraft:cobblestone",
            "minecraft:dark_oak_stairs[facing=north,half=bottom]",
            "minecraft:dark_oak_stairs[facing=south,half=bottom]",
            "minecraft:dark_oak_log",
            "minecraft:glass",
            "minecraft:ladder[facing=south]"
        }, 
            "eNrtl4EOgyAMRFu2sv//4ykDJ6NZQGxV7JGYeqJnX4RE50wbBawoXMuOAMvcVyrcyoT9TCrfRyaIT49dz2dL7/Ui56eRHhLqFnS+"
            + "ML0iut702PsHXezd0KmgswWb9d6ADmdlRwBMWlXfEvczqfBIJuhP+k/vveiKaShjsl+dXnovOj+NdHuoW9LZ3UYNXW8617uhU0Fn"
            + "C9b2Ojl0T07ITMQ7mw9OxnMzpXqNx1OC0ng8j6V0FZ5XoXQsz/EoSfC8M6V6IbK/5afTG8x/DT8="
        );
    }

    private static Thumb ocean_monument() {
        return make(19, 14, 19, new String[] {
            "minecraft:prismarine_bricks",
            "minecraft:dark_prismarine",
            "minecraft:prismarine",
            "minecraft:sea_lantern",
            "minecraft:gold_block"
        }, 
            "eNrtVgEOgyAMRGn//+Xp1FlqGZQBg6SXYMqluZSzUpfF0AVOgJDE85pQ6w5GnUtPPbXaVX87GTdVAmy5wfqhCODaSi1E5FrokGvR"
            + "rD51BVpvn47d6Vce/tXRKaNVVM9SSzt65bg+TJJiFKHue4qEZnQjowO/5rs6pqBy/jBiw5ACzNXkMGR+WUcP1dGS0d77z3aPsylB"
            + "a1Sq4hnLsUny2DtCHbGQ9f1lst5wrGOqUkkTap/RjB7ZaHFoRmLF9ZSkroeaypFvfMapAABl1Gh4AV8fBzQ="
        );
    }

    private static Thumb desert_pyramid() {
        return make(21, 11, 21, new String[] {
            "minecraft:sandstone",
            "minecraft:chiseled_sandstone",
            "minecraft:orange_terracotta",
            "minecraft:blue_terracotta",
            "minecraft:cut_sandstone"
        }, 
            "eNrtl+EOAiEMgxnq+7+yyamsmw2MXBDOUP+QLzXL2iOnIvOVy4fR1Z2TlKio8dvbD83cNxR0KcwHyhZS5wgYnZ5eu9iNkvlCH9R8"
            + "6hX16OZ1QG+qQizuA00gCiG6hnMEjE43xcHuWkcFlhQhz9+JXmHx9809UPjAYSAANbqWcwSMTsficHfBQ0kJD4vqjioQilMIgSAs"
            + "0TWdI2B0Ot2I7X5t0ZerkJN7y9SdI2B4euvnwtbWtW7nSnDrZJ3kz0Y6A3dFE+skMEnQubWWHv+83BMa6gUF"
        );
    }

    private static Thumb jungle_temple() {
        return make(15, 11, 15, new String[] {
            "minecraft:mossy_cobblestone",
            "minecraft:cobblestone"
        }, 
            "eNrtkksOgCAMRAv3P7TGAP2kxmkousBZ8QRqy0wpm4nMmljFw3qt683uDOKV+yfZf8MNBqxGatoTZSkPuQ3gcAgDlXXPWvQgaaiH"
            + "1L1GDocwUHlGtjJvfIp5AxqzOQ4NR1BWo/4vHsEkh9X7Ug7mOPQPiEV4IMdoBA1HffedCCY4jOMKHb62A9w="
        );
    }

    private static Thumb nether_fortress() {
        return make(13, 15, 21, new String[] {
            "minecraft:nether_bricks",
            "minecraft:chiseled_nether_bricks",
            "minecraft:ladder[facing=south]"
        }, 
            "eNrtluEOgCAIhMHe/53zB2VE1h/kdPG5Nplt3k66ZF4EqpyTgYXdlTZ5gxqgQiQ1sfJY/FaWMiQC2dXJEHMCaYi7Iap5AyiKiyFS"
            + "ELIw0sI6RJ/FtH+ZeEPwOQr/ZNKQ7wyhzJDskNdQ5V+HaqnXhWOU/jUCstLXNtSQ5/kMQLSlITd2AxoEZw=="
        );
    }

    private static Thumb bastion() {
        return make(17, 13, 17, new String[] {
            "minecraft:blackstone",
            "minecraft:polished_blackstone_bricks",
            "minecraft:chiseled_polished_blackstone",
            "minecraft:polished_basalt",
            "minecraft:gilded_blackstone",
            "minecraft:gold_block"
        }, 
            "eNrtVu0OgyAMvHXC+z/ymPCjXxvUqJPFGiM92tq7oEBElGi19nhI6wOpn5LCRX/2WlKCwJhKKYCc9oGlecvHCCC9TQDtjgC6xoY+"
            + "BFA5go86dpxAFsg5R4G9+4gL9JRWADntA6yx0ZRDgHAflSP46IQVZIsOLqkQ4L1lkk9sMoE422v9g/YHboHOFkju9HXjFwkF4IeF"
            + "4jkSzgIYLpat0cMRiNi1CsQjIH3AOUpdNsJwsWwHBNI1dATmtQ1sb4HCbPMX7/+sy/YFPUgGOw=="
        );
    }

    private static Thumb end_city() {
        return make(13, 20, 13, new String[] {
            "minecraft:purpur_block",
            "minecraft:end_stone_bricks",
            "minecraft:purpur_pillar",
            "minecraft:purpur_pillar[axis=y]",
            "minecraft:ladder[facing=south]",
            "minecraft:end_rod[facing=up]"
        }, 
            "eNrdlNsOxRAQRWf2mfb/P7kM05I0JyLUZT+I1QsLGcyLRLI++RzacgAaCOqmT52bA+34dm5RgODjWkEiCiT/jAFRL1I/mf7ozW0Z"
            + "0Zf6OqasevoTW4Xo+uJeswE1A4klI1QZCZfBAqLhMoAOgCgKA2oGWt02T+2OfnT0zzxbi2YVd98Hr2/aQetkA3OyR6XwVfYW7XW8"
            + "G4pWQL/8QgqAyj57YFTOHoNex7ME/A=="
        );
    }

    private static Thumb stronghold() {
        return make(17, 14, 17, new String[] {
            "minecraft:stone_bricks",
            "minecraft:mossy_stone_bricks",
            "minecraft:bookshelf",
            "minecraft:end_portal_frame[eye=false,facing=east]",
            "minecraft:end_portal_frame[eye=false,facing=north]",
            "minecraft:end_portal_frame[eye=false,facing=south]",
            "minecraft:end_portal_frame[eye=false,facing=west]"
        }, 
            "eNrtlI0KwyAMhM90uvd/4/VnpSaRRh06pJ5Ymg+NySE692yRGBmCw6U12lAE9nC5tCFwHeBMFwH+eyRHGVA55CmqDlU8D3W331XN"
            + "DUqAEAIDr3W+ywC898YpAxv0f9DLoFH8qDbo1zdoGjQNmgZNg5oZBBEoMLCqmlMWGzkgtmAckGWQ8CPn0vEVEEmRBuKe9wK3hVV0"
            + "S0QRoF0GQJ5I7k2A81MArKRWTY26bST14tugtz49uQbR"
        );
    }

    private static Thumb ancient_city() {
        return make(19, 13, 19, new String[] {
            "minecraft:deepslate_tiles",
            "minecraft:deepslate_bricks",
            "minecraft:chiseled_deepslate",
            "minecraft:polished_deepslate",
            "minecraft:sculk",
            "minecraft:soul_lantern[hanging=true]"
        }, 
            "eNrtl4sOwiAMRQsF//+THY9BocUAE10WbgLKXSn1DEzQmkspq5xS7yxVujvqYxQXItZjBASqY4ylc3iooZZuWYa0dhSAdaqs2MYt"
            + "nmu6LmoJJERejmqwMVK9EWjJyksPWovqeizoldYG/UTQRhCbaAxLbwwromkVP2hk4mJrqi6JBOflFfYxpsHe0Yt2dEl1g74/6Jf/"
            + "mvofgO5d8Xug6xWvgFZUHjQUlksGVZQfhzDaywLSrql3xf5s0FE77QUSEi+BaidoZvme6HzwcKsPjgy6PgnyUWDnxaUPl07/Qao7"
            + "3WiRoBwF6WG8yWWLR1lhYrZseyItQojKpaV1spuisltcjQZ5Tb9auKb45/Vfa0LTvN7BWA3w"
        );
    }

    private static Thumb make(int sx, int sy, int sz, String[] palette, String packed) {
        byte[] cells = new byte[sx * sy * sz];
        try {
            Inflater inflater = new Inflater();
            inflater.setInput(Base64.getDecoder().decode(packed));
            int n = 0;
            while (n < cells.length && !inflater.finished()) {
                int r = inflater.inflate(cells, n, cells.length - n);
                if (r == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    break;
                }
                n += r;
            }
            inflater.end();
        } catch (DataFormatException | IllegalArgumentException e) {
            // cases vides : la vignette de secours est alors invisible, rien d'autre ne casse
        }
        return new Thumb(sx, sy, sz, palette, cells);
    }

    private Miniatures() {}
}
