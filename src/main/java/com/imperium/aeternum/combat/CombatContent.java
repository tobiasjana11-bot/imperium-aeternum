package com.imperium.aeternum.combat;

import com.imperium.aeternum.ImperiumMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;
import java.util.function.Function;

/**
 * Central MARS v2.0.0 Combat Registry:
 * Registers 3D Projectile Entities (PilumProjectileEntity, ReteProjectileEntity),
 * the rideable 3D GeckoLib Roman Quadriga Chariot (QuadrigaEntity + QUADRIGA_CHARIOT item),
 * and the Golden Roman Legionary Eagle Standard (AQUILA_STANDARD).
 *
 * Note: ModEntities.ARENA_LION is switched to ArenaLionEntity::new + ArenaLionEntity.createLionAttributes()
 * by the coordinator at the Integration Gate so arena_lion is never double-registered.
 */
public final class CombatContent {
    public static final EntityType<PilumProjectileEntity> PILUM_PROJECTILE = registerEntity(
            "pilum_projectile",
            EntityType.Builder.<PilumProjectileEntity>create(PilumProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.5f, 0.5f)
                    .maxTrackingRange(6)
                    .trackingTickInterval(10)
    );

    public static final EntityType<ReteProjectileEntity> RETE_PROJECTILE = registerEntity(
            "rete_projectile",
            EntityType.Builder.<ReteProjectileEntity>create(ReteProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.75f, 0.45f)
                    .maxTrackingRange(6)
                    .trackingTickInterval(10)
    );

    public static final EntityType<QuadrigaEntity> QUADRIGA = registerEntity(
            "quadriga",
            EntityType.Builder.create(QuadrigaEntity::new, SpawnGroup.CREATURE)
                    .dimensions(1.75f, 1.55f)
                    .maxTrackingRange(10)
    );

    public static final Item QUADRIGA_CHARIOT = registerItem(
            "quadriga_chariot",
            QuadrigaChariotItem::new,
            new Item.Settings().maxCount(1).rarity(Rarity.RARE)
    );

    public static final Item AQUILA_STANDARD = registerItem(
            "aquila_standard",
            AquilaStandardItem::new,
            new Item.Settings().maxCount(1).rarity(Rarity.EPIC)
    );

    private CombatContent() {
    }

    private static <T extends Entity> EntityType<T> registerEntity(String id, EntityType.Builder<T> builder) {
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, ImperiumMod.id(id));
        return Registry.register(Registries.ENTITY_TYPE, key, builder.build(key));
    }

    private static Item registerItem(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, ImperiumMod.id(name));
        return Registry.register(Registries.ITEM, key, factory.apply(settings.registryKey(key)));
    }

    public static void initialize() {
        FabricDefaultAttributeRegistry.register(QUADRIGA, QuadrigaEntity.createQuadrigaAttributes());
        ImperiumMod.LOGGER.info("Registered MARS v2.0.0 3D projectiles, Roman Quadriga chariot & Aquila legionary standard.");
    }

    public static List<Item> getCombatItems() {
        return List.of(QUADRIGA_CHARIOT, AQUILA_STANDARD);
    }

    /**
     * Placement item for the 3D Roman Bronze Quadriga Chariot.
     */
    public static class QuadrigaChariotItem extends Item {
        public QuadrigaChariotItem(Settings settings) {
            super(settings);
        }

        @Override
        public ActionResult useOnBlock(ItemUsageContext context) {
            World world = context.getWorld();
            BlockPos placePos = context.getBlockPos().offset(context.getSide());
            if (!world.isClient && world instanceof ServerWorld serverWorld) {
                QuadrigaEntity chariot = QUADRIGA.create(serverWorld, SpawnReason.SPAWN_ITEM_USE);
                if (chariot == null) {
                    return ActionResult.FAIL;
                }
                float yaw = context.getPlayer() != null ? context.getPlayer().getYaw() : 0.0f;
                chariot.refreshPositionAndAngles(
                        placePos.getX() + 0.5,
                        placePos.getY(),
                        placePos.getZ() + 0.5,
                        yaw,
                        0.0f
                );
                serverWorld.spawnEntity(chariot);
                serverWorld.playSound(
                        null,
                        placePos,
                        SoundEvents.ITEM_ARMOR_EQUIP_GOLD.value(),
                        SoundCategory.PLAYERS,
                        1.0f,
                        0.9f
                );
                ItemStack stack = context.getStack();
                if (context.getPlayer() == null || !context.getPlayer().isCreative()) {
                    stack.decrement(1);
                }
            }
            return ActionResult.SUCCESS;
        }
    }
}
