package com.imperium.aeternum.quest;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.combat.QuadrigaEntity;
import com.imperium.aeternum.config.ImperiumConfig;
import com.imperium.aeternum.diplomacy.DiplomacyManager;
import com.imperium.aeternum.entity.Faction;
import com.imperium.aeternum.entity.WarElephantEntity;
import com.imperium.aeternum.map.MapDiscoveryManager;
import com.imperium.aeternum.registry.ModSounds;
import com.imperium.aeternum.talent.TalentManager;
import com.imperium.aeternum.world.ImperiumDimension;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

import java.util.*;

/**
 * Server-authoritative PersistentState for WoW-style Campaign, Side, and Repeatable Quests.
 */
public final class QuestManager extends PersistentState {
    private static final String STATE_KEY = "imperium_quests_v21";
    private final Map<UUID, PlayerQuestData> players = new HashMap<>();

    public static final Type<QuestManager> TYPE = new Type<>(QuestManager::new, QuestManager::readNbt, null);

    public static QuestManager getState(MinecraftServer server) {
        ServerWorld overworld = server.getWorld(World.OVERWORLD);
        return overworld.getPersistentStateManager().getOrCreate(TYPE, STATE_KEY);
    }

    public static PlayerQuestData get(ServerPlayerEntity player) {
        QuestManager state = getState(player.getServer());
        PlayerQuestData data = state.players.computeIfAbsent(player.getUuid(), id -> {
            PlayerQuestData d = new PlayerQuestData();
            d.ensureStarterCampaign();
            state.markDirty();
            return d;
        });
        data.ensureStarterCampaign();
        return data;
    }

