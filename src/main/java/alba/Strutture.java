package alba;

import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Material;
import org.bukkit.block.Block;

/** Strutture costruite dal plugin. "o" è il blocco al centro, a livello del pavimento + 1. */
final class Strutture {
    private Strutture() {}

    private static void box(Block o, int x1, int y1, int z1, int x2, int y2, int z2, Material m) {
        for (int x = x1; x <= x2; x++)
            for (int y = y1; y <= y2; y++)
                for (int z = z1; z <= z2; z++) o.getRelative(x, y, z).setType(m, false);
    }

    private static void rovina(Block o, int raggio, int alto, Material m) {
        for (int x = -raggio; x <= raggio; x++)
            for (int z = -raggio; z <= raggio; z++) {
                if (Math.abs(x) != raggio && Math.abs(z) != raggio) continue;
                if (Math.abs(x) <= 1 || Math.abs(z) <= 1) continue;
                int h = alto - ThreadLocalRandom.current().nextInt(3);
                for (int y = 0; y < h; y++) o.getRelative(x, y, z).setType(m, false);
            }
    }

    static void relitto(Block o) {
        box(o, -8, -1, -3, 8, -1, 3, Material.COARSE_DIRT);
        box(o, -8, 0, -3, 8, 5, 3, Material.AIR);
        for (int x = -7; x <= 7; x++) {
            if (x == 2 || x == 3) continue;
            box(o, x, 0, -2, x, 2, -2, Material.LIGHT_GRAY_CONCRETE);
            box(o, x, 0, 2, x, 2, 2, Material.LIGHT_GRAY_CONCRETE);
            box(o, x, 3, -1, x, 3, 1, Material.IRON_BLOCK);
        }
        box(o, -2, 1, -9, 1, 1, -3, Material.SMOOTH_STONE);
        box(o, -2, 1, 3, 1, 1, 6, Material.SMOOTH_STONE);
        box(o, -7, 3, 0, -6, 6, 0, Material.RED_CONCRETE);
        o.getRelative(5, 0, 0).setType(Material.CAMPFIRE);
        o.getRelative(-4, 0, 1).setType(Material.COBWEB);
    }

    static void laboratorio(Block o) {
        box(o, -7, -1, -7, 7, -1, 7, Material.SMOOTH_STONE);
        box(o, -7, 0, -7, 7, 6, 7, Material.AIR);
        rovina(o, 7, 6, Material.GRAY_CONCRETE);
        for (int x : new int[]{-4, 4})
            for (int z : new int[]{-4, 4}) {
                box(o, x - 1, 0, z - 1, x + 1, 2, z + 1, Material.IRON_BARS);
                box(o, x, 0, z, x, 1, z, Material.SLIME_BLOCK);
                o.getRelative(x, 3, z).setType(Material.SEA_LANTERN);
            }
    }

    static void nido(Block o) {
        box(o, -6, -1, -6, 6, -1, 6, Material.SCULK);
        box(o, -6, 0, -6, 6, 5, 6, Material.AIR);
        rovina(o, 6, 5, Material.OBSIDIAN);
        o.getRelative(0, 0, 0).setType(Material.RESPAWN_ANCHOR);
        o.getRelative(0, 2, 0).setType(Material.END_CRYSTAL);
    }

    static void torre(Block o) {
        box(o, -3, -1, -3, 3, -1, 3, Material.CRACKED_STONE_BRICKS);
        box(o, -3, 0, -3, 3, 11, 3, Material.AIR);
        rovina(o, 3, 10, Material.CRACKED_STONE_BRICKS);
        box(o, -2, 6, -2, 2, 6, 2, Material.SPRUCE_PLANKS);
        for (int y = 0; y <= 6; y++) o.getRelative(2, y, 2).setType(Material.SCAFFOLDING, false);
        o.getRelative(-2, 7, -2).setType(Material.LANTERN);
    }

    static void santuario(Block altare, boolean rovine) {
        Material pietra = rovine ? Material.POLISHED_BLACKSTONE_BRICKS : Material.PURPUR_BLOCK;
        Material colonna = rovine ? Material.CHISELED_DEEPSLATE : Material.PURPUR_PILLAR;
        box(altare, -9, -1, -9, 9, -1, 9, pietra);
        for (int i = -9; i <= 9; i += 6)
            for (int j = -9; j <= 9; j += 6) {
                if (Math.abs(i) != 9 && Math.abs(j) != 9) continue;
                box(altare, i, -12, j, i, 5, j, colonna);
                altare.getRelative(i, 6, j).setType(rovine ? Material.SOUL_LANTERN : Material.END_ROD);
            }
        box(altare, -9, 5, -9, 9, 5, -9, pietra);
        box(altare, -9, 5, 9, 9, 5, 9, pietra);
    }
}
