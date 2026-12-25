package com.imperium.aeternum.talent;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.network.ImperiumNetworking;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

import java.util.*;

/**
 * Server-authoritative PersistentState manager for every player's Cursus Honorum progression
 * and live Minecraft 1.21.4 EntityAttributeModifier bonuses.
 */
public final class TalentManager extends PersistentState {
    private static final String STATE_KEY = "imperium_cursus_honorum";
    private static final Identifier HP_MOD = ImperiumMod.id("talent_hp");
    private static final Identifier DMG_MOD = ImperiumMod.id("talent_dmg");
    private static final Identifier ARMOR_MOD = ImperiumMod.id("talent_armor");
    private static final Identifier SPD_MOD = ImperiumMod.id("talent_spd");
    private static final Identifier ASPD_MOD = ImperiumMod.id("talent_aspd");
    private static final Identifier BREAK_SPD_MOD = ImperiumMod.id("talent_break_spd");
    private static final Identifier LUCK_MOD = ImperiumMod.id("talent_luck");
    private static final Identifier KB_RES_MOD = ImperiumMod.id("talent_kb_res");

    private final Map<UUID, CursusHonorumData> playerData = new HashMap<>();

    public static final Type<TalentManager> TYPE = new Type<>(
            TalentManager::new,
            TalentManager::readNbt,
            null);

    public static TalentManager getState(MinecraftServer server) {
        ServerWorld overworld = server.getWorld(World.OVERWORLD);
        return overworld.getPersistentStateManager().getOrCreate(TYPE, STATE_KEY);
    }

    public static CursusHonorumData get(ServerPlayerEntity player) {
        if (player.getServer() == null) return new CursusHonorumData();
        TalentManager state = getState(player.getServer());
        return state.playerData.computeIfAbsent(player.getUuid(), k -> new CursusHonorumData());
    }

    public static float getBonusCoinChance(ServerPlayerEntity player) {
        if (player == null) return 0.0f;
        return get(player).getBonusCoinChance();
    }

    public static void addGloria(ServerPlayerEntity player, int amount) {
        if (player.getServer() == null) return;
        TalentManager state = getState(player.getServer());
        CursusHonorumData data = state.playerData.computeIfAbsent(player.getUuid(), k -> new CursusHonorumData());
        CursusHonorumData.RomanRank oldRank = data.getRank();
        int scaledAmount = (int) Math.round(amount * com.imperium.aeternum.config.ImperiumConfig.get().gloriaXpMultiplier);
        int gained = data.addGloria(Math.max(1, scaledAmount));
        state.markDirty();
        if (data.getRank() != oldRank) {
            player.sendMessage(Text.literal("🏛️ CURSUS HONORUM AUFSTIEG! Neuer Rang: " + data.getRank().title + " (Drücke [K] für Talentpunkte!)").formatted(Formatting.GOLD, Formatting.BOLD), false);
            if (com.imperium.aeternum.config.ImperiumConfig.get().enableCustomSounds) {
                player.getServerWorld().playSound(null, player.getBlockPos(), com.imperium.aeternum.registry.ModSounds.TRIUMPH_FANFARE,
                        net.minecraft.sound.SoundCategory.PLAYERS, 1.3f, 1.0f);
            }
        } else if (gained > 0) {
            player.sendMessage(Text.literal("⭐ +" + gained + " Gloria-XP (" + data.getGloria() + ")").formatted(Formatting.YELLOW), true);
        }
        ImperiumNetworking.syncTalentData(player, false);
    }

    public static void onPlayerKillEnemy(ServerPlayerEntity player, int gloriaReward) {
        addGloria(player, gloriaReward);
        CursusHonorumData data = get(player);
        if (data.hasTalent(TalentNode.ARENAE_BLOODTHIRST)) {
            player.heal(2.0f);
        }
        float bonusCoinChance = getBonusCoinChance(player);
        if (bonusCoinChance > 0.0f && player.getRandom().nextFloat() < bonusCoinChance) {
            int bonusCoins = gloriaReward >= 100 ? (3 + player.getRandom().nextInt(4)) : (1 + player.getRandom().nextInt(2));
            player.getInventory().offerOrDrop(new net.minecraft.item.ItemStack(com.imperium.aeternum.registry.ModItems.COIN_DENARIUS, bonusCoins));
        }
    }

