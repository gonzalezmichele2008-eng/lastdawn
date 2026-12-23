package alba;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

class Extra implements Listener {
    record Ricetta(String id, int quanti, String costo) {}
    static final List<Ricetta> RICETTE = List.of(
            new Ricetta("antidoto", 1, "tessuto:6,GLASS_BOTTLE:1"),
            new Ricetta("siringa", 1, "tessuto:2,GOLDEN_CARROT:1"),
            new Ricetta("medikit", 1, "tessuto:2,PAPER:1"),
            new Ricetta("granata", 4, "tessuto:1,GUNPOWDER:2"),
            new Ricetta("pistola", 1, "tessuto:3,IRON_INGOT:4"),
            new Ricetta("fucile", 1, "frammento:4,IRON_INGOT:6"),
            new Ricetta("cannone", 1, "circuito:6,cuore:2,TNT:3"),
            new Ricetta("tuta", 1, "tessuto:3,LEATHER_CHESTPLATE:1"),
            new Ricetta("visore", 1, "tessuto:4,IRON_HELMET:1,GLOWSTONE_DUST:4"),
            new Ricetta("elmo_assalto", 1, "frammento:4,IRON_HELMET:1"),
            new Ricetta("corazza_assalto", 1, "frammento:6,cuore:1,IRON_CHESTPLATE:1"),
            new Ricetta("gambali_assalto", 1, "frammento:5,IRON_LEGGINGS:1"),
            new Ricetta("stivali_assalto", 1, "frammento:4,IRON_BOOTS:1"),
            new Ricetta("elmo_alieno", 1, "circuito:5,cuore:1,DIAMOND_HELMET:1"),
            new Ricetta("corazza_aliena", 1, "circuito:8,cuore:3,DIAMOND_CHESTPLATE:1"),
            new Ricetta("gambali_alieno", 1, "circuito:6,cuore:2,DIAMOND_LEGGINGS:1"),
            new Ricetta("stivali_alieno", 1, "circuito:5,cuore:1,DIAMOND_BOOTS:1"),
            new Ricetta("chiave_rovine", 1, "tessuto:8,IRON_INGOT:8"),
            new Ricetta("stazione", 1, "IRON_BLOCK:2,REDSTONE_BLOCK:1,tessuto:4"),
            new Ricetta("nucleo", 1, "frammento:6,IRON_BLOCK:1"),
            new Ricetta("lama", 1, "frammento:4,IRON_SWORD:1"),
            new Ricetta("mazza", 1, "frammento:4,cuore:2,IRON_BLOCK:2"),
            new Ricetta("stivali", 1, "circuito:3,IRON_BOOTS:1"),
            new Ricetta("falce", 1, "circuito:5,cuore:2,DIAMOND_HOE:1"),
            new Ricetta("plasma", 1, "circuito:6,LIGHTNING_ROD:1"),
            new Ricetta("radiofaro", 1, "circuito:6,REDSTONE_BLOCK:1"),
            new Ricetta("navicella", 1, "circuito:8,cuore:3,IRON_BLOCK:4"));
    static final List<String> NUOVI = List.of("cuore", "tavolo", "diario", "visore",
            "pistola", "fucile", "cannone",
            "elmo_assalto", "corazza_assalto", "gambali_assalto", "stivali_assalto",
            "elmo_alieno", "corazza_aliena", "gambali_alieno", "stivali_alieno",
            "mazza", "falce", "chiave_rovine", "navicella", "stazione");

    final UltimaAlba a;
    String missione;
    int tempoMissione;
    Location meta;
    long prossimoBarile;
    final List<Location> tavoli, stazioni;
    final Map<UUID, Long> armaCooldown = new HashMap<>();

    @SuppressWarnings("unchecked")
    Extra(UltimaAlba a) {
        this.a = a;
        tavoli = new ArrayList<>((List<Location>) a.getConfig().getList("tavoli", new ArrayList<>()));
        stazioni = new ArrayList<>((List<Location>) a.getConfig().getList("stazioni", new ArrayList<>()));
        ShapelessRecipe r = new ShapelessRecipe(new NamespacedKey(a, "tavolo"), nuovo("tavolo"));
        r.addIngredient(Material.CRAFTING_TABLE);
        r.addIngredient(Material.IRON_INGOT);
        r.addIngredient(Material.IRON_INGOT);
        r.addIngredient(Material.COAL);
        Bukkit.addRecipe(r);
    }

