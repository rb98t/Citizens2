package net.citizensnpcs.npc;

import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.metadata.FixedMetadataValue;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.util.SpigotUtil;
import net.citizensnpcs.util.NMS;

public abstract class AbstractEntityController implements EntityController {
    private Entity bukkitEntity;

    public AbstractEntityController() {
    }

    @Override
    public void create(Location at, NPC npc) {
        bukkitEntity = createEntity(at, npc);
        if (npc != null) {
            bukkitEntity.setMetadata("NPC", new FixedMetadataValue(CitizensAPI.getPlugin(), true));
            bukkitEntity.setMetadata("NPC-ID", new FixedMetadataValue(CitizensAPI.getPlugin(), npc.getId()));
            bukkitEntity.setMetadata("NPC-NAME", new FixedMetadataValue(CitizensAPI.getPlugin(), npc.getFullName()));
        }
    }

    protected abstract Entity createEntity(Location at, NPC npc);

    @Override
    public void die() {
        if (bukkitEntity == null)
            return;
        bukkitEntity.removeMetadata("NPC", CitizensAPI.getPlugin());
        bukkitEntity.removeMetadata("NPC-ID", CitizensAPI.getPlugin());
        bukkitEntity.removeMetadata("NPC-NAME", CitizensAPI.getPlugin());
        bukkitEntity = null;
    }

    @Override
    public Entity getBukkitEntity() {
        return bukkitEntity;
    }

    @Override
    public void remove() {
        if (bukkitEntity == null)
            return;
        final Entity toRemove = bukkitEntity;
        bukkitEntity = null;
        Runnable doRemove = () -> {
            if (toRemove instanceof Player) {
                // On Folia, removing the player from the world untracks it from the player chunk loader, and
                // discarding it then tries to untrack it again, which throws
                if (!SpigotUtil.isFoliaServer()) {
                    NMS.removeFromWorld(toRemove);
                }
                NMS.remove(toRemove);
            } else {
                toRemove.remove();
            }
            toRemove.removeMetadata("NPC", CitizensAPI.getPlugin());
            toRemove.removeMetadata("NPC-ID", CitizensAPI.getPlugin());
            toRemove.removeMetadata("NPC-NAME", CitizensAPI.getPlugin());
        };
        if (SpigotUtil.isFoliaServer() && !CitizensAPI.getScheduler().isOnOwnerThread(toRemove.getLocation())) {
            CitizensAPI.getScheduler().checkedRunEntityTask(toRemove, doRemove);
        } else {
            doRemove.run();
        }
    }

    @Override
    public void spawn(Location at, Consumer<Boolean> isSpawned) {
        NMS.addEntityToWorld(bukkitEntity, CreatureSpawnEvent.SpawnReason.CUSTOM, isSpawned);
    }
}