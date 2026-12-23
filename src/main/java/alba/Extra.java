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
        a.annuncia("Missione completata", "Ricompensa in cassa");
        missione = null;
    }

    void catastrofe() {
        missione = null;
        if (a.base == null) return;
        int caso = ThreadLocalRandom.current().nextInt(4);
        a.annuncia("CATASTROFE", new String[]{"Pioggia di meteoriti", "Epidemia", "Carestia", "Sabotaggio"}[caso]);
        if (caso == 0) for (int i = 0; i < 6; i++) meteorite();
        else if (caso == 3) a.danneggia(25);
        else for (Player p : Bukkit.getOnlinePlayers()) {
            if (caso == 1) a.infetta(p, Math.max(30, a.infezione(p)));
            else {
                p.setFoodLevel(Math.min(p.getFoodLevel(), 6));
                p.addPotionEffect(new PotionEffect(PotionEffectType.HUNGER, 600, 1));
            }
        }
    }

    void meteorite() {
        Location l = vicino(a.base, 8, 28);
        l.getWorld().spawnParticle(Particle.FLAME, l.clone().add(0, 8, 0), 120, 0.4, 7, 0.4, 0.01);
        Bukkit.getScheduler().runTaskLater(a, () -> l.getWorld().createExplosion(l, 2.5f, true, true), 30L);
    }

    void inizioOndata() {
        int n = a.ondata;
        String evento = n == 3 ? "Orda veloce" : n == 5 ? "Pioggia di meteoriti" : n == 6 ? "Buio totale"
                : n == 7 ? "Assedio" : n % 4 == 0 ? "Mini-boss" : null;
        if (evento == null) return;
        Bukkit.broadcast(Component.text("Evento: " + evento, NamedTextColor.LIGHT_PURPLE));
        if (n % 4 == 0) {
            EntityType[] tipi = {EntityType.HUSK, EntityType.WITHER_SKELETON, EntityType.ENDERMAN};
            Mob m = a.crea(a.fronte(ThreadLocalRandom.current().nextInt(4)), tipi[a.livello - 1]);
            m.getPersistentDataContainer().set(a.specKey, PersistentDataType.STRING, "Mini-boss");
            a.potenzia(m, Attribute.SCALE, 1.7);
            a.potenzia(m, Attribute.MAX_HEALTH, 8);
            m.setHealth(m.getAttribute(Attribute.MAX_HEALTH).getValue());
            a.mobs.add(m.getUniqueId());
            a.totale++;
        }
    }

    void tick() {
        long t = a.orologio;
        for (Player p : Bukkit.getOnlinePlayers()) {
            String testa = a.id(p.getInventory().getHelmet());
            String petto = a.id(p.getInventory().getChestplate());
            String gambe = a.id(p.getInventory().getLeggings());
            String piedi = a.id(p.getInventory().getBoots());
            if ("visore".equals(testa) || "elmo_alieno".equals(testa)) effetto(p, PotionEffectType.NIGHT_VISION, 300, 0);
            if ("corazza_assalto".equals(petto)) effetto(p, PotionEffectType.RESISTANCE, 60, 0);
            if ("corazza_aliena".equals(petto)) {
                effetto(p, PotionEffectType.RESISTANCE, 60, 1);
                effetto(p, PotionEffectType.FIRE_RESISTANCE, 60, 0);
            }
            if ("gambali_assalto".equals(gambe) || "gambali_alieno".equals(gambe)) effetto(p, PotionEffectType.SPEED, 60, 0);
            if ("stivali_alieno".equals(piedi)) effetto(p, PotionEffectType.SLOW_FALLING, 60, 0);
            String w = p.getWorld().getName();
            if (w.startsWith("alba_")) {
                p.getWorld().setTime(18000);
                p.spawnParticle(w.equals("alba_rovine") ? Particle.ASH : Particle.END_ROD,
                        p.getLocation().add(0, 3, 0), 40, 10, 5, 10, 0.01);
                if (t % 45 == 0) guardiani(p, w.equals("alba_rovine"), 2);
            }
        }
        if (missione != null) {
            if (meta != null && Bukkit.getOnlinePlayers().stream().anyMatch(p -> p.getWorld().equals(meta.getWorld())
                    && p.getLocation().distanceSquared(meta) < 100)) {
                if ("laboratorio".equals(missione) || "nido".equals(missione))
                    Bukkit.getOnlinePlayers().stream().filter(p -> p.getWorld().equals(meta.getWorld())
                            && p.getLocation().distanceSquared(meta) < 100).forEach(p -> guardiani(p, true, 4));
                completata();
            } else if (--tempoMissione <= 0) catastrofe();
        }
        if (!a.attivo) return;
        if (a.inOndata) {
            if (a.ondata == 5 && a.durata % 12 == 0) meteorite();
            if (a.ondata == 6 && a.durata % 20 == 0)
                Bukkit.getOnlinePlayers().forEach(p -> effetto(p, PotionEffectType.DARKNESS, 120, 0));
            mobAvanzati();
        }
    }

    void effetto(Player p, PotionEffectType tipo, int durata, int forza) {
        p.addPotionEffect(new PotionEffect(tipo, durata, forza, true, false));
    }

    void mobAvanzati() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (UUID id : new ArrayList<>(a.mobs)) {
            if (!(Bukkit.getEntity(id) instanceof Mob m)) continue;
            LivingEntity preda = m.getTarget();
            Location goal = preda != null && preda.getWorld().equals(m.getWorld()) ? preda.getLocation() : a.base;
            if (goal == null || !goal.getWorld().equals(m.getWorld())) continue;
            Vector dir = goal.toVector().subtract(m.getLocation().toVector()).setY(0);
            if (dir.lengthSquared() < 1) continue;
            dir.normalize();
            double dist = m.getLocation().distance(goal);
            if ((a.ondata >= 3 || a.livello > 1) && preda != null && dist > 5 && dist < 12 && r.nextInt(14) == 0)
                m.setVelocity(dir.clone().multiply(0.8).setY(0.45));
            if (a.durata % 2 == 0 && (a.livello > 1 || a.ondata >= 4)) {
                float limite = a.livello == 1 ? 2f : a.livello == 2 ? 4f : 10f;
                for (int y = 0; y <= 1; y++) {
                    Block b = m.getLocation().add(dir.clone().multiply(0.9)).add(0, y, 0).getBlock();
                    if (b.getType().isSolid() && b.getType().getHardness() >= 0 && b.getType().getHardness() <= limite
                            && !protetto(b) && !(b.getState() instanceof org.bukkit.block.Container) && r.nextInt(3) == 0) {
                        m.swingMainHand();
                        b.breakNaturally();
                    }
                }
            }
            if ("Mini-boss".equals(m.getPersistentDataContainer().get(a.specKey, PersistentDataType.STRING))
                    && a.durata % 7 == 0) {
                m.getWorld().spawnParticle(Particle.EXPLOSION, m.getLocation(), 8, 2, 0.3, 2);
                for (Entity x : m.getNearbyEntities(5, 3, 5))
                    if (x instanceof Player p) {
                        p.damage(5, m);
                        p.setVelocity(p.getLocation().toVector().subtract(m.getLocation().toVector())
                                .setY(0).normalize().multiply(0.8).setY(0.5));
                    }
            }
        }
    }

    boolean protetto(Block b) {
        Location l = b.getLocation();
        return a.isBase(b) || tavoli.contains(l) || stazioni.contains(l)
                || (b.getWorld().getName().startsWith("alba_") && l.equals(altare(b.getWorld()).getLocation()));
    }

    void dono(Player p) {
        for (ItemStack i : p.getInventory().getContents())
            if ("diario".equals(a.id(i))) return;
        p.getInventory().addItem(nuovo("diario"));
    }

    Component pagina(String titolo, String testo) {
        return Component.text("☣ " + titolo + "\n\n", NamedTextColor.DARK_RED)
                .append(Component.text(testo, NamedTextColor.BLACK));
    }

    void diario(Player p) {
        List<Component> pagine = new ArrayList<>(List.of(
                pagina("GIORNO ZERO", "Difendi il generatore.\nLe ondate arrivano a scaglioni.\nDopo 8 ondate evoca il boss.\n\n/apo apre il menu."),
                pagina("PROGRESSO", "Livello " + a.livello + "/3\nOndata " + a.ondata + "\nGeneratore "
                        + (int) Math.ceil(a.vitaBase) + "%\n\nMissione:\n" + descrizione()),
                pagina("ARMI E SET", "Pistola, Fucile, Cannone\nSet Colosso & Set Alieno\nMaestria: " + a.maestria(p)),
                pagina("INCANTESIMI", "All'altare delle Rovine:\naffilatezza, protezione, indistruttibilità, saccheggio.\nCosto: 5 livelli + 2 frammenti.")));
        for (int i = 0; i < RICETTE.size(); i += 3) {
            StringBuilder t = new StringBuilder();
            for (Ricetta r : RICETTE.subList(i, Math.min(i + 3, RICETTE.size())))
                t.append(r.id().replace('_', ' ')).append(": ")
                        .append(r.costo().replace(":", " x").replace(",", ", ").toLowerCase(Locale.ROOT)).append("\n\n");
            pagine.add(pagina("RICETTE", t.toString()));
        }
        p.openBook(Book.book(Component.text("Diario"), Component.text("Sopravvissuto"), pagine.toArray(new Component[0])));
    }

    void mostra(Player p, String pagina) {
        UltimaAlba.Menu m = new UltimaAlba.Menu(pagina);
        m.inv = Bukkit.createInventory(m, 27, Component.text("☣ " + pagina.toUpperCase(Locale.ROOT)));
        switch (pagina) {
            case "tavolo" -> ricette(m, true);
            case "incanta" -> {
                String[] n = {"affilatezza", "protezione", "indistruttibilita", "saccheggio"};
                for (int i = 0; i < n.length; i++)
                    a.bottone(m, 10 + i * 2, Material.ENCHANTED_BOOK, n[i], "inc " + n[i],
                            "Oggetto in mano", "Costo: 5 livelli XP + 2 frammenti");
            }
            case "potenzia" -> {
                String[] n = {"forza", "vita", "velocita", "vampiro", "scatto"};
                for (int i = 0; i < n.length; i++)
                    a.bottone(m, 11 + i, Material.AMETHYST_SHARD, n[i] + " " + a.dato(p, n[i]) + "/8",
                            "potenzia " + n[i], "Costo: 3 circuiti");
            }
            case "viaggi" -> {
                for (int i = 0; i < stazioni.size() && i < 27; i++) {
                    Location l = stazioni.get(i);
                    a.bottone(m, i, Material.COMPASS, "Stazione " + (i + 1), "tp " + i,
                            l.getWorld().getName() + " X " + l.getBlockX() + " Z " + l.getBlockZ(), "Costo: 1 perla di Ender");
                }
            }
        }
        p.openInventory(m.inv);
    }

    void ricette(UltimaAlba.Menu m, boolean crea) {
        for (int i = 0; i < RICETTE.size() && i < 26; i++) {
            Ricetta r = RICETTE.get(i);
            a.bottone(m, i, a.nuovo(r.id()), r.id().replace('_', ' '), crea ? "crea " + r.id() : "",
                    ("Serve: " + r.costo().replace(":", " x").replace(",", ", ")).toLowerCase(Locale.ROOT));
        }
    }

    boolean paga(Player p, String costo) {
        ItemStack[] inv = p.getInventory().getStorageContents();
        for (boolean togli : new boolean[]{false, true}) {
            for (String parte : costo.split(",")) {
                String[] x = parte.split(":");
                int manca = Integer.parseInt(x[1]);
                Material mat = Material.getMaterial(x[0]);
                String id = mat == null ? a.id(a.nuovo(x[0])) : null;
                for (ItemStack i : inv) {
                    if (manca == 0) break;
                    if (i == null || i.getAmount() == 0) continue;
                    boolean ok = mat == null ? id.equals(a.id(i)) : i.getType() == mat && a.id(i) == null;
                    if (!ok) continue;
                    int n = Math.min(manca, i.getAmount());
                    manca -= n;
                    if (togli) i.setAmount(i.getAmount() - n);
                }
                if (manca > 0) {
                    p.sendMessage("Ti manca: " + manca + " " + x[0].toLowerCase(Locale.ROOT));
                    return false;
                }
            }
        }
        p.getInventory().setStorageContents(inv);
        return true;
    }

    boolean presso(Player p, List<Location> posti) {
        return posti.stream().anyMatch(l -> l.getWorld().equals(p.getWorld()) && l.distanceSquared(p.getLocation()) < 49);
    }

    boolean pressoAltare(Player p, String mondo) {
        return p.getWorld().getName().equals(mondo)
                && altare(p.getWorld()).getLocation().distanceSquared(p.getLocation()) < 49;
    }

    boolean comando(CommandSender s, String sub, String[] args) {
        String arg = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : null;
        if (!(s instanceof Player p)) return false;
        if (List.of("struttura", "vai", "missione", "livello", "ondata", "tavolo", "incanta", "potenziamenti").contains(sub) && !p.isOp()) {
            p.sendMessage("Solo un operatore può usare questo comando.");
            return true;
        }
        switch (sub) {
            case "diario" -> diario(p);
            case "casa" -> {
                if (p.getWorld().getName().startsWith("alba_")) viaggia(p, "casa");
            }
            case "struttura" -> {
                Block o = p.getLocation().getBlock().getRelative(p.getFacing(), 12);
                if ("relitto".equals(arg)) Strutture.relitto(o);
                else if ("laboratorio".equals(arg)) Strutture.laboratorio(o);
                else if ("nido".equals(arg)) Strutture.nido(o);
                else Strutture.torre(o);
            }
            case "vai" -> viaggia(p, arg == null ? "casa" : arg);
            case "missione" -> nuovaMissione(arg != null && List.of("relitto", "laboratorio", "scorte", "nido").contains(arg) ? arg : null);
            case "tavolo" -> mostra(p, "tavolo");
            case "incanta" -> mostra(p, "incanta");
            case "potenziamenti" -> mostra(p, "potenzia");
            case "livello", "ondata" -> {
                if (arg == null || !arg.matches("\\d+")) return true;
                a.pulisci();
                if (sub.equals("livello")) {
                    a.livello = Math.max(1, Math.min(3, Integer.parseInt(arg)));
                    a.ondata = 1;
                } else a.ondata = Math.max(1, Integer.parseInt(arg));
                a.secondi = a.pausa();
                a.salva();
                p.sendMessage("Livello " + a.livello + ", ondata " + a.ondata);
            }
            case "consegna" -> {
                if ("scorte".equals(missione) && paga(p, "IRON_INGOT:12")) completata();
            }
            case "crea" -> {
                if (!p.isOp() && !presso(p, tavoli)) return true;
                for (Ricetta r : RICETTE)
                    if (r.id().equals(arg) && paga(p, r.costo())) {
                        ItemStack i = a.nuovo(r.id());
                        i.setAmount(r.quanti());
                        p.getInventory().addItem(i).values().forEach(x -> p.getWorld().dropItem(p.getLocation(), x));
                    }
            }
            case "inc" -> {
                if (!p.isOp() && !pressoAltare(p, "alba_rovine")) return true;
                Enchantment e = "affilatezza".equals(arg) ? Enchantment.SHARPNESS : "protezione".equals(arg)
                        ? Enchantment.PROTECTION : "saccheggio".equals(arg) ? Enchantment.LOOTING : Enchantment.UNBREAKING;
                ItemStack i = p.getInventory().getItemInMainHand();
                if (i.getType().isAir() || p.getLevel() < 5 || i.getEnchantmentLevel(e) >= 6 || !paga(p, "frammento:2")) {
                    p.sendMessage("Serve un oggetto in mano, 5 livelli XP e 2 frammenti (massimo 6).");
                    return true;
                }
                p.setLevel(p.getLevel() - 5);
                p.getInventory().getItemInMainHand().addUnsafeEnchantment(e, i.getEnchantmentLevel(e) + 1);
            }
            case "potenzia" -> {
                if (!p.isOp() && !pressoAltare(p, "alba_pianeta")) return true;
                if (arg != null && List.of("forza", "vita", "velocita", "vampiro", "scatto").contains(arg)
                        && a.dato(p, arg) < (arg.equals("scatto") ? 5 : 8) && paga(p, "circuito:3")) {
                    a.dato(p, arg, a.dato(p, arg) + 1);
                    a.applica(p);
                }
            }
            case "tp" -> {
                if (!p.isOp() && !presso(p, stazioni)) return true;
                if (arg == null || !arg.matches("\\d{1,2}") || Integer.parseInt(arg) >= stazioni.size()) return true;
                if (paga(p, "ENDER_PEARL:1")) p.teleport(stazioni.get(Integer.parseInt(arg)).clone().add(0.5, 1, 0.5));
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    void salvaPosti() {
        a.getConfig().set("tavoli", tavoli);
        a.getConfig().set("stazioni", stazioni);
        a.saveConfig();
    }

    @EventHandler(ignoreCancelled = true)
    public void piazza(BlockPlaceEvent e) {
        String id = a.id(e.getItemInHand());
        if ("tavolo".equals(id)) tavoli.add(e.getBlock().getLocation());
        else if ("stazione".equals(id)) stazioni.add(e.getBlock().getLocation());
        else return;
        salvaPosti();
    }

    @EventHandler(ignoreCancelled = true)
    public void rompe(BlockBreakEvent e) {
        Location l = e.getBlock().getLocation();
        boolean tavolo = tavoli.remove(l), stazione = !tavolo && stazioni.remove(l);
        if (tavolo || stazione) {
            e.setDropItems(false);
            l.getWorld().dropItemNaturally(l, nuovo(tavolo ? "tavolo" : "stazione"));
            salvaPosti();
        } else if (protetto(e.getBlock())) e.setCancelled(true);
    }

    @EventHandler
    public void esplode(EntityExplodeEvent e) { e.blockList().removeIf(this::protetto); }

    @EventHandler
    public void clicca(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        Action az = e.getAction();
        if (az != Action.RIGHT_CLICK_AIR && az != Action.RIGHT_CLICK_BLOCK) return;
        Block b = e.getClickedBlock();
        if (b != null && protetto(b) && !a.isBase(b)) {
            e.setCancelled(true);
            if (tavoli.contains(b.getLocation())) mostra(p, "tavolo");
            else if (stazioni.contains(b.getLocation())) mostra(p, "viaggi");
            else mostra(p, b.getType() == Material.ENCHANTING_TABLE ? "incanta" : "potenzia");
            return;
        }
        String id = a.id(e.getItem());
        if ("diario".equals(id)) {
            e.setCancelled(true);
            diario(p);
        } else if ("chiave_rovine".equals(id)) {
            e.setCancelled(true);
            viaggia(p, "rovine");
        } else if ("navicella".equals(id)) {
            e.setCancelled(true);
            viaggia(p, p.getWorld().getName().equals("alba_pianeta") ? "casa" : "pianeta");
        } else if ("pistola".equals(id) || "fucile".equals(id) || "cannone".equals(id)) {
            e.setCancelled(true);
            sparaArma(p, id);
        }
    }

    private void sparaArma(Player p, String arma) {
        long now = System.currentTimeMillis();
        long cd = switch (arma) {
            case "pistola" -> 350L;
            case "fucile" -> 900L;
            default -> 2200L;
        };
        if (now < armaCooldown.getOrDefault(p.getUniqueId(), 0L)) return;
        armaCooldown.put(p.getUniqueId(), now + cd);

        Vector dir = p.getLocation().getDirection().normalize();
        Location eye = p.getEyeLocation();
        if ("pistola".equals(arma)) {
            p.playSound(eye, Sound.ENTITY_ARROW_SHOOT, 1.0f, 1.6f);
            sparaRaggio(p, eye, dir, 45, 7.5 + a.maestria(p), Particle.ELECTRIC_SPARK, false);
        } else if ("fucile".equals(arma)) {
            p.playSound(eye, Sound.ENTITY_GENERIC_EXPLODE, 0.6f, 1.3f);
            for (int i = 0; i < 6; i++) {
                Vector spread = dir.clone().add(new Vector(
                        ThreadLocalRandom.current().nextDouble(-0.12, 0.12),
                        ThreadLocalRandom.current().nextDouble(-0.08, 0.08),
                        ThreadLocalRandom.current().nextDouble(-0.12, 0.12))).normalize();
                sparaRaggio(p, eye, spread, 22, 4.5 + a.maestria(p) * 0.5, Particle.CRIT, false);
            }
        } else {
            p.playSound(eye, Sound.ENTITY_WARDEN_SONIC_BOOM, 0.8f, 0.8f);
            sparaRaggio(p, eye, dir, 50, 18.0 + a.maestria(p) * 2, Particle.SONIC_BOOM, true);
        }
    }

    private void sparaRaggio(Player p, Location start, Vector dir, int maxDist, double dmg, Particle pt, boolean esplosivo) {
        World w = p.getWorld();
        for (int i = 1; i <= maxDist; i++) {
            Location ptLoc = start.clone().add(dir.clone().multiply(i));
            if (i % 2 == 0) w.spawnParticle(pt, ptLoc, 2, 0.04, 0.04, 0.04, 0.0);
            Block hitBlock = ptLoc.getBlock();
            if (hitBlock.getType().isSolid()) {
                if (esplosivo) w.createExplosion(ptLoc, 3.2f, false, false, p);
                break;
            }
            for (Entity e : w.getNearbyEntities(ptLoc, 1.1, 1.1, 1.1)) {
                if (e instanceof LivingEntity le && !e.equals(p)) {
                    le.damage(dmg, p);
                    if (esplosivo) w.createExplosion(ptLoc, 3.2f, false, false, p);
                    return;
                }
            }
        }
    }

    @EventHandler
    public void muore(EntityDeathEvent e) {
        var dati = e.getEntity().getPersistentDataContainer();
        String guardia = dati.get(new NamespacedKey(a, "guardia"), PersistentDataType.STRING);
        if (guardia != null && ThreadLocalRandom.current().nextBoolean())
            e.getDrops().add(a.materiale(guardia.equals("frammento") ? 2 : 3));
        if ("Mini-boss".equals(dati.get(a.specKey, PersistentDataType.STRING))) e.getDrops().add(nuovo("cuore"));
    }

    @EventHandler(ignoreCancelled = true)
    public void armi(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player p) || !(e.getEntity() instanceof LivingEntity v)
                || e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        String id = a.id(p.getInventory().getItemInMainHand());
        if ("falce".equals(id)) {
            e.setDamage(e.getDamage() + 7);
            p.setHealth(Math.min(p.getAttribute(Attribute.MAX_HEALTH).getValue(), p.getHealth() + 1));
        } else if ("mazza".equals(id)) {
            e.setDamage(e.getDamage() + 3);
            v.getWorld().spawnParticle(Particle.EXPLOSION, v.getLocation(), 3);
            for (Entity x : v.getNearbyEntities(3, 2, 3))
                if (x instanceof Mob m && !m.equals(v)) m.damage(6);
        }
    }

    @EventHandler
    public void rinasce(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(a, () -> {
            dono(p);
            a.applica(p);
        });
    }
}
