package com.imperium.aeternum.living;

import com.imperium.aeternum.registry.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ConsumableComponent;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.ApplyEffectsConsumeEffect;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

import java.util.List;
import java.util.Optional;

/**
 * BlockEntity for VintageAmphoraBlock (imperium:vintage_amphora).
 * Ticks resource-efficiently strictly once every 100 server ticks while sealed,
 * aging Mustum over 3 stages into true Terroir Vintage Falernian Wine (Annorum Antiquum).
 */
public class VintageAmphoraBlockEntity extends BlockEntity {
    public static final int STAGE_2_THRESHOLD = 12;
    public static final int STAGE_3_THRESHOLD = 24;

    private String terroirBiomeId = "imperium:latium_plains";
    private int agingProgress = 0;
    private int vintageStage = 0; // 0 = empty, 1 = Mustum Recens, 2 = Vinum Vetus, 3 = Falernum Annorum Antiquum
    private boolean sealed = false;

    public VintageAmphoraBlockEntity(BlockPos pos, BlockState state) {
        super(LivingAntiquityContent.VINTAGE_AMPHORA_ENTITY, pos, state);
        if (state.contains(VintageAmphoraBlock.VINTAGE_STAGE)) {
            this.vintageStage = state.get(VintageAmphoraBlock.VINTAGE_STAGE);
        }
        if (state.contains(VintageAmphoraBlock.SEALED)) {
            this.sealed = state.get(VintageAmphoraBlock.SEALED);
        }
    }

    public void fillAndSeal(World world, BlockPos pos, int initialBonusProgress) {
        this.terroirBiomeId = detectBiomeId(world, pos);
        this.agingProgress = Math.max(0, initialBonusProgress);
        this.vintageStage = 1;
        this.sealed = true;
        syncState(world, pos);
    }

    public void resetEmpty(World world, BlockPos pos) {
        this.agingProgress = 0;
        this.vintageStage = 0;
        this.sealed = false;
        syncState(world, pos);
    }

    private void syncState(World world, BlockPos pos) {
        this.markDirty();
        if (world != null) {
            BlockState current = world.getBlockState(pos);
            if (current.getBlock() instanceof VintageAmphoraBlock) {
                BlockState updated = current
                        .with(VintageAmphoraBlock.VINTAGE_STAGE, this.vintageStage)
                        .with(VintageAmphoraBlock.SEALED, this.sealed);
                if (updated != current) {
                    world.setBlockState(pos, updated, Block.NOTIFY_ALL);
                } else {
                    world.updateListeners(pos, current, current, Block.NOTIFY_LISTENERS);
                }
            }
        }
    }

    public static void serverTick(World world, BlockPos pos, BlockState state, VintageAmphoraBlockEntity be) {
        // Resource-friendly tick gate: executes strictly once every 100 ticks (5 seconds)!
        if (world.isClient || world.getTime() % 100L != 0L) {
            return;
        }
        if (!be.sealed || be.vintageStage <= 0) {
            return;
        }

        // Cool dark Roman wine cellars (light <= 7) or volcanic/Tuscan terroirs mature faster!
        int step = 1;
        if (world.getLightLevel(pos) <= 7) {
            step++;
        }
        if (be.terroirBiomeId.contains("vesuvius") || be.terroirBiomeId.contains("tuscan")) {
            step++;
        }

        be.agingProgress += step;
        int newStage = be.vintageStage;
        if (be.agingProgress >= STAGE_3_THRESHOLD) {
            newStage = 3;
        } else if (be.agingProgress >= STAGE_2_THRESHOLD) {
            newStage = 2;
        }

        if (newStage != be.vintageStage) {
            be.vintageStage = newStage;
            be.syncState(world, pos);
            if (world instanceof ServerWorld serverWorld) {
                serverWorld.playSound(null, pos, SoundEvents.BLOCK_BREWING_STAND_BREW,
                        SoundCategory.BLOCKS, 0.55f, 0.9f + newStage * 0.12f);
                serverWorld.spawnParticles(ParticleTypes.WAX_ON,
                        pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5,
                        8, 0.22, 0.18, 0.22, 0.02);
            }
        } else {
            be.markDirty();
        }
    }