    public static boolean tryUnlock(ServerPlayerEntity player, String talentId) {
        if (player.getServer() == null) return false;
        TalentNode node = TalentNode.byId(talentId);
        TalentManager state = getState(player.getServer());
        CursusHonorumData data = state.playerData.computeIfAbsent(player.getUuid(), k -> new CursusHonorumData());
        if (data.unlock(node)) {
            state.markDirty();
            applyAttributes(player, data);
            ImperiumNetworking.syncTalentData(player, false);
            com.imperium.aeternum.quest.QuestManager.recordProgress(player, com.imperium.aeternum.quest.QuestObjectiveType.UNLOCK_TALENT, 1, node.id);
            player.sendMessage(Text.literal("✨ Talent freigeschaltet: " + node.title + " (" + node.description + ")").formatted(Formatting.GOLD), true);
            return true;
        }
        return false;
    }

    public static int resetTalents(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) return 0;
        TalentManager state = getState(player.getServer());
        CursusHonorumData data = state.playerData.computeIfAbsent(player.getUuid(), k -> new CursusHonorumData());
        int refunded = data.resetTalents();
        state.markDirty();
        applyAttributes(player, data);
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
        ImperiumNetworking.syncTalentData(player, false);
        player.sendMessage(Text.translatableWithFallback(
                "imperium.talent.reset",
                "🏛️ Cursus Honorum zurückgesetzt! %s Talentpunkte erstattet (%s verfügbar).",
                refunded, data.getAvailablePoints()).formatted(Formatting.GOLD), false);
        return refunded;
    }

    public static void applyAttributes(ServerPlayerEntity player, CursusHonorumData data) {
        setModifier(player.getAttributeInstance(EntityAttributes.MAX_HEALTH), HP_MOD, data.getBonusHealth(), EntityAttributeModifier.Operation.ADD_VALUE);
        setModifier(player.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE), DMG_MOD, data.getBonusAttackDamage(), EntityAttributeModifier.Operation.ADD_VALUE);
        setModifier(player.getAttributeInstance(EntityAttributes.ARMOR), ARMOR_MOD, data.getBonusArmor(), EntityAttributeModifier.Operation.ADD_VALUE);
        setModifier(player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED), SPD_MOD, data.getBonusSpeedRatio(), EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        setModifier(player.getAttributeInstance(EntityAttributes.ATTACK_SPEED), ASPD_MOD, data.getBonusAttackSpeedRatio(), EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        setModifier(player.getAttributeInstance(EntityAttributes.BLOCK_BREAK_SPEED), BREAK_SPD_MOD, data.getBonusBlockBreakSpeedRatio(), EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        setModifier(player.getAttributeInstance(EntityAttributes.LUCK), LUCK_MOD, data.getBonusLuck(), EntityAttributeModifier.Operation.ADD_VALUE);
        setModifier(player.getAttributeInstance(EntityAttributes.KNOCKBACK_RESISTANCE), KB_RES_MOD, data.getBonusKnockbackResistance(), EntityAttributeModifier.Operation.ADD_VALUE);
    }

    private static void setModifier(EntityAttributeInstance inst, Identifier id, double value, EntityAttributeModifier.Operation op) {
        if (inst == null) return;
        inst.removeModifier(id);
        if (Math.abs(value) > 0.0001) {
            inst.addPersistentModifier(new EntityAttributeModifier(id, value, op));
        }
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        NbtCompound playersNbt = new NbtCompound();
        for (var entry : playerData.entrySet()) {
            NbtCompound p = new NbtCompound();
            p.putInt("gloria", entry.getValue().getGloria());
            p.putInt("spent", entry.getValue().getSpentPoints());
            NbtList list = new NbtList();
            for (String tid : entry.getValue().getUnlockedTalents()) {
                list.add(NbtString.of(tid));
            }
            p.put("unlocked", list);
            playersNbt.put(entry.getKey().toString(), p);
        }
        nbt.put("players", playersNbt);
        return nbt;
    }

    public static TalentManager readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        TalentManager state = new TalentManager();
        NbtCompound playersNbt = nbt.getCompound("players");
        for (String key : playersNbt.getKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                NbtCompound p = playersNbt.getCompound(key);
                CursusHonorumData data = new CursusHonorumData();
                data.setGloria(p.getInt("gloria"));
                data.setSpentPoints(p.getInt("spent"));
                Set<String> unlocked = new HashSet<>();
                NbtList list = p.getList("unlocked", NbtString.STRING_TYPE);
                for (int i = 0; i < list.size(); i++) {
                    unlocked.add(list.getString(i));
                }
                data.loadUnlocked(unlocked);
                state.playerData.put(uuid, data);
            } catch (IllegalArgumentException ignored) {}
        }
        return state;
    }
}