    ItemStack nuovo(String n) {
        return switch (n) {
            case "cuore" -> a.oggetto(Material.ECHO_SHARD, "cuore", "Cuore mutante");
            case "tavolo" -> a.oggetto(Material.SMITHING_TABLE, "tavolo", "Tavolo Apocalittico");
            case "diario" -> a.oggetto(Material.BOOK, "diario", "Diario del Sopravvissuto");
            case "visore" -> a.oggetto(Material.IRON_HELMET, "visore", "Visore notturno");
            case "pistola" -> a.oggetto(Material.CROSSBOW, "pistola", "Pistola d'assalto");
            case "fucile" -> a.oggetto(Material.BOW, "fucile", "Fucile a pompa");
            case "cannone" -> a.oggetto(Material.FIREWORK_ROCKET, "cannone", "Cannone pesante");
            case "elmo_assalto" -> a.oggetto(Material.IRON_HELMET, "elmo_assalto", "Elmo del Colosso");
            case "corazza_assalto" -> a.oggetto(Material.IRON_CHESTPLATE, "corazza_assalto", "Corazza del Colosso");
            case "gambali_assalto" -> a.oggetto(Material.IRON_LEGGINGS, "gambali_assalto", "Gambali del Colosso");
            case "stivali_assalto" -> a.oggetto(Material.IRON_BOOTS, "stivali_assalto", "Stivali del Colosso");
            case "elmo_alieno" -> a.oggetto(Material.DIAMOND_HELMET, "elmo_alieno", "Elmo alieno");
            case "corazza_aliena" -> a.oggetto(Material.DIAMOND_CHESTPLATE, "corazza_aliena", "Corazza aliena");
            case "gambali_alieno" -> a.oggetto(Material.DIAMOND_LEGGINGS, "gambali_alieno", "Gambali alieni");
            case "stivali_alieno" -> a.oggetto(Material.DIAMOND_BOOTS, "stivali_alieno", "Stivali alieni");
            case "mazza" -> a.oggetto(Material.MACE, "mazza", "Mazza sismica");
            case "falce" -> a.oggetto(Material.DIAMOND_HOE, "falce", "Falce vampirica");
            case "chiave_rovine" -> a.oggetto(Material.ENDER_EYE, "chiave_rovine", "Chiave delle Rovine");
            case "navicella" -> a.oggetto(Material.MINECART, "navicella", "Navicella");
            case "stazione" -> a.oggetto(Material.CRYING_OBSIDIAN, "stazione", "Stazione di teletrasporto");
            default -> null;
        };
    }

    static class Terreno extends ChunkGenerator {
        final Material sopra, sotto;
        Terreno(Material sopra, Material sotto) { this.sopra = sopra; this.sotto = sotto; }
        @Override
        public void generateNoise(WorldInfo info, Random r, int cx, int cz, ChunkData d) {
            for (int x = 0; x < 16; x++)
                for (int z = 0; z < 16; z++) {
                    int wx = cx * 16 + x, wz = cz * 16 + z;
                    int h = 64 + (int) (Math.sin(wx / 23.0) * 6 + Math.cos(wz / 31.0) * 7 + Math.sin((wx + wz) / 11.0) * 2);
                    for (int y = 40; y < h; y++) d.setBlock(x, y, z, sotto);
                    d.setBlock(x, h, z, sopra);
                    if (r.nextInt(260) == 0)
                        for (int y = h + 1; y < h + 3 + r.nextInt(8); y++) d.setBlock(x, y, z, sotto);
                }
        }
    }

    World mondo(String nome) {
        World w = Bukkit.getWorld(nome);
        if (w != null) return w;
        boolean rovine = nome.equals("alba_rovine");
        w = Bukkit.createWorld(new WorldCreator(nome).generator(rovine
                ? new Terreno(Material.BLACKSTONE, Material.DEEPSLATE_BRICKS)
                : new Terreno(Material.END_STONE, Material.PURPUR_BLOCK)));
        Block b = altare(w);
        b.setType(rovine ? Material.ENCHANTING_TABLE : Material.AMETHYST_BLOCK);
        return w;
    }

    Block altare(World w) { return w.getBlockAt(0, 82, 0); }

