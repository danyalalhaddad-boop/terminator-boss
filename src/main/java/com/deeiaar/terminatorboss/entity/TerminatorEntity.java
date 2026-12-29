package com.deeiaar.terminatorboss.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Terminator: a flying, 1000 HP boss built on the vanilla wither skeleton
 * model/animations (swing, crouch) and vanilla effects (wither on hit).
 */
public class TerminatorEntity extends Monster {

    /** Only this player may be in creative or spectator near the boss. */
    public static final String OWNER_NAME = "Deeiaar";

    private static final String DISPLAY_NAME = "The Terminator";
    private static final double MAX_HEALTH = 1000.0D;
    private static final double SCALE = 2.0D;

    private static final double TARGET_RANGE = 256.0D;     // blocks it will fly to find someone
    private static final double BAR_RANGE = 48.0D;         // boss bar shows within this
    private static final double GAMEMODE_RANGE = 40.0D;    // creative/spectator blocked within this
    private static final double MELEE_REACH = 5.0D;        // scaled model, so a bit more reach
    private static final double FLY_SPEED = 0.45D;

    private static final int ATTACK_COOLDOWN = 20;         // 1 second
    private static final int KNEEL_TICKS = 80;             // 4 seconds down on one knee
    private static final int KNEEL_MIN_DELAY = 20 * 20;    // 20 s of chasing before he tires
    private static final int KNEEL_RANDOM_DELAY = 20 * 15; // plus up to 15 s
    private static final int HIDDEN_AFTER_TICKS = 40;      // 2 s without line of sight = hiding
    private static final int SCAN_INTERVAL = 20;           // how often to re-pick a target

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.literal(DISPLAY_NAME),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.PROGRESS);
    private final Set<ServerPlayer> barViewers = new HashSet<>();

    private int age;
    private int scanTimer;
    private int attackCooldown;
    private int kneelCountdown;
    private int kneelTimer;
    private boolean kneeling;
    private int hiddenTicks;
    private boolean deathAnnounced;

    public TerminatorEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
        this.setPersistenceRequired();
        this.setCustomName(Component.literal(DISPLAY_NAME));
        this.setCustomNameVisible(true);
        this.kneelCountdown = randomKneelDelay();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FLYING_SPEED, FLY_SPEED)
                .add(Attributes.ATTACK_DAMAGE, 20.0D)
                .add(Attributes.ARMOR, 12.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 8.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, TARGET_RANGE)
                .add(Attributes.SCALE, SCALE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) {
            return; // all logic runs on the server
        }

        this.age++;

        if (this.isDeadOrDying()) {
            this.bossEvent.removeAllPlayers();
            this.barViewers.clear();
            return;
        }

        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        if (this.age % 10 == 0) {
            this.updateBossBar(level);
            this.enforceGameModeRule(level);
        }

        if (this.scanTimer-- <= 0) {
            this.scanTimer = SCAN_INTERVAL;
            this.acquireTarget(level);
        }

        LivingEntity target = this.getTarget();
        if (target != null && !target.isAlive()) {
            this.setTarget(null);
            target = null;
        }

        if (this.kneeling) {
            this.tickKneel();
            return;
        }

        if (target == null) {
            return; // hover idle until someone comes near enough to be found
        }

        // Tired: drop down on one knee for a few seconds so players can hit him.
        if (--this.kneelCountdown <= 0) {
            this.startKneel(level);
            return;
        }

        // Fly straight at the target.
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        this.getMoveControl().setWantedPosition(target.getX(), target.getY() + 1.0D, target.getZ(), 1.0D);

        // Melee with the vanilla swing animation and the wither effect.
        if (this.attackCooldown > 0) {
            this.attackCooldown--;
        } else if (this.distanceToSqr(target) <= MELEE_REACH * MELEE_REACH) {
            this.swing(InteractionHand.MAIN_HAND);
            if (this.doHurtTarget(level, target)) {
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1));
            }
            this.attackCooldown = ATTACK_COOLDOWN;
        }

        // Breaking blocks: tunnel when stuck, and tear the place apart when the target hides.
        boolean seen = this.getSensing().hasLineOfSight(target);
        this.hiddenTicks = seen ? 0 : this.hiddenTicks + 1;
        boolean hiding = this.hiddenTicks >= HIDDEN_AFTER_TICKS || target.isInWall();
        if (hiding) {
            this.breakBlocks(level, this.blockPosition(), 4);
            this.breakBlocks(level, target.blockPosition(), 2);
        } else if (this.horizontalCollision && this.age % 2 == 0) {
            this.breakBlocks(level, this.blockPosition(), 2);
        }
    }

    /** Re-picks the nearest eligible player if the current target is gone or out of range. */
    private void acquireTarget(ServerLevel level) {
        LivingEntity current = this.getTarget();
        if (current != null && isValidTarget(current) && this.distanceTo(current) <= TARGET_RANGE) {
            return;
        }
        ServerPlayer best = null;
        double bestDistSq = TARGET_RANGE * TARGET_RANGE;
        for (ServerPlayer player : level.players()) {
            if (!isValidTarget(player)) {
                continue;
            }
            double distSq = this.distanceToSqr(player);
            if (distSq <= bestDistSq) {
                best = player;
                bestDistSq = distSq;
            }
        }
        this.setTarget(best);
    }

    /** Survival and adventure players are fair game; creative and spectator players are not. */
    private static boolean isValidTarget(LivingEntity entity) {
        return entity instanceof Player player
                && player.isAlive()
                && !player.isCreative()
                && !player.isSpectator();
    }

    /** Boss bar appears only for players within BAR_RANGE, like the wither. */
    private void updateBossBar(ServerLevel level) {
        Set<ServerPlayer> nearby = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            if (player.distanceTo(this) <= BAR_RANGE) {
                nearby.add(player);
            }
        }
        for (ServerPlayer viewer : new ArrayList<>(this.barViewers)) {
            if (!nearby.contains(viewer)) {
                this.bossEvent.removePlayer(viewer);
                this.barViewers.remove(viewer);
            }
        }
        for (ServerPlayer player : nearby) {
            if (this.barViewers.add(player)) {
                this.bossEvent.addPlayer(player);
            }
        }
    }

    /** Anyone except Deeiaar who is in creative or spectator near the boss gets set to survival. */
    private void enforceGameModeRule(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceTo(this) > GAMEMODE_RANGE) {
                continue;
            }
            if (OWNER_NAME.equalsIgnoreCase(player.getName().getString())) {
                continue;
            }
            if (player.isCreative() || player.isSpectator()) {
                player.setGameMode(GameType.SURVIVAL);
                player.sendSystemMessage(Component.literal("The Terminator does not allow creative or spectator mode near him."));
            }
        }
    }

    private void startKneel(ServerLevel level) {
        this.kneeling = true;
        this.kneelTimer = KNEEL_TICKS;
        this.setNoGravity(false); // drop to the ground
        this.setPose(Pose.CROUCHING);
        for (ServerPlayer player : level.players()) {
            if (player.distanceTo(this) <= BAR_RANGE) {
                player.sendSystemMessage(Component.literal("The Terminator is down on one knee. Hit him now!"));
            }
        }
    }

    private void tickKneel() {
        Vec3 motion = this.getDeltaMovement();
        this.setDeltaMovement(0.0D, Math.min(motion.y, 0.0D), 0.0D);
        if (--this.kneelTimer <= 0) {
            this.kneeling = false;
            this.setPose(Pose.STANDING);
            this.setNoGravity(true);
            this.kneelCountdown = randomKneelDelay();
        }
    }

    /** Destroys every non-air block in a sphere around the center. Includes bedrock. */
    private void breakBlocks(ServerLevel level, BlockPos center, int radius) {
        int radiusSq = radius * radius + radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > radiusSq) {
                        continue;
                    }
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (!level.getBlockState(pos).isAir()) {
                        level.destroyBlock(pos, false, this);
                    }
                }
            }
        }
    }

    private int randomKneelDelay() {
        return KNEEL_MIN_DELAY + this.random.nextInt(KNEEL_RANDOM_DELAY);
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        // a flying boss takes no fall damage when he drops to kneel
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void die(DamageSource source) {
        if (!this.deathAnnounced && this.level() instanceof ServerLevel level) {
            this.deathAnnounced = true;
            for (ServerPlayer player : level.players()) {
                player.sendSystemMessage(Component.literal("The Terminator has been destroyed."));
            }
        }
        this.bossEvent.removeAllPlayers();
        super.die(source);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        this.bossEvent.removeAllPlayers();
        this.barViewers.clear();
        super.remove(reason);
    }
}