    public boolean isSealed() {
        return sealed;
    }

    public int getVintageStage() {
        return vintageStage;
    }

    public int getAgingProgress() {
        return agingProgress;
    }

    public String getTerroirBiomeId() {
        return terroirBiomeId;
    }

    public int getBonusGloriaReward() {
        boolean grandTerroir = terroirBiomeId.contains("vesuvius")
                || terroirBiomeId.contains("tuscan")
                || terroirBiomeId.contains("latium");
        int terroirBonus = grandTerroir ? 5 : 0;
        return switch (vintageStage) {
            case 3 -> 30 + terroirBonus;
            case 2 -> 15 + terroirBonus;
            case 1 -> 6 + terroirBonus;
            default -> 0;
        };
    }

    public int getBottleYield() {
        return switch (vintageStage) {
            case 3 -> 3;
            case 2 -> 2;
            case 1 -> 1;
            default -> 0;
        };
    }

    public ItemStack createVintageWineStack(int count) {
        ItemStack stack = new ItemStack(ModItems.FALERNIAN_WINE, Math.max(1, count));
        String terroirTitle = formatTerroirTitle(this.terroirBiomeId);
        String terroirShort = formatTerroirShort(this.terroirBiomeId);
        String annorumGrade = formatAnnorumGrade(this.vintageStage, this.agingProgress);

        Formatting titleColor = switch (this.vintageStage) {
            case 3 -> Formatting.GOLD;
            case 2 -> Formatting.LIGHT_PURPLE;
            default -> Formatting.RED;
        };

        Text customName = Text.literal("🍷 Vinum Falernum — " + terroirShort + " (" + annorumGrade + ")")
                .setStyle(Style.EMPTY.withColor(titleColor).withItalic(false).withBold(this.vintageStage >= 3));
        stack.set(DataComponentTypes.CUSTOM_NAME, customName);

        List<Text> loreLines = List.of(
                Text.literal("🏛️ Terroir: " + terroirTitle)
                        .setStyle(Style.EMPTY.withColor(Formatting.AQUA).withItalic(false)),
                Text.literal("⏳ Reifegrad: " + annorumGrade)
                        .setStyle(Style.EMPTY.withColor(Formatting.YELLOW).withItalic(false)),
                Text.literal(this.vintageStage >= 3
                                ? "✨ Opimianischer Jahrgang — Kellersiegel der Vesta"
                                : "🏺 In versiegelter Terrakotta-Amphore gereift")
                        .setStyle(Style.EMPTY.withColor(Formatting.GRAY).withItalic(true))
        );
        stack.set(DataComponentTypes.LORE, new LoreComponent(loreLines));

        // Enhance potion potency for matured Stage 2 & Grand Cru Stage 3 vintages
        if (this.vintageStage >= 3) {
            ConsumableComponent grandCru = ConsumableComponents.drink()
                    .consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.STRENGTH, 2400, 1),
                            new StatusEffectInstance(StatusEffects.REGENERATION, 1200, 1),
                            new StatusEffectInstance(StatusEffects.ABSORPTION, 2400, 1)
                    ), 1.0f))
                    .build();
            stack.set(DataComponentTypes.CONSUMABLE, grandCru);
        } else if (this.vintageStage == 2) {
            ConsumableComponent agedCru = ConsumableComponents.drink()
                    .consumeEffect(new ApplyEffectsConsumeEffect(List.of(
                            new StatusEffectInstance(StatusEffects.STRENGTH, 1200, 1),
                            new StatusEffectInstance(StatusEffects.REGENERATION, 600, 0)
                    ), 1.0f))
                    .build();
            stack.set(DataComponentTypes.CONSUMABLE, agedCru);
        }

        return stack;
    }

    public static String detectBiomeId(World world, BlockPos pos) {
        Optional<RegistryKey<Biome>> keyOpt = world.getBiome(pos).getKey();
        return keyOpt.map(k -> k.getValue().toString()).orElse("imperium:latium_plains");
    }

    public static String formatTerroirShort(String biomeId) {
        if (biomeId == null) return "Latium";
        if (biomeId.contains("vesuvius")) return "Mons Vesuvius";
        if (biomeId.contains("tuscan")) return "Colles Tusciae";
        if (biomeId.contains("latium")) return "Ager Falernus (Latium)";
        if (biomeId.contains("aegean")) return "Litus Aegaeum";
        if (biomeId.contains("nile")) return "Mareotis & Nilus";
        if (biomeId.contains("punic") || biomeId.contains("numidian")) return "Africa Proconsularis";
        if (biomeId.contains("celtic")) return "Gallia Lugdunensis";
        if (biomeId.contains("teutoburg")) return "Vallis Mosellae";
        if (biomeId.contains("dacian")) return "Montes Daciae";
        if (biomeId.contains("parthian")) return "Persis & Parthia";
        if (biomeId.contains("rubicon")) return "Vallis Rubiconis";
        if (biomeId.contains("mare_nostrum")) return "Insulae Maris Nostri";
        if (biomeId.contains("desert") || biomeId.contains("badlands") || biomeId.contains("savanna")) return "Syria & Oriens";
        if (biomeId.contains("taiga") || biomeId.contains("snow") || biomeId.contains("frozen")) return "Raetia Alpina";
        return "Provincia Italia";
    }

    public static String formatTerroirTitle(String biomeId) {
        if (biomeId == null) return "Ager Falernus, Latium";
        if (biomeId.contains("vesuvius")) return "Mons Vesuvius (Campania Felix — Vulkanasche)";
        if (biomeId.contains("tuscan")) return "Colles Tusciae (Toskanische Zypressenhügel)";
        if (biomeId.contains("latium")) return "Ager Falernus & Latium (Herzland Roms)";
        if (biomeId.contains("aegean")) return "Litus Aegaeum (Ägäische Sonnenküste)";
        if (biomeId.contains("nile")) return "Delta Nili (Alexandrinische Oase)";
        if (biomeId.contains("punic") || biomeId.contains("numidian")) return "Africa Proconsularis (Karthagische Sonne)";
        if (biomeId.contains("celtic")) return "Gallia & Caledonia (Keltisches Hochland)";
        if (biomeId.contains("teutoburg")) return "Mosella & Silva Germanica (Spätlese)";
        if (biomeId.contains("dacian")) return "Montes Daciae (Karpatischer Berghang)";
        if (biomeId.contains("parthian")) return "Parthia (Seidenstraßen-Tafeltraube)";
        if (biomeId.contains("rubicon")) return "Aemilia & Rubicon (Triumph-Lese)";
        return formatTerroirShort(biomeId) + " (" + biomeId + ")";
    }

    public static String formatAnnorumGrade(int stage, int progress) {
        int simulatedYears = Math.max(1, progress / 2);
        return switch (stage) {
            case 3 -> toRoman(Math.max(15, simulatedYears)) + " Annorum Antiquum — Grand Cru";
            case 2 -> toRoman(Math.max(5, simulatedYears)) + " Annorum Antiquum — Vinum Vetus";
            case 1 -> toRoman(simulatedYears) + " Annorum — Mustum Recens";
            default -> "Inanis";
        };
    }

    private static String toRoman(int number) {
        int n = Math.max(1, Math.min(200, number));
        int[] values = {100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] numerals = {"C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            while (n >= values[i]) {
                sb.append(numerals[i]);
                n -= values[i];
            }
        }
        return sb.toString();
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        nbt.putString("TerroirBiome", this.terroirBiomeId);
        nbt.putInt("AgingProgress", this.agingProgress);
        nbt.putInt("VintageStage", this.vintageStage);
        nbt.putBoolean("Sealed", this.sealed);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        if (nbt.contains("TerroirBiome")) {
            this.terroirBiomeId = nbt.getString("TerroirBiome");
        }
        this.agingProgress = nbt.getInt("AgingProgress");
        this.vintageStage = nbt.getInt("VintageStage");
        this.sealed = nbt.getBoolean("Sealed");
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }
}