    void viaggia(Player p, String dove) {
        if (dove.equals("casa")) {
            p.teleport(a.base != null ? a.base.clone().add(0.5, 1, 2.5) : Bukkit.getWorlds().get(0).getSpawnLocation());
            return;
        }
        World w = mondo(dove.equals("rovine") ? "alba_rovine" : "alba_pianeta");
        Block alt = altare(w);
        if (alt.getRelative(9, -1, 9).getType().isAir()) {
            Strutture.santuario(alt, dove.equals("rovine"));
            for (int x : new int[]{-60, 60})
                for (int z : new int[]{-60, 60}) {
                    Block t = w.getHighestBlockAt(x, z).getRelative(0, 1, 0);
                    Strutture.torre(t);
                    barile(t.getLocation(), a.materiale(dove.equals("rovine") ? 2 : 3), new ItemStack(Material.ENDER_PEARL, 2));
                }
        }
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) alt.getRelative(x, -1, z).setType(Material.OBSIDIAN);
        p.teleport(alt.getLocation().add(2.5, 0, 0.5));
        p.sendMessage("Usa l'altare al centro. Per tornare: /apo casa (o dal Diario)");
        guardiani(p, dove.equals("rovine"), 5);
        if (System.currentTimeMillis() > prossimoBarile) {
            prossimoBarile = System.currentTimeMillis() + 600_000;
            ItemStack extra = a.materiale(dove.equals("rovine") ? 2 : 3);
            extra.setAmount(4);
            barile(vicino(alt.getLocation(), 40, 70), extra, nuovo("cuore"), new ItemStack(Material.DIAMOND, 3));
        }
    }

    void guardiani(Player p, boolean rovine, int n) {
        for (int i = 0; i < n; i++) {
            Mob m = (Mob) p.getWorld().spawnEntity(vicino(p.getLocation(), 14, 24),
                    rovine ? EntityType.WITHER_SKELETON : EntityType.ENDERMAN);
            m.getPersistentDataContainer().set(new NamespacedKey(a, "guardia"), PersistentDataType.STRING,
                    rovine ? "frammento" : "circuito");
            m.customName(Component.text(rovine ? "Guardiano delle rovine" : "Sentinella aliena", NamedTextColor.LIGHT_PURPLE));
            m.setTarget(p);
        }
    }

    Location vicino(Location c, int min, int max) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        double ang = r.nextDouble(Math.PI * 2), d = r.nextDouble(min, max);
        int x = (int) (c.getX() + Math.cos(ang) * d), z = (int) (c.getZ() + Math.sin(ang) * d);
        return c.getWorld().getHighestBlockAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES).getLocation().add(0.5, 1, 0.5);
    }

    void barile(Location l, ItemStack... cose) {
        Block b = l.getBlock();
        b.setType(Material.BARREL);
        ((Barrel) b.getState()).getInventory().addItem(cose);
        Bukkit.broadcast(Component.text("Cassa in X " + b.getX() + " Y " + b.getY() + " Z " + b.getZ(), NamedTextColor.AQUA));
    }

    void nuovaMissione(String tipo) {
        if (a.base == null) return;
        List<String> pool = List.of("relitto", "laboratorio", "scorte", "nido");
        if (tipo == null) tipo = pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
        missione = tipo;
        meta = null;
        switch (tipo) {
            case "scorte" -> tempoMissione = 1200;
            case "laboratorio" -> {
                tempoMissione = 3600;
                meta = vicino(a.base, 450, 650);
                Strutture.laboratorio(meta.getBlock());
            }
            case "nido" -> {
                tempoMissione = 2400;
                meta = vicino(a.base, 260, 420);
                Strutture.nido(meta.getBlock());
            }
            default -> {
                tempoMissione = 1200;
                meta = vicino(a.base, 150, 280);
                Strutture.relitto(meta.getBlock());
            }
        }
        a.annuncia("MISSIONE: " + tipo.toUpperCase(Locale.ROOT), descrizione());
        Bukkit.broadcast(Component.text(descrizione(), NamedTextColor.GOLD));
    }

    String descrizione() {
        if (missione == null) return "Nessuna missione";
        String tempo = " (" + tempoMissione / 60 + " min)";
        if (missione.equals("scorte")) return "Consegnate 12 lingotti di ferro dal menu" + tempo;
        return "Raggiungi X " + meta.getBlockX() + " Z " + meta.getBlockZ() + tempo;
    }

    void completata() {
        if ("scorte".equals(missione)) a.vitaBase = Math.min(100, a.vitaBase + 25);
        int mult = "laboratorio".equals(missione) || "nido".equals(missione) ? 2 : 1;
        ItemStack premio = a.materiale(a.livello);
        premio.setAmount(4 * mult);
        ItemStack cuore = nuovo("cuore");
        cuore.setAmount(mult);
        barile(meta != null ? meta : vicino(a.base, 3, 6), premio, cuore, new ItemStack(Material.DIAMOND, 2 * mult),
                new ItemStack(Material.GOLDEN_APPLE, 2));
        a.annuncia("Missione completata", "Ricomp
