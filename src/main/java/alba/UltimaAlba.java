package alba;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class UltimaAlba extends JavaPlugin implements Listener {
    static final String[] NOMI = {"Zombie", "Radioattivi", "Alieni"};
    static final String[] BOSS = {"Paziente Zero", "Colosso", "Nave Madre"};
    final Set<UUID> mobs = new HashSet<>();
    final Set<UUID> caduti = new HashSet<>();
    final Map<UUID, Location> ultimaPos = new HashMap<>();
    final Map<UUID, Integer> tickBloccati = new HashMap<>();
    final ArrayDeque<List<Integer>> scaglioni = new ArrayDeque<>();
    final BossBar barra = BossBar.bossBar(Component.empty(), 1f, BossBar.Color.RED, BossBar.Overlay.PROGRESS);
    NamespacedKey idKey, mobKey, specKey;
    int livello, ondata, secondi, totale, durata, cooldownScaglione;
    boolean attivo, inOndata;
    UUID boss;
    Location zona, base;
    double vitaBase = 100;
    final BossBar barraBase = BossBar.bossBar(Component.empty(), 1f, BossBar.Color.GREEN, BossBar.Overlay.NOTCHED_10);
    final Map<UUID, Long> scatti = new HashMap<>();
    long orologio;
    Extra extra;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        idKey = new NamespacedKey(this, "id");
        mobKey = new NamespacedKey(this, "mob");
        specKey = new NamespacedKey(this, "spec");
        base = getConfig().getLocation("base");
        vitaBase = getConfig().getDouble("stato.generatore", 100);
        livello = getConfig().getInt("stato.livello", 1);
        ondata = getConfig().getInt("stato.ondata", 1);
        attivo = getConfig().getBoolean("stato.attivo", false);
        secondi = getConfig().getInt("stato.secondi", pausa());
        extra = new Extra(this);
        getServer().getPluginManager().registerEvents(extra, this);
        if (base != null) confine();
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getScheduler().runTaskTimer(this, this::tick, 20L, 20L);
    }

    @Override
    public void onDisable() {
        pulisci();
        salva();
        for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(barra);
    }

    int pausa() { return Math.max(1, getConfig().getInt("minuti-tra-ondate", 20)) * 60; }

    void salva() {
        getConfig().set("stato.livello", livello);
        getConfig().set("stato.ondata", ondata);
        getConfig().set("stato.attivo", attivo);
        getConfig().set("stato.secondi", secondi);
        getConfig().set("stato.generatore", vitaBase);
        getConfig().set("base", base);
        saveConfig();
    }

    void tick() {
        Collection<? extends Player> online = Bukkit.getOnlinePlayers();
        if (!online.isEmpty()) extra.tick();
        if (!attivo || online.isEmpty()) {
            online.forEach(p -> { p.hideBossBar(barra); p.hideBossBar(barraBase); });
            return;
        }
        atmosfera(inOndata || boss != null);
        effetti();
        difendi();
        if (!attivo) return;
        if (boss != null) {
            mostra("BOSS: " + BOSS[livello - 1], 1f);
            if (++durata % 15 == 0 && mobs.size() < 28 && Bukkit.getEntity(boss) instanceof Mob capo) {
                EntityType[] scorta = {EntityType.HUSK, EntityType.BOGGED, EntityType.VEX};
                for (int i = 0; i < Bukkit.getOnlinePlayers().size(); i++)
                    mobs.add(crea(capo.getLocation(), scorta[livello - 1]).getUniqueId());
            }
            insegui();
        } else if (inOndata) {
            durata++;
            int rimasti = mobs.size() + scaglioni.stream().mapToInt(List::size).sum();
            mostra("Livello " + livello + " - Ondata " + ondata + " | Nemici: " + rimasti,
                    totale == 0 ? 0f : (float) rimasti / totale);
            gestisciScaglioni();
            abilita();
            insegui();
            antiBugMob();
            if (mobs.isEmpty() && scaglioni.isEmpty()) fineOndata();
        } else {
            secondi--;
            mostra(String.format("Prossima ondata (%d) tra %02d:%02d", ondata, secondi / 60, secondi % 60),
                    Math.max(0f, Math.min(1f, (float) secondi / pausa())));
            if (secondi == 60 || secondi == 30) annuncia("Preparati!", "Ondata in " + secondi + " secondi");
            else if (secondi <= 5 && secondi > 0) annuncia(String.valueOf(secondi), "");
            if (secondi <= 0) avvia();
        }
    }

    void mostra(String testo, float progresso) {
        barra.name(Component.text(testo));
        barra.progress(Math.max(0f, Math.min(1f, progresso)));
        Bukkit.getOnlinePlayers().forEach(p -> p.showBossBar(barra));
    }

    void annuncia(String titolo, String sotto) {
        Title t = Title.title(Component.text(titolo, NamedTextColor.RED), Component.text(sotto, NamedTextColor.YELLOW));
        Bukkit.getOnlinePlayers().forEach(p -> p.showTitle(t));
    }

    void avvia() {
        inOndata = true;
        durata = 0;
        cooldownScaglione = 0;
        caduti.clear();
        scaglioni.clear();
        ultimaPos.clear();
        tickBloccati.clear();
        zona = null;
        if (livello == 2) {
            Player p = Bukkit.getOnlinePlayers().iterator().next();
            zona = posizione(p);
            annuncia("Zona contaminata!", "X " + zona.getBlockX() + " Z " + zona.getBlockZ());
        }
        List<Integer> lati = new ArrayList<>(List.of(0, 1, 2, 3));
        Collections.shuffle(lati);
        lati = lati.subList(0, Math.min(4, livello + 1));
        String[] punti = {"Est", "Sud", "Ovest", "Nord"};
        Bukkit.broadcast(Component.text("Attacco da: " + String.join(", ", lati.stream().map(l -> punti[l]).toList()),
                NamedTextColor.RED));

        int players = Math.max(1, Bukkit.getOnlinePlayers().size());
        int perBatch = Math.min(22, (8 + ondata * 2 + livello * 3) * Math.max(1, players / 2));
        int numBatch = players >= 4 ? 4 : 3;
        for (int b = 0; b < numBatch; b++) {
            List<Integer> batch = new ArrayList<>();
            for (int i = 0; i < perBatch; i++) batch.add(lati.get((i + b) % lati.size()));
            scaglioni.add(batch);
        }
        totale = perBatch * numBatch;
        spawnaScaglione();
        extra.inizioOndata();
        annuncia("ONDATA " + ondata, "Livello " + livello + ": " + NOMI[livello - 1] + " (" + numBatch + " scaglioni)");
    }

    void gestisciScaglioni() {
        if (scaglioni.isEmpty()) return;
        if (--cooldownScaglione <= 0 || mobs.size() <= 8) {
            spawnaScaglione();
            cooldownScaglione = 28;
        }
    }

    void spawnaScaglione() {
        List<Integer> batch = scaglioni.pollFirst();
        if (batch == null) return;
        EntityType[][] tipi = {
                {EntityType.HUSK, EntityType.ZOMBIE},
                {EntityType.CREEPER, EntityType.SPIDER, EntityType.BOGGED},
                {EntityType.ENDERMAN, EntityType.VEX, EntityType.STRAY}
        };
        String[] magici = {"Necromante", "Mago del Vuoto", "Sciamano Tossico", "Sentinella Scudata"};
        for (int i = 0; i < batch.size(); i++) {
            int lato = batch.get(i);
            EntityType tipo = tipi[livello - 1][ThreadLocalRandom.current().nextInt(tipi[livello - 1].length)];
            Mob m = crea(fronte(lato), tipo);
            String spec = null;
            if (ondata >= 2 && i % 5 == 0) {
                spec = magici[ThreadLocalRandom.current().nextInt(magici.length)];
                m.getPersistentDataContainer().set(specKey, PersistentDataType.STRING, spec);
            }
            if ("Sentinella Scudata".equals(spec)) {
                potenzia(m, Attribute.SCALE, 1.45);
                potenzia(m, Attribute.MAX_HEALTH, 2.5);
            }
            potenzia(m, Attribute.MAX_HEALTH, 1.3 + 0.12 * (ondata - 1));
            potenzia(m, Attribute.ATTACK_DAMAGE, 1.2 + 0.08 * (ondata - 1));
            AttributeInstance vita = m.getAttribute(Attribute.MAX_HEALTH);
            if (vita != null) m.setHealth(vita.getValue());
            mobs.add(m.getUniqueId());
            etichetta(m);
        }
    }

    Mob crea(Location dove, EntityType tipo) {
        Mob m = (Mob) dove.getWorld().spawnEntity(dove, tipo);
        m.getPersistentDataContainer().set(mobKey, PersistentDataType.BYTE, (byte) 1);
        m.setPersistent(true);
        m.setRemoveWhenFarAway(false);
        if (m instanceof Zombie z) z.setAdult();
        return m;
    }

    Location posizione(Player p) {
        Location c = base != null && base.getWorld().equals(p.getWorld()) ? base.clone() : p.getLocation();
        World w = c.getWorld();
        if (w.getEnvironment() != World.Environment.NORMAL) return c.add(3, 0, 3);
        double a = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
        double r = ThreadLocalRandom.current().nextDouble(16, 30);
        int x = (int) Math.floor(c.getX() + Math.cos(a) * r);
        int z = (int) Math.floor(c.getZ() + Math.sin(a) * r);
        return w.getHighestBlockAt(x, z,
