package com.domainexpansion.domain;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import com.domainexpansion.entity.ShadowConstructEntity;
import com.domainexpansion.registry.ModBlocks;
import com.domainexpansion.registry.ModEntities;
import com.domainexpansion.registry.ModSounds;

import java.util.*;

public class DomainManager {
    private static final Map<UUID, ActiveDomain> ACTIVE_DOMAINS = new HashMap<>();
    private static final Random RANDOM = new Random();

    private static final String[] LAWSUITS = new String[]{
            "Unauthorized chunk excavation & diamond smuggling",
            "Unlicensed iron golem displacement in a village district",
            "Reckless flint-and-steel arson near wooden structures",
            "Possession of contraband Ender Pearls in restricted airspace",
            "Negligent creeper provocation near public pathways"
    };

    public static class ActiveDomain {
        public final UUID domainId = UUID.randomUUID();
        public final ServerWorld world;
        public final UUID ownerUuid;
        public final DomainType type;
        public final BlockPos center;
        public final int radius;
        public final int maxTicks;
        public int ageTicks = 0;

        public final List<BlockPos> orderedShell = new ArrayList<>();
        public int shellCursor = 0;
        public boolean interiorBuilt = false;

        public final Map<BlockPos, BlockState> savedTerrain = new LinkedHashMap<>();
        public final Map<BlockPos, NbtCompound> savedBlockEntities = new HashMap<>();
        public final List<UUID> summonedMobs = new ArrayList<>();

        // Deadly Sentencing courtroom state
        public final Set<UUID> defendants = new HashSet<>();
        public String victimPlea = null;
        public String judgePrediction = null;
        public boolean verdictResolved = false;

        public ActiveDomain(ServerWorld world, UUID ownerUuid, DomainType type, BlockPos center) {
            this.world = world;
            this.ownerUuid = ownerUuid;
            this.type = type;
            this.center = center;
            this.radius = type.getRadius();
            this.maxTicks = type.getDurationTicks();
        }
    }

    public static void activateDomain(ServerWorld world, ServerPlayerEntity caster, DomainType type) {
        // Offset center slightly in front of caster so the barrier begins manifesting behind them
        Vec3d look = caster.getRotationVec(1.0f).normalize();
        BlockPos center = caster.getBlockPos().add(
                (int) Math.round(look.x * 2.0),
                0,
                (int) Math.round(look.z * 2.0)
        );

        ActiveDomain domain = new ActiveDomain(world, caster.getUuid(), type, center);
        prepareShellBackToFront(domain, look);

        ACTIVE_DOMAINS.put(domain.domainId, domain);

        // Loud Japanese voice line + dramatic acoustic pulse
        world.playSound(null, center, ModSounds.RYOIKI_TENKAI, SoundCategory.PLAYERS, 3.0f, 1.0f);
        world.playSound(null, center, type.getVoiceSound(), SoundCategory.PLAYERS, 3.0f, 1.0f);
        world.playSound(null, center, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1.6f, 0.75f);

        Text broadcast = Text.literal("領域展開 · ")
                .formatted(Formatting.DARK_PURPLE, Formatting.BOLD)
                .append(Text.literal(type.getJapaneseName() + " (" + type.getEnglishName() + ")")
                        .formatted(Formatting.WHITE));

        for (ServerPlayerEntity p : world.getPlayers()) {
            if (p.squaredDistanceTo(center.getX(), center.getY(), center.getZ()) <= 64 * 64) {
                p.sendMessage(broadcast, false);
            }
        }
    }

