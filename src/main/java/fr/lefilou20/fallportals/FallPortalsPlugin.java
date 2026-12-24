package fr.lefilou20.fallportals;

import io.papermc.paper.entity.TeleportFlag;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class FallPortalsPlugin extends JavaPlugin implements Listener {
    private final Set<UUID> teleportCooldown = new HashSet<>();
    private final Set<UUID> finalTrapDeaths = new HashSet<>();
    private boolean portalsEnabled = true;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("FallPortals chargé pour Paper 26.3. Commande: /fallset");
        Bukkit.getScheduler().runTaskTimer(this, this::renderPortalEffects, 1L, 4L);
    }

    @Override
    public void onDisable() {
        teleportCooldown.clear();
        finalTrapDeaths.clear();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("fallportals.admin")) {
            sender.sendMessage("§cPermission manquante: fallportals.admin");
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage("§e/fallset build|enable|disable|start <1|2|3>|info");
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "build" -> {
                buildAllStages();
                portalsEnabled = true;
                sender.sendMessage("§aDécors construits aux coordonnées isolées de FallPortals. Portails activés.");
            }
            case "enable" -> {
                portalsEnabled = true;
                sender.sendMessage("§aPortails horizontaux activés.");
            }
            case "disable" -> {
                portalsEnabled = false;
                sender.sendMessage("§cPortails horizontaux désactivés. Les décors restent en place.");
            }
            case "start" -> {
                if (!(sender instanceof Player player) || args.length < 2) {
                    sender.sendMessage("§cEn jeu: /fallset start 1, 2 ou 3");
                    return true;
                }
                int stage;
                try {
                    stage = Integer.parseInt(args[1]);
                } catch (NumberFormatException ex) {
                    sender.sendMessage("§cÉtape invalide. Utilise 1, 2 ou 3.");
                    return true;
                }
                teleportToStart(player, stage);
            }
            case "info" -> sendInfo(sender);
            default -> sender.sendMessage("§e/fallset build|enable|disable|start <1|2|3>|info");
        }
        return true;
    }

    private World world(World.Environment environment) {
        return Bukkit.getWorlds().stream()
                .filter(w -> w.getEnvironment() == environment)
                .findFirst().orElse(null);
    }

    private int x() { return getConfig().getInt("layout.center-x", 12000); }
    private int z() { return getConfig().getInt("layout.center-z", 12000); }

    private void buildAllStages() {
        World overworld = world(World.Environment.NORMAL);
        World nether = world(World.Environment.NETHER);
        World end = world(World.Environment.THE_END);
        if (overworld == null || nether == null || end == null) {
            getLogger().severe("Une des trois dimensions vanilla n'est pas chargée; génération annulée.");
            return;
        }

        int cx = x(), cz = z();
        int owPortal = getConfig().getInt("stages.overworld.portal-y", 80);
        int netherPortal = getConfig().getInt("stages.nether.portal-y", 70);
        int endPad = getConfig().getInt("stages.end.landing-y", 60);

        prepareArea(overworld, cx, cz);
        prepareArea(nether, cx, cz);
        prepareArea(end, cx, cz);

        buildStartPlatform(overworld, cx, cz, 310, Material.SPRUCE_PLANKS);
        buildStartPlatform(nether, cx, cz, 310, Material.POLISHED_BASALT);
        buildStartPlatform(end, cx, cz, 310, Material.END_STONE_BRICKS);

        // Build scenery first: the shaft-clearing steps must not erase the portal frames.
        buildChristmasScene(overworld, cx, cz);
        buildNetherScene(nether, cx, cz);
        buildEndScene(end, cx, cz, endPad);
        ensureEnderDragon(end, cx, cz);

        buildHorizontalPortal(overworld, cx, cz, owPortal, Material.OBSIDIAN);
        buildHorizontalPortal(nether, cx, cz, netherPortal, Material.POLISHED_BLACKSTONE_BRICKS);
        int endPortal = getConfig().getInt("stages.end.portal-y", 65);
        buildHorizontalPortal(end, cx, cz, endPortal, Material.PURPUR_BLOCK);
        buildFinalEndRodTrap(overworld, cx, cz);

        // Force-load the small destination/start chunks before players use the route.
        for (World w : new World[]{overworld, nether, end}) {
            w.getChunkAt(cx >> 4, cz >> 4).load(true);
        }
    }

    private void prepareArea(World w, int cx, int cz) {
        // This is a new region (r.23.23) in all three dimensions on the inspected server.
        // Clear only the narrow, newly reserved fall shaft; scenery is placed outside it.
        for (int yy = 64; yy <= 319; yy++) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    w.getBlockAt(cx + dx, yy, cz + dz).setType(Material.AIR, false);
                }
            }
        }
    }

    private void buildStartPlatform(World w, int cx, int cz, int y, Material material) {
        fill(w, cx - 4, y - 1, cz - 4, cx + 4, y - 1, cz + 4, material);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (Math.abs(dx) == 4 || Math.abs(dz) == 4) {
                    w.getBlockAt(cx + dx, y, cz + dz).setType(Material.SEA_LANTERN, false);
                }
            }
        }
    }

    private void buildHorizontalPortal(World w, int cx, int cz, int y, Material frame) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
                    w.getBlockAt(cx + dx, y - 1, cz + dz).setType(frame, false);
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2) {
                        w.getBlockAt(cx + dx, y, cz + dz).setType(frame, false);
                    }
                } else {
                    w.getBlockAt(cx + dx, y - 1, cz + dz).setType(Material.AIR, false);
                    w.getBlockAt(cx + dx, y, cz + dz).setType(Material.AIR, false);
                }
            }
        }
        w.getBlockAt(cx - 2, y - 1, cz).setType(Material.CRYING_OBSIDIAN, false);
        w.getBlockAt(cx + 2, y - 1, cz).setType(Material.CRYING_OBSIDIAN, false);
        w.getBlockAt(cx, y - 1, cz - 2).setType(Material.CRYING_OBSIDIAN, false);
        w.getBlockAt(cx, y - 1, cz + 2).setType(Material.CRYING_OBSIDIAN, false);
    }

    private void buildChristmasScene(World w, int cx, int cz) {
        int tx = cx + 23, tz = cz + 8;
        for (int y = 88; y <= 178; y++) {
            w.getBlockAt(tx, y, tz).setType(Material.SPRUCE_LOG, false);
        }
        for (int layer = 0; layer < 13; layer++) {
            int y = 105 + layer * 5;
            int radius = Math.max(2, 11 - layer / 2);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= radius + 2) {
                        Material leaf = ((dx + dz + layer) % 7 == 0) ? Material.SEA_LANTERN : Material.SPRUCE_LEAVES;
                        w.getBlockAt(tx + dx, y, tz + dz).setType(leaf, false);
                    }
                }
            }
        }
        w.getBlockAt(tx, 180, tz).setType(Material.GLOWSTONE, false);
        // Visible spiral garlands and ornaments on the outer face.
        for (int i = 0; i < 38; i++) {
            int y = 108 + i * 2;
            int r = Math.max(2, 10 - (y - 108) / 8);
            int dx = (int) Math.round(Math.cos(i * 0.62) * r);
            int dz = (int) Math.round(Math.sin(i * 0.62) * r);
            w.getBlockAt(tx + dx, y, tz + dz).setType(i % 3 == 0 ? Material.RED_WOOL : Material.GLOWSTONE, false);
        }
        gift(w, cx + 30, 82, cz - 8, Material.RED_WOOL);
        gift(w, cx + 32, 82, cz + 1, Material.GREEN_WOOL);
        gift(w, cx + 25, 82, cz + 17, Material.BLUE_WOOL);
        fill(w, cx - 38, 68, cz - 38, cx + 38, 68, cz + 38, Material.SNOW_BLOCK);
        // Re-open the actual fall corridor after decorating the snow base.
        fill(w, cx - 4, 68, cz - 4, cx + 4, 90, cz + 4, Material.AIR);
    }

    private void gift(World w, int x, int y, int z, Material color) {
        fill(w, x - 2, y, z - 2, x + 2, y + 3, z + 2, color);
        fill(w, x, y, z - 2, x, y + 3, z + 2, Material.GOLD_BLOCK);
        fill(w, x - 2, y, z, x + 2, y + 3, z, Material.GOLD_BLOCK);
    }

    private void buildNetherScene(World w, int cx, int cz) {
        for (int i = 0; i < 10; i++) {
            int px = cx + (i % 2 == 0 ? -1 : 1) * (18 + (i % 4) * 5);
            int pz = cz + (i - 5) * 6;
            int base = 72 + (i % 3) * 7;
            int height = 65 + (i % 4) * 22;
            fill(w, px - 2, base, pz - 2, px + 2, base + height, pz + 2,
                    i % 2 == 0 ? Material.BASALT : Material.BLACKSTONE);
            for (int yy = base + 4; yy < base + height; yy += 9) {
                w.getBlockAt(px + 2, yy, pz).setType(Material.NETHER_QUARTZ_ORE, false);
                w.getBlockAt(px - 2, yy + 2, pz).setType(Material.SHROOMLIGHT, false);
            }
        }
        lavaPool(w, cx - 34, 86, cz + 17);
        lavaPool(w, cx + 35, 92, cz - 18);
        for (int i = 0; i < 9; i++) {
            int px = cx + (i % 2 == 0 ? -26 : 26);
            int pz = cz + (i - 4) * 5;
            w.getBlockAt(px, 96 + i * 4, pz).setType(Material.SHROOMLIGHT, false);
            w.getBlockAt(px + 1, 97 + i * 4, pz).setType(Material.GLOWSTONE, false);
        }
        fill(w, cx - 4, 58, cz - 4, cx + 4, 72, cz + 4, Material.AIR);
    }

    private void lavaPool(World w, int x, int y, int z) {
        fill(w, x - 8, y - 1, z - 5, x + 8, y - 1, z + 5, Material.BLACKSTONE);
        fill(w, x - 7, y, z - 4, x + 7, y, z + 4, Material.LAVA);
        fill(w, x - 9, y - 2, z - 6, x + 9, y - 2, z + 6, Material.BASALT);
    }

    private void buildEndScene(World w, int cx, int cz, int padY) {
        // Floating island, with a central slime landing pad and no water in the End.
        for (int dx = -18; dx <= 18; dx++) {
            for (int dz = -18; dz <= 18; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= 18 && d >= 5) {
                    int thickness = 1 + (int) ((18 - d) / 4);
                    fill(w, cx + dx, padY - thickness - 1, cz + dz,
                            cx + dx, padY - 1, cz + dz, Material.END_STONE);
                }
            }
        }
        fill(w, cx - 4, padY - 1, cz - 4, cx + 4, padY - 1, cz + 4, Material.SLIME_BLOCK);
        fill(w, cx - 7, padY - 1, cz - 7, cx + 7, padY - 1, cz + 7, Material.END_STONE);
        fill(w, cx - 4, padY - 1, cz - 4, cx + 4, padY - 1, cz + 4, Material.SLIME_BLOCK);
        for (int i = 0; i < 7; i++) {
            int px = cx + (i % 2 == 0 ? -1 : 1) * (19 + (i % 3) * 3);
            int pz = cz + (i - 3) * 6;
            for (int yy = padY + 1; yy < padY + 18 + i * 3; yy += 3) {
                w.getBlockAt(px, yy, pz).setType(Material.PURPUR_BLOCK, false);
                w.getBlockAt(px + 1, yy + 1, pz).setType(Material.END_ROD, false);
            }
        }
        // Crystal-like decoration, not functional End crystals.
        for (int dx : new int[]{-12, 12}) {
            for (int dz : new int[]{-12, 12}) {
                fill(w, cx + dx - 1, padY, cz + dz - 1, cx + dx + 1, padY + 1, cz + dz + 1, Material.OBSIDIAN);
                w.getBlockAt(cx + dx, padY + 2, cz + dz).setType(Material.END_ROD, false);
                w.getBlockAt(cx + dx, padY + 3, cz + dz).setType(Material.SEA_LANTERN, false);
            }
        }
        fill(w, cx - 4, padY, cz - 4, cx + 4, padY + 8, cz + 4, Material.AIR);
        // Restore the landing pad after clearing the air column.
        fill(w, cx - 4, padY - 1, cz - 4, cx + 4, padY - 1, cz + 4, Material.SLIME_BLOCK);
    }

    private void buildFinalEndRodTrap(World overworld, int cx, int cz) {
        int tx = cx + getConfig().getInt("final.offset-x", 40);
        int tz = cz + getConfig().getInt("final.offset-z", 0);
        int y = getConfig().getInt("final.y", 80);
        fill(overworld, tx - 3, y - 1, tz - 3, tx + 3, y - 1, tz + 3, Material.END_STONE_BRICKS);
        overworld.getBlockAt(tx, y, tz).setType(Material.END_ROD, false);
        for (int[] p : new int[][]{{-2, -2}, {-2, 2}, {2, -2}, {2, 2}}) {
            overworld.getBlockAt(tx + p[0], y, tz + p[1]).setType(Material.END_ROD, false);
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) == 3 || Math.abs(dz) == 3) {
                    overworld.getBlockAt(tx + dx, y, tz + dz).setType(Material.SEA_LANTERN, false);
                }
            }
        }
    }

    private void ensureEnderDragon(World end, int cx, int cz) {
        if (!getConfig().getBoolean("stages.end.dragon.enabled", true)) return;

        int dragonY = getConfig().getInt("stages.end.dragon.y", 150);
        int dragonX = cx + getConfig().getInt("stages.end.dragon.x-offset", 0);
        int dragonZ = cz + getConfig().getInt("stages.end.dragon.z-offset", 0);
        Location spawn = new Location(end, dragonX + 0.5, dragonY, dragonZ + 0.5);

        // Évite de créer un deuxième dragon à chaque /fallset build.
        for (Entity entity : end.getNearbyEntities(spawn, 128, 96, 128)) {
            if (entity instanceof EnderDragon) {
                getLogger().info("Un dragon de l'End est déjà présent près de l'arène.");
                return;
            }
        }

        Entity entity = end.spawnEntity(spawn, EntityType.ENDER_DRAGON);
        if (entity instanceof EnderDragon dragon) {
            dragon.setCustomName("Dragon de l'End");
            dragon.setCustomNameVisible(true);
            getLogger().info("Dragon de l'End créé à " + dragonX + " " + dragonY + " " + dragonZ + ".");
        }
    }

    private void fill(World w, int x1, int y1, int z1, int x2, int y2, int z2, Material material) {
        int minX = Math.min(x1, x2), maxX = Math.max(x1, x2);
        int minY = Math.min(y1, y2), maxY = Math.max(y1, y2);
        int minZ = Math.min(z1, z2), maxZ = Math.max(z1, z2);
        for (int xx = minX; xx <= maxX; xx++) {
            for (int yy = minY; yy <= maxY; yy++) {
                for (int zz = minZ; zz <= maxZ; zz++) {
                    w.getBlockAt(xx, yy, zz).setType(material, false);
                }
            }
        }
    }

    private void renderPortalEffects() {
        if (!portalsEnabled) return;
        World ow = world(World.Environment.NORMAL);
        World nether = world(World.Environment.NETHER);
        if (ow != null) renderPortal(ow, x(), z(), getConfig().getInt("stages.overworld.portal-y", 80));
        if (nether != null) renderPortal(nether, x(), z(), getConfig().getInt("stages.nether.portal-y", 70));
    }

    private void renderPortal(World w, int cx, int cz, int y) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Location p = new Location(w, cx + dx + 0.5, y + 0.05, cz + dz + 0.5);
                w.spawnParticle(Particle.PORTAL, p, 5, 0.25, 0.03, 0.25, 0.02);
                if (Math.abs(dx) + Math.abs(dz) == 2) {
                    w.spawnParticle(Particle.END_ROD, p, 1, 0.05, 0.02, 0.05, 0.0);
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        if (!portalsEnabled || event.getTo() == null) return;
        Player player = event.getPlayer();
        if (teleportCooldown.contains(player.getUniqueId())) return;
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to.getY() >= from.getY()) return;

        if (player.getWorld().getEnvironment() == World.Environment.NORMAL) {
            int finalX = x() + getConfig().getInt("final.offset-x", 40);
            int finalZ = z() + getConfig().getInt("final.offset-z", 0);
            int finalY = getConfig().getInt("final.y", 80);
            if (from.getY() > finalY + 1.0 && to.getY() <= finalY + 1.0
                    && Math.abs(to.getX() - (finalX + 0.5)) <= 1.4
                    && Math.abs(to.getZ() - (finalZ + 0.5)) <= 1.4) {
                finalTrapDeaths.add(player.getUniqueId());
                player.setHealth(0.0);
                return;
            }
        }

        if (Math.abs(to.getX() - from.getX()) > 1.5 || Math.abs(to.getZ() - from.getZ()) > 1.5) return;
        if (Math.abs(to.getX() - (x() + 0.5)) > 1.35 || Math.abs(to.getZ() - (z() + 0.5)) > 1.35) return;

        World.Environment env = player.getWorld().getEnvironment();
        World destinationWorld = null;
        int portalY = Integer.MIN_VALUE;
        int arrivalY = getConfig().getInt("layout.arrival-y", 300);

        if (env == World.Environment.NORMAL) {
            portalY = getConfig().getInt("stages.overworld.portal-y", 80);
            destinationWorld = world(World.Environment.NETHER);
        } else if (env == World.Environment.NETHER) {
            portalY = getConfig().getInt("stages.nether.portal-y", 70);
            destinationWorld = world(World.Environment.THE_END);
        } else if (env == World.Environment.THE_END) {
            portalY = getConfig().getInt("stages.end.portal-y", 65);
            destinationWorld = world(World.Environment.NORMAL);
        }
        if (destinationWorld == null || from.getY() < portalY || to.getY() > portalY) return;

        int destinationX = x();
        int destinationZ = z();
        if (env == World.Environment.THE_END) {
            destinationX += getConfig().getInt("final.offset-x", 40);
            destinationZ += getConfig().getInt("final.offset-z", 0);
        }
        destinationWorld.getChunkAt(destinationX >> 4, destinationZ >> 4).load(true);
        Location destination = new Location(destinationWorld, destinationX + 0.5, arrivalY, destinationZ + 0.5,
                to.getYaw(), to.getPitch());
        Vector velocity = player.getVelocity().clone();
        teleportCooldown.add(player.getUniqueId());
        boolean success = player.teleport(destination, org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.PLUGIN,
                TeleportFlag.Relative.VELOCITY_X,
                TeleportFlag.Relative.VELOCITY_Y,
                TeleportFlag.Relative.VELOCITY_Z,
                TeleportFlag.Relative.VELOCITY_ROTATION);
        if (success) {
            Bukkit.getScheduler().runTask(this, () -> {
                if (player.isOnline()) player.setVelocity(velocity);
            });
        } else {
            teleportCooldown.remove(player.getUniqueId());
            return;
        }
        // Le délai ne doit pas couvrir toute la chute jusqu'au portail suivant.
        // Deux ticks suffisent à éviter les événements de mouvement doublons du transfert.
        Bukkit.getScheduler().runTaskLater(this,
                () -> teleportCooldown.remove(player.getUniqueId()), 2L);
    }

    @EventHandler
    public void customizeFinalDeathMessage(PlayerDeathEvent event) {
        if (!finalTrapDeaths.remove(event.getEntity().getUniqueId())) return;
        String template = getConfig().getString("final.death-message",
                "&c%player% a terminé le parcours… mais a échoué sur l'End Rod !");
        String message = template.replace("%player%", event.getEntity().getName());
        event.setDeathMessage(org.bukkit.ChatColor.translateAlternateColorCodes('&', message));
    }

    @EventHandler(ignoreCancelled = true)
    public void protectEndLanding(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (player.getWorld().getEnvironment() != World.Environment.THE_END) return;
        int padY = getConfig().getInt("stages.end.landing-y", 60);
        if (Math.abs(player.getX() - (x() + 0.5)) <= 8
                && Math.abs(player.getZ() - (z() + 0.5)) <= 8
                && player.getLocation().getY() <= padY + 12) {
            event.setCancelled(true);
        }
    }

    private void teleportToStart(Player player, int stage) {
        World.Environment env;
        int startY;
        switch (stage) {
            case 1 -> {
                env = World.Environment.NORMAL;
                startY = getConfig().getInt("stages.overworld.start-y", 311);
            }
            case 2 -> {
                env = World.Environment.NETHER;
                startY = getConfig().getInt("stages.nether.start-y", 311);
            }
            case 3 -> {
                env = World.Environment.THE_END;
                startY = getConfig().getInt("stages.end.start-y", 311);
            }
            default -> {
                player.sendMessage("§cÉtape invalide. Utilise 1, 2 ou 3.");
                return;
            }
        }
        World target = world(env);
        if (target == null) {
            player.sendMessage("§cDimension non chargée.");
            return;
        }
        Location start = new Location(target, x() + 0.5, startY, z() + 0.5, 0.0f, 90.0f);
        target.getChunkAt(x() >> 4, z() >> 4).load(true);
        player.teleport(start);
        player.sendMessage("§aDépart de l'étape " + stage + " : " + target.getName()
                + " " + x() + " " + startY + " " + z());
    }

    private void sendInfo(CommandSender sender) {
        sender.sendMessage("§6FallPortals — Paper 26.3");
        sender.sendMessage("§eCentre: " + x() + ", " + z() + " | Arrivée: Y="
                + getConfig().getInt("layout.arrival-y", 300));
        sender.sendMessage("§eOverworld: départ Y=311, portail Y="
                + getConfig().getInt("stages.overworld.portal-y", 80));
        sender.sendMessage("§eNether: départ Y=311, portail Y="
                + getConfig().getInt("stages.nether.portal-y", 70));
        sender.sendMessage("§eEnd: départ Y=311, portail Y="
                + getConfig().getInt("stages.end.portal-y", 65));
        sender.sendMessage("§eFinal: retour Overworld, End Rod à X="
                + (x() + getConfig().getInt("final.offset-x", 40)) + " Y="
                + getConfig().getInt("final.y", 80) + " Z="
                + (z() + getConfig().getInt("final.offset-z", 0)));
        sender.sendMessage("§ePortails: " + (portalsEnabled ? "§aACTIFS" : "§cINACTIFS"));
    }
}