    public static void initialize() {
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killedEntity) -> {
            if (entity instanceof ServerPlayerEntity sp) {
                Identifier eid = Registries.ENTITY_TYPE.getId(killedEntity.getType());
                recordProgress(sp, QuestObjectiveType.KILL_ENTITY, 1, eid.toString());
            }
        });

        // Lightweight 1-second (20-tick) inventory, dimension, mount & exploration quest scanner
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 0) return;
            for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                scanPassiveProgress(sp);
            }
        });
    }

    private static void scanPassiveProgress(ServerPlayerEntity player) {
        PlayerQuestData data = get(player);
        if (data.getActiveProgress().isEmpty()) return;

        boolean changed = false;
        for (String qid : new ArrayList<>(data.getActiveProgress().keySet())) {
            QuestDefinition def = QuestCatalog.byId(qid);
            if (def == null || data.isReadyToClaim(qid)) continue;

            switch (def.objectiveType()) {
                case COLLECT_ITEM -> {
                    int count = countMatchingItems(player, def.targetFilter());
                    if (count > data.getProgress(qid)) {
                        changed |= applyProgress(player, data, def, count, true);
                    }
                }
                case ENTER_ANTIQUITAS -> {
                    if (player.getWorld().getRegistryKey().equals(ImperiumDimension.ANTIQUITAS)) {
                        changed |= applyProgress(player, data, def, 1, true);
                    }
                }
                case EQUIP_OR_HOLD_ANCIENT_ARMOR -> {
                    if (hasAnyImperiumArmor(player)) {
                        changed |= applyProgress(player, data, def, 1, true);
                    }
                }
                case CRAFT_OR_HOLD_PAINTING -> {
                    if (player.getInventory().count(Items.PAINTING) > 0) {
                        changed |= applyProgress(player, data, def, 1, true);
                    }
                }
                case RIDE_OR_CRAFT_MOUNT -> {
                    Entity vehicle = player.getVehicle();
                    boolean riding = vehicle instanceof QuadrigaEntity || vehicle instanceof WarElephantEntity;
                    boolean hasChariot = countMatchingItems(player, "imperium:quadriga_chariot") > 0;
                    if (riding || hasChariot) {
                        changed |= applyProgress(player, data, def, 1, true);
                    }
                }
                case USE_LIVING_ANTIQUITY -> {
                    if (player.hasStatusEffect(StatusEffects.ABSORPTION) && player.hasStatusEffect(StatusEffects.HASTE)) {
                        changed |= applyProgress(player, data, def, 1, true);
                    }
                }
                case DISCOVER_REGIONS -> {
                    int discovered = MapDiscoveryManager.get(player).getDiscoveredRegions().size();
                    if (discovered > data.getProgress(qid)) {
                        changed |= applyProgress(player, data, def, discovered, true);
                    }
                }
                default -> {}
            }
        }

        if (changed) {
            getState(player.getServer()).markDirty();
            QuestNetworking.syncQuests(player, false);
        }
    }

    public static void recordProgress(ServerPlayerEntity player, QuestObjectiveType type, int delta, String detailKey) {
        if (player == null || player.getServer() == null) return;
        PlayerQuestData data = get(player);
        boolean changed = false;
        for (String qid : new ArrayList<>(data.getActiveProgress().keySet())) {
            QuestDefinition def = QuestCatalog.byId(qid);
            if (def == null || def.objectiveType() != type || data.isReadyToClaim(qid)) continue;
            if (!matchesFilter(def.targetFilter(), detailKey)) continue;
            changed |= applyProgress(player, data, def, data.getProgress(qid) + delta, false);
        }
        if (changed) {
            getState(player.getServer()).markDirty();
            QuestNetworking.syncQuests(player, false);
        }
    }

    private static boolean applyProgress(ServerPlayerEntity player, PlayerQuestData data, QuestDefinition def, int newVal, boolean absolute) {
        boolean wasReady = data.isReadyToClaim(def.id());
        boolean updated = absolute ? data.setProgress(def.id(), newVal) : data.setProgress(def.id(), newVal);
        if (updated && !wasReady && data.isReadyToClaim(def.id())) {
            if (ImperiumConfig.get().enableCustomSounds) {
                player.getServerWorld().playSound(null, player.getBlockPos(), ModSounds.TRIUMPH_FANFARE, SoundCategory.PLAYERS, 0.9f, 1.15f);
            }
            player.sendMessage(Text.literal("🏆 QUEST BEREIT ZUR ABGABE: " + def.title() + " — Drücke [L] für deine Belohnung!")
                    .formatted(Formatting.GOLD, Formatting.BOLD), false);
            player.sendMessage(Text.literal("✔ Quest abgeschlossen: " + def.title() + " [L]").formatted(Formatting.GOLD), true);
        }
        return updated;
    }

    public static void acceptQuest(ServerPlayerEntity player, String questId) {
        PlayerQuestData data = get(player);
        if (data.accept(questId)) {
            getState(player.getServer()).markDirty();
            QuestDefinition def = QuestCatalog.byId(questId);
            if (def != null) {
                player.sendMessage(Text.literal("📜 Quest angenommen: " + def.title()).formatted(Formatting.YELLOW), true);
            }
            QuestNetworking.syncQuests(player, false);
        }
    }

    public static void trackQuest(ServerPlayerEntity player, String questId) {
        PlayerQuestData data = get(player);
        data.setTrackedQuestId(questId);
        getState(player.getServer()).markDirty();
        QuestNetworking.syncQuests(player, false);
    }

    public static void claimReward(ServerPlayerEntity player, String questId) {
        PlayerQuestData data = get(player);
        QuestDefinition claimed = data.claim(questId);
        if (claimed == null) return;

        if (claimed.gloriaReward() > 0) {
            TalentManager.addGloria(player, claimed.gloriaReward());
        }
        if (claimed.factionRepId() != null && claimed.factionRepBonus() != 0) {
            Faction f = Faction.byName(claimed.factionRepId());
            if (f != null) {
                DiplomacyManager.addReputation(player, f, claimed.factionRepBonus());
            }
        }
        for (QuestDefinition.RewardItem ri : claimed.rewardItems()) {
            Item item = Registries.ITEM.get(Identifier.of(ri.itemId()));
            if (item != Items.AIR) {
                player.getInventory().offerOrDrop(new ItemStack(item, ri.count()));
            }
        }

        if (ImperiumConfig.get().enableCustomSounds) {
            player.getServerWorld().playSound(null, player.getBlockPos(), ModSounds.TRIUMPH_FANFARE, SoundCategory.PLAYERS, 1.3f, 1.0f);
        }
        player.sendMessage(Text.literal("🏛️ BELOHNUNG ERHALTEN (" + claimed.title() + "): " + claimed.rewardSummary())
                .formatted(Formatting.GOLD, Formatting.BOLD), false);
        if (claimed.nextCampaignId() != null) {
            QuestDefinition next = QuestCatalog.byId(claimed.nextCampaignId());
            if (next != null) {
                player.sendMessage(Text.literal("❗ NEUES KAPITEL GESTARTET: " + next.title() + " — " + next.objectiveText())
                        .formatted(Formatting.YELLOW), false);
            }
        }

        getState(player.getServer()).markDirty();
        QuestNetworking.syncQuests(player, false);
    }

    private static boolean matchesFilter(String filter, String detailKey) {
        if (filter == null || filter.isEmpty() || filter.equals("*")) return true;
        if (detailKey == null) return false;
        for (String part : filter.split("\\|")) {
            if (part.equalsIgnoreCase(detailKey)) return true;
        }
        return false;
    }

    private static int countMatchingItems(ServerPlayerEntity player, String filter) {
        int total = 0;
        String[] targets = filter.split("\\|");
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (st.isEmpty()) continue;
            String id = Registries.ITEM.getId(st.getItem()).toString();
            for (String t : targets) {
                if (id.equals(t)) {
                    total += st.getCount();
                    break;
                }
            }
        }
        return total;
    }

    private static boolean hasAnyImperiumArmor(ServerPlayerEntity player) {
        for (ItemStack armor : player.getArmorItems()) {
            if (!armor.isEmpty() && Registries.ITEM.getId(armor.getItem()).getNamespace().equals(ImperiumMod.MOD_ID)) {
                return true;
            }
        }
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (!st.isEmpty() && st.getItem() instanceof ArmorItem
                    && Registries.ITEM.getId(st.getItem()).getNamespace().equals(ImperiumMod.MOD_ID)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        NbtCompound root = new NbtCompound();
        for (var e : players.entrySet()) {
            NbtCompound pNbt = new NbtCompound();
            NbtCompound activeNbt = new NbtCompound();
            for (var a : e.getValue().getActiveProgress().entrySet()) {
                activeNbt.putInt(a.getKey(), a.getValue());
            }
            pNbt.put("active", activeNbt);
            NbtList done = new NbtList();
            for (String cid : e.getValue().getCompletedQuests()) {
                done.add(NbtString.of(cid));
            }
            pNbt.put("completed", done);
            pNbt.putString("tracked", e.getValue().getTrackedQuestId());
            root.put(e.getKey().toString(), pNbt);
        }
        nbt.put("players", root);
        return nbt;
    }

    public static QuestManager readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        QuestManager state = new QuestManager();
        NbtCompound root = nbt.getCompound("players");
        for (String uuidStr : root.getKeys()) {
            try {
                UUID uuid = UUID.fromString(uuidStr);
                NbtCompound pNbt = root.getCompound(uuidStr);
                Map<String, Integer> active = new LinkedHashMap<>();
                NbtCompound activeNbt = pNbt.getCompound("active");
                for (String k : activeNbt.getKeys()) {
                    active.put(k, activeNbt.getInt(k));
                }
                List<String> done = new ArrayList<>();
                NbtList doneList = pNbt.getList("completed", 8);
                for (int i = 0; i < doneList.size(); i++) {
                    done.add(doneList.getString(i));
                }
                PlayerQuestData data = new PlayerQuestData();
                data.loadState(active, done, pNbt.getString("tracked"));
                state.players.put(uuid, data);
            } catch (IllegalArgumentException ignored) {}
        }
        return state;
    }
}