    private static void prepareShellBackToFront(ActiveDomain domain, Vec3d look) {
        int r = domain.radius;
        double rMinSq = (r - 1.2) * (r - 1.2);
        double rMaxSq = (r + 0.35) * (r + 0.35);

        List<BlockPos> shell = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    double dSq = dx * dx + dy * dy + dz * dz;
                    if (dSq >= rMinSq && dSq <= rMaxSq) {
                        shell.add(domain.center.add(dx, dy, dz));
                    }
                }
            }
        }

        // Sort from behind caster -> around -> front closing face
        shell.sort(Comparator.comparingDouble(pos -> {
            double rx = pos.getX() - domain.center.getX();
            double ry = pos.getY() - domain.center.getY();
            double rz = pos.getZ() - domain.center.getZ();
            return (rx * look.x + rz * look.z) + (ry * 0.15);
        }));

        domain.orderedShell.addAll(shell);
    }

    private static void saveAndSetBlock(ActiveDomain domain, BlockPos pos, BlockState newState) {
        if (!domain.savedTerrain.containsKey(pos)) {
            BlockState old = domain.world.getBlockState(pos);
            domain.savedTerrain.put(pos.toImmutable(), old);
            BlockEntity be = domain.world.getBlockEntity(pos);
            if (be != null) {
                domain.savedBlockEntities.put(pos.toImmutable(), be.createNbtWithIdentifyingData(domain.world.getRegistryManager()));
                domain.world.removeBlockEntity(pos);
            }
        }
        domain.world.setBlockState(pos, newState, Block.NOTIFY_ALL);
    }

    private static void buildInteriorAndDecorations(ActiveDomain domain) {
        int r = domain.radius - 1;
        BlockState floorState = ModBlocks.DOMAIN_FLOOR.getDefaultState();
        BlockState airState = Blocks.AIR.getDefaultState();

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dy * dy + dz * dz > r * r) continue;
                    BlockPos pos = domain.center.add(dx, dy, dz);
                    if (dy == -1) {
                        saveAndSetBlock(domain, pos, floorState);
                    } else if (dy < -1) {
                        saveAndSetBlock(domain, pos, ModBlocks.DOMAIN_BARRIER.getDefaultState());
                    } else {
                        saveAndSetBlock(domain, pos, airState);
                    }
                }
            }
        }

        switch (domain.type) {
            case PERFECTION -> decoratePerfectionArena(domain);
            case DEADLY_SENTENCING -> decorateCourtroomArena(domain);
            case PLAYERS_GOODNESS -> restoreGoodnessHome(domain);
            case CHIMERA_SHADOW, PROTECTION -> {
                // Chimera Shadow Garden is intentionally raw & dark; Protection is a clean sanctuary
            }
        }

        domain.interiorBuilt = true;

        if (domain.type == DomainType.DEADLY_SENTENCING) {
            startTrialInChat(domain);
        }
    }

    private static void decoratePerfectionArena(ActiveDomain domain) {
        // Raised central altar + 4 eerie magenta/blackstone pillars
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                saveAndSetBlock(domain, domain.center.add(dx, -1, dz), Blocks.CRYING_OBSIDIAN.getDefaultState());
            }
        }
        int[][] pillarOffsets = new int[][]{{6, 6}, {6, -6}, {-6, 6}, {-6, -6}};
        for (int[] off : pillarOffsets) {
            for (int y = 0; y <= 6; y++) {
                BlockState s = (y == 6) ? Blocks.AMETHYST_BLOCK.getDefaultState() : Blocks.PURPUR_PILLAR.getDefaultState();
                saveAndSetBlock(domain, domain.center.add(off[0], y, off[1]), s);
            }
        }
    }

    private static void decorateCourtroomArena(ActiveDomain domain) {
        // Dark oak & crimson carpet courtroom aisle with raised Judge's Bench
        for (int dz = -7; dz <= 7; dz++) {
            saveAndSetBlock(domain, domain.center.add(0, -1, dz), Blocks.RED_CARPET.getDefaultState());
            saveAndSetBlock(domain, domain.center.add(0, -2, dz), Blocks.DARK_OAK_PLANKS.getDefaultState());
        }
        // Judge's podium at +Z end
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = 6; dz <= 8; dz++) {
                saveAndSetBlock(domain, domain.center.add(dx, 0, dz), Blocks.DARK_OAK_PLANKS.getDefaultState());
            }
            saveAndSetBlock(domain, domain.center.add(dx, 1, 6), Blocks.DARK_OAK_FENCE.getDefaultState());
        }
        saveAndSetBlock(domain, domain.center.add(0, 1, 6), Blocks.GOLD_BLOCK.getDefaultState());
        // Defendant stand at -Z end
        for (int dx = -2; dx <= 2; dx++) {
            saveAndSetBlock(domain, domain.center.add(dx, 0, -5), Blocks.POLISHED_DEEPSLATE_SLAB.getDefaultState());
        }
        // Courtroom lanterns
        saveAndSetBlock(domain, domain.center.add(-4, 3, 6), Blocks.SOUL_LANTERN.getDefaultState());
        saveAndSetBlock(domain, domain.center.add(4, 3, 6), Blocks.SOUL_LANTERN.getDefaultState());
        saveAndSetBlock(domain, domain.center.add(-4, 3, -5), Blocks.LANTERN.getDefaultState());
        saveAndSetBlock(domain, domain.center.add(4, 3, -5), Blocks.LANTERN.getDefaultState());
    }

    private static void restoreGoodnessHome(ActiveDomain domain) {
        GoodnessHomeState state = GoodnessHomeState.get(domain.world.getServer());
        List<GoodnessHomeState.SavedBlock> saved = state.getHome(domain.ownerUuid);
        for (GoodnessHomeState.SavedBlock sb : saved) {
            BlockPos target = domain.center.add(sb.dx(), sb.dy(), sb.dz());
            saveAndSetBlock(domain, target, sb.state());
            if (sb.blockEntityNbt() != null) {
                BlockEntity be = BlockEntity.createFromNbt(target, sb.state(), sb.blockEntityNbt(), domain.world.getRegistryManager());
                if (be != null) {
                    domain.world.addBlockEntity(be);
                }
            }
        }
    }

    private static void startTrialInChat(ActiveDomain domain) {
        String accusation = LAWSUITS[RANDOM.nextInt(LAWSUITS.length)];
        double rSq = domain.radius * domain.radius;

        for (ServerPlayerEntity player : domain.world.getPlayers()) {
            if (player.squaredDistanceTo(domain.center.getX(), domain.center.getY(), domain.center.getZ()) > rSq) {
                continue;
            }
            if (player.getUuid().equals(domain.ownerUuid)) {
                MutableText judgeMsg = Text.literal("[Deadly Sentencing] ")
                        .formatted(Formatting.GOLD, Formatting.BOLD)
                        .append(Text.literal("You are the Judge! Lawsuit: "" + accusation + "". Predict the defendant's plea: ")
                                .formatted(Formatting.WHITE))
                        .append(clickableOption("[Confess]", "/domainpredict confess", Formatting.GREEN))
                        .append(Text.literal(" "))
                        .append(clickableOption("[Decline]", "/domainpredict decline", Formatting.RED))
                        .append(Text.literal(" "))
                        .append(clickableOption("[Stay Silent]", "/domainpredict silent", Formatting.GRAY));
                player.sendMessage(judgeMsg, false);
            } else {
                domain.defendants.add(player.getUuid());
                MutableText victimMsg = Text.literal("[Deadly Sentencing] ")
                        .formatted(Formatting.RED, Formatting.BOLD)
                        .append(Text.literal("You are being sued for: "" + accusation + "". Choose your plea: ")
                                .formatted(Formatting.WHITE))
                        .append(clickableOption("[Confess]", "/domainplea confess", Formatting.GREEN))
                        .append(Text.literal(" "))
                        .append(clickableOption("[Decline]", "/domainplea decline", Formatting.RED))
                        .append(Text.literal(" "))
                        .append(clickableOption("[Stay Silent]", "/domainplea silent", Formatting.GRAY));
                player.sendMessage(victimMsg, false);
            }
        }
    }

    private static MutableText clickableOption(String label, String command, Formatting color) {
        return Text.literal(label).styled(style -> style
                .withColor(color)
                .withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)));
    }

    public static void handleDefendantPlea(ServerPlayerEntity player, String choice) {
        String norm = normalizePlea(choice);
        if (norm == null) return;
        for (ActiveDomain domain : ACTIVE_DOMAINS.values()) {
            if (domain.type == DomainType.DEADLY_SENTENCING && domain.defendants.contains(player.getUuid()) && !domain.verdictResolved) {
                domain.victimPlea = norm;
                player.sendMessage(Text.literal("You submitted plea: " + norm).formatted(Formatting.YELLOW), false);
                evaluateVerdict(domain);
                return;
            }
        }
    }

    public static void handleJudgePrediction(ServerPlayerEntity player, String choice) {
        String norm = normalizePlea(choice);
        if (norm == null) return;
        for (ActiveDomain domain : ACTIVE_DOMAINS.values()) {
            if (domain.type == DomainType.DEADLY_SENTENCING && domain.ownerUuid.equals(player.getUuid()) && !domain.verdictResolved) {
                domain.judgePrediction = norm;
                player.sendMessage(Text.literal("Judge prediction locked: " + norm).formatted(Formatting.GOLD), false);
                evaluateVerdict(domain);
                return;
            }
        }
    }

    private static String normalizePlea(String raw) {
        return switch (raw.toLowerCase()) {
            case "confess" -> "CONFESS";
            case "decline" -> "DECLINE";
            case "silent" -> "SILENT";
            default -> null;
        };
    }

    private static void evaluateVerdict(ActiveDomain domain) {
        if (domain.victimPlea == null || domain.judgePrediction == null || domain.verdictResolved) {
            return;
        }
        domain.verdictResolved = true;
        ServerPlayerEntity judge = domain.world.getServer().getPlayerManager().getPlayer(domain.ownerUuid);

        if (domain.victimPlea.equals(domain.judgePrediction)) {
            if (judge != null) {
                // 5 positive boost effects for winning the prediction
                judge.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 900, 1));
                judge.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 900, 1));
                judge.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 900, 1));
                judge.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 900, 1));
                judge.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 900, 2));
                judge.sendMessage(Text.literal("VERDICT MATCHED! Domain shattered and 5 Judgeship boosts granted!")
                        .formatted(Formatting.GOLD, Formatting.BOLD), false);
            }
            // Shatter barrier immediately on correct prediction
            domain.ageTicks = domain.maxTicks;
        } else if (judge != null) {
            judge.sendMessage(Text.literal("Prediction missed (" + domain.judgePrediction + " vs " + domain.victimPlea + ").")
                    .formatted(Formatting.GRAY), false);
        }
    }

    public static void tickWorld(ServerWorld world) {
        Iterator<Map.Entry<UUID, ActiveDomain>> it = ACTIVE_DOMAINS.entrySet().iterator();
        while (it.hasNext()) {
            ActiveDomain domain = it.next().getValue();
            if (domain.world != world) continue;

            // Phase 1: Progressive sphere shell closing from behind caster over ~35 ticks
            if (domain.shellCursor < domain.orderedShell.size()) {
                int batch = Math.max(24, domain.orderedShell.size() / 30);
                for (int i = 0; i < batch && domain.shellCursor < domain.orderedShell.size(); i++) {
                    BlockPos pos = domain.orderedShell.get(domain.shellCursor++);
                    saveAndSetBlock(domain, pos, ModBlocks.DOMAIN_BARRIER.getDefaultState());
                }
                if (domain.shellCursor >= domain.orderedShell.size() && !domain.interiorBuilt) {
                    buildInteriorAndDecorations(domain);
                }
            }

            domain.ageTicks++;
            if (domain.interiorBuilt) {
                applyDomainEffects(domain);
            }

            if (domain.ageTicks >= domain.maxTicks) {
                shatterDomain(domain);
                it.remove();
            }
        }
    }

    private static void applyDomainEffects(ActiveDomain domain) {
        double r = domain.radius;
        double rSq = r * r;
        var box = new net.minecraft.util.math.Box(
                domain.center.getX() - r - 3, domain.center.getY() - r - 3, domain.center.getZ() - r - 3,
                domain.center.getX() + r + 3, domain.center.getY() + r + 3, domain.center.getZ() + r + 3
        );
        List<Entity> nearby = domain.world.getOtherEntities(null, box);

        switch (domain.type) {
            case PERFECTION -> {
                if (domain.ageTicks % 20 == 0) {
                    for (Entity e : nearby) {
                        if (e instanceof LivingEntity living && !e.getUuid().equals(domain.ownerUuid)) {
                            if (e.squaredDistanceTo(domain.center.getX(), domain.center.getY(), domain.center.getZ()) <= rSq) {
                                // 10 distinct negative effects
                                living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
                                living.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 60, 1));
                                living.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 80, 0));
                                living.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0));
                                living.addStatusEffect(new StatusEffectInstance(StatusEffects.HUNGER, 60, 1));
                                living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 60, 1));
                                living.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60, 0));
                                living.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60, 0));
                                living.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 60, 0));
                                living.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 60, 0));
                                // Safety clamp: never drop below 5 hearts (10.0f)
                                if (living.getHealth() < 10.0f) {
                                    living.setHealth(10.0f);
                                }
                            }
                        }
                    }
                }
            }
            case CHIMERA_SHADOW -> {
                if (domain.ageTicks % 20 == 0) {
                    for (Entity e : nearby) {
                        if (e instanceof LivingEntity living
                                && !(e instanceof ShadowConstructEntity)
                                && !e.getUuid().equals(domain.ownerUuid)) {
                            if (e.squaredDistanceTo(domain.center.getX(), domain.center.getY(), domain.center.getZ()) <= rSq) {
                                living.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 80, 0));
                            }
                        }
                    }
                }
                // Continuously summon black-textured hostile Shadow Construct mobs
                if (domain.ageTicks % 60 == 0) {
                    long aliveCount = domain.summonedMobs.stream()
                            .map(id -> domain.world.getEntity(id))
                            .filter(ent -> ent != null && ent.isAlive())
                            .count();
                    if (aliveCount < 10) {
                        double angle = RANDOM.nextDouble() * Math.PI * 2.0;
                        double dist = 4.0 + RANDOM.nextDouble() * Math.max(2.0, r - 6.0);
                        double sx = domain.center.getX() + 0.5 + Math.cos(angle) * dist;
                        double sz = domain.center.getZ() + 0.5 + Math.sin(angle) * dist;
                        ShadowConstructEntity mob = ModEntities.SHADOW_CONSTRUCT.create(domain.world);
                        if (mob != null) {
                            mob.refreshPositionAndAngles(sx, domain.center.getY(), sz, RANDOM.nextFloat() * 360f, 0f);
                            mob.setOwnerUuid(domain.ownerUuid);
                            domain.world.spawnEntity(mob);
                            domain.summonedMobs.add(mob.getUuid());
                            domain.world.spawnParticles(ParticleTypes.LARGE_SMOKE, sx, domain.center.getY() + 1.0, sz, 12, 0.4, 0.6, 0.4, 0.02);
                        }
                    }
                }
            }
            case PROTECTION -> {
                // Push everyone except the activator away from the sanctuary
                for (Entity e : nearby) {
                    if (e.getUuid().equals(domain.ownerUuid)) continue;
                    double dx = e.getX() - (domain.center.getX() + 0.5);
                    double dz = e.getZ() - (domain.center.getZ() + 0.5);
                    double distSq = dx * dx + dz * dz;
                    if (distSq <= (r + 2.5) * (r + 2.5)) {
                        double dist = Math.max(0.1, Math.sqrt(distSq));
                        e.setVelocity((dx / dist) * 0.9, 0.35, (dz / dist) * 0.9);
                        e.velocityModified = true;
                    }
                }
            }
            case PLAYERS_GOODNESS -> {
                if (domain.ageTicks % 40 == 0) {
                    for (Entity e : nearby) {
                        if (e instanceof PlayerEntity p) {
                            if (e.squaredDistanceTo(domain.center.getX(), domain.center.getY(), domain.center.getZ()) <= rSq) {
                                p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 80, 0));
                                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SATURATION, 80, 0));
                                p.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 80, 0));
                                p.addStatusEffect(new StatusEffectInstance(StatusEffects.LUCK, 80, 0));
                            }
                        }
                    }
                }
            }
            case DEADLY_SENTENCING -> {
                // Courtroom ambiance particles
                if (domain.ageTicks % 10 == 0) {
                    domain.world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME,
                            domain.center.getX() + 0.5, domain.center.getY() + 2.2, domain.center.getZ() + 6.5,
                            2, 0.3, 0.2, 0.3, 0.01);
                }
            }
        }
    }

    public static void shatterDomain(ActiveDomain domain) {
        // Save Player's Goodness interior blocks & inventories before restoring terrain
        if (domain.type == DomainType.PLAYERS_GOODNESS && domain.interiorBuilt) {
            GoodnessHomeState.get(domain.world.getServer())
                    .saveHome(domain.world, domain.ownerUuid, domain.center, domain.radius);
        }

        // Despawn Chimera Shadow Garden mobs immediately
        for (UUID mobId : domain.summonedMobs) {
            Entity mob = domain.world.getEntity(mobId);
            if (mob != null && mob.isAlive()) {
                domain.world.spawnParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + 1.0, mob.getZ(), 16, 0.3, 0.5, 0.3, 0.03);
                mob.discard();
            }
        }

        // Loud glass shattering sound & particle shards
        domain.world.playSound(null, domain.center, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.BLOCKS, 3.0f, 0.8f);
        domain.world.playSound(null, domain.center, ModSounds.DOMAIN_SHATTER, SoundCategory.BLOCKS, 2.5f, 1.0f);

        BlockStateParticleEffect shatterFx = new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.GLASS.getDefaultState());
        for (int i = 0; i < domain.orderedShell.size(); i += 12) {
            BlockPos p = domain.orderedShell.get(i);
            domain.world.spawnParticles(shatterFx, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.1);
        }

        // Restore original terrain as if nothing happened
        for (Map.Entry<BlockPos, BlockState> entry : domain.savedTerrain.entrySet()) {
            BlockPos pos = entry.getKey();
            BlockState oldState = entry.getValue();
            domain.world.setBlockState(pos, oldState, Block.NOTIFY_ALL);
            NbtCompound beNbt = domain.savedBlockEntities.get(pos);
            if (beNbt != null) {
                BlockEntity be = BlockEntity.createFromNbt(pos, oldState, beNbt, domain.world.getRegistryManager());
                if (be != null) {
                    domain.world.addBlockEntity(be);
                }
            }
        }
    }

    public static void restoreAllOnShutdown(MinecraftServer server) {
        for (ActiveDomain domain : new ArrayList<>(ACTIVE_DOMAINS.values())) {
            shatterDomain(domain);
        }
        ACTIVE_DOMAINS.clear();
    }

    public static boolean isPerfectionProtectedVictim(LivingEntity entity) {
        for (ActiveDomain domain : ACTIVE_DOMAINS.values()) {
            if (domain.type == DomainType.PERFECTION
                    && domain.world == entity.getWorld()
                    && !entity.getUuid().equals(domain.ownerUuid)) {
                double rSq = domain.radius * domain.radius;
                if (entity.squaredDistanceTo(domain.center.getX(), domain.center.getY(), domain.center.getZ()) <= rSq) {
                    return true;
                }
            }
        }
        return false;
    }
}
