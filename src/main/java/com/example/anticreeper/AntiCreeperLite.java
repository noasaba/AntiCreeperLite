package com.example.anticreeper;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * JARのバイトコードから復元したソースコード。
 * 原本のコメント・空白・一部の表記は復元できないため、動作の再現を優先しています。
 */
public class AntiCreeperLite extends JavaPlugin implements Listener, CommandExecutor {
    private static final long EXPLOSION_EXPIRY_NANOS = 1_000_000_000L;

    private final List<CreeperExplosion> creeperExplosions = new ArrayList<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
        PluginCommand reloadCommand = getCommand("anticreeper");
        if (reloadCommand != null) {
            reloadCommand.setExecutor(this);
        }
        getLogger().info("AntiCreeperLite v" + getDescription().getVersion()
                + " enabled. block=" + isDamageDisabled("disable_block_damage")
                + " player=" + isDamageDisabled("disable_player_damage")
                + " mob=" + isDamageDisabled("disable_mob_damage")
                + " entity=" + isDamageDisabled("disable_entity_damage"));
    }

    private boolean isDamageDisabled(String configKey) {
        return getConfig().getBoolean(configKey, true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplosionPrime(ExplosionPrimeEvent event) {
        if (!(event.getEntity() instanceof Creeper creeper)) {
            return;
        }

        long createdAtNanos = System.nanoTime();
        removeExpiredExplosions(createdAtNanos);

        Location location = event.getEntity().getLocation();
        creeperExplosions.add(new CreeperExplosion(
                location.getWorld().getUID(),
                location.getX(),
                location.getY(),
                location.getZ(),
                event.getRadius(),
                createdAtNanos,
                !creeper.isPowered()
        ));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (!(event.getEntity() instanceof Creeper creeper) || creeper.isPowered()) {
            return;
        }

        if (isDamageDisabled("disable_block_damage")) {
            event.blockList().clear();
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_EXPLOSION) {
            return;
        }

        Entity victim = event.getEntity();
        if (victim instanceof Vehicle) {
            return;
        }
        if (victim instanceof Hanging) {
            return;
        }

        if (!isManagedCreeperExplosionNear(victim.getLocation())) {
            return;
        }

        if (victim instanceof Player && isDamageDisabled("disable_player_damage")) {
            event.setCancelled(true);
            return;
        }

        if (victim instanceof ArmorStand) {
            if (isDamageDisabled("disable_entity_damage")) {
                event.setCancelled(true);
            }
            return;
        }

        if (victim instanceof LivingEntity) {
            if (isDamageDisabled("disable_mob_damage")) {
                event.setCancelled(true);
            }
            return;
        }

        if (isDamageDisabled("disable_entity_damage")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVehicleDamage(VehicleDamageEvent event) {
        if (!isDamageDisabled("disable_entity_damage")) {
            return;
        }
        if (!isManagedCreeperExplosionNear(event.getVehicle().getLocation())) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakEvent event) {
        if (!isDamageDisabled("disable_entity_damage")) {
            return;
        }
        if (event.getCause() != HangingBreakEvent.RemoveCause.EXPLOSION) {
            return;
        }
        if (!isManagedCreeperExplosionNear(event.getEntity().getLocation())) {
            return;
        }
        event.setCancelled(true);
    }

    private boolean isManagedCreeperExplosionNear(Location location) {
        long now = System.nanoTime();
        removeExpiredExplosions(now);

        UUID worldId = location.getWorld().getUID();
        double x = location.getX();
        double y = location.getY();
        double z = location.getZ();

        CreeperExplosion closestExplosion = null;
        double closestDistanceSquared = Double.POSITIVE_INFINITY;
        for (CreeperExplosion explosion : creeperExplosions) {
            if (!explosion.worldId().equals(worldId)) {
                continue;
            }

            double reach = Math.max(explosion.radius() * 2.0, 1.0);
            double deltaX = explosion.x() - x;
            double deltaY = explosion.y() - y;
            double deltaZ = explosion.z() - z;
            double distanceSquared = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;
            if (distanceSquared <= reach * reach && distanceSquared <= closestDistanceSquared) {
                closestExplosion = explosion;
                closestDistanceSquared = distanceSquared;
            }
        }
        return closestExplosion != null && closestExplosion.isManaged();
    }

    private void removeExpiredExplosions(long nowNanos) {
        Iterator<CreeperExplosion> iterator = creeperExplosions.iterator();
        while (iterator.hasNext()) {
            CreeperExplosion explosion = iterator.next();
            if (nowNanos - explosion.createdAtNanos() > EXPLOSION_EXPIRY_NANOS) {
                iterator.remove();
            }
        }
    }

    private record CreeperExplosion(
            UUID worldId,
            double x,
            double y,
            double z,
            double radius,
            long createdAtNanos,
            boolean isManaged
    ) {
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("anticreeper.admin")) {
                sender.sendMessage("§cPermission denied.");
                return true;
            }
            reloadConfig();
            sender.sendMessage("§a[AntiCreeperLite] Config reloaded.");
            return true;
        }
        sender.sendMessage("§eUsage: /acl reload");
        return true;
    }
}
