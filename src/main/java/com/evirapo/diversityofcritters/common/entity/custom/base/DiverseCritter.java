package com.evirapo.diversityofcritters.common.entity.custom.base;

import com.evirapo.diversityofcritters.client.menu.DOCStatsMenu;
import com.evirapo.diversityofcritters.common.config.DOCServerConfig;
import com.evirapo.diversityofcritters.common.entity.ai.SeekComfortGoal;
import com.evirapo.diversityofcritters.common.damage.DOCDamageTypes;
import com.evirapo.diversityofcritters.common.gamerule.DOCGameRules;
import com.evirapo.diversityofcritters.common.entity.util.CritterDietConfig;
import com.evirapo.diversityofcritters.common.entity.util.Sedation;
import com.evirapo.diversityofcritters.common.entity.util.ThreatSensor;
import com.evirapo.diversityofcritters.common.humidity.HumiditySystem;
import com.evirapo.diversityofcritters.common.humidity.HumidityTier;
import com.evirapo.diversityofcritters.common.temperature.TemperatureSystem;
import com.evirapo.diversityofcritters.common.temperature.TemperatureTier;
import com.evirapo.diversityofcritters.common.item.DOCItems;
import com.evirapo.diversityofcritters.common.entity.ai.mantle.MantleController;
import com.evirapo.diversityofcritters.common.locomotion.FootSupport;
import com.evirapo.diversityofcritters.common.locomotion.ILocomotionSubject;
import com.evirapo.diversityofcritters.common.locomotion.MantleState;
import com.evirapo.diversityofcritters.common.spawn.PopulationEvent;
import com.evirapo.diversityofcritters.common.spawn.PopulationMath;
import com.evirapo.diversityofcritters.common.spawn.WildDeathRules;
import com.evirapo.diversityofcritters.common.spawn.WildPopulation;
import com.evirapo.diversityofcritters.network.DOCNetworkHandler;
import com.evirapo.diversityofcritters.network.OpenStatsScreenPacket;
import net.darkblade.deluxelib.anim.AnimSource;
import net.darkblade.deluxelib.anim.Animatable;
import net.darkblade.deluxelib.anim.Loop;
import net.darkblade.deluxelib.anim.StandardAnimation;
import net.darkblade.deluxelib.anim.MobAnimator;
import net.darkblade.deluxelib.entity.MovementHysteresis;
import net.darkblade.deluxelib.entity.ai.goal.AnimationLockGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Arrays;
import java.util.function.Supplier;

public abstract class DiverseCritter extends TamableAnimal
        implements ContainerListener, IAnimatedAttacker, Animatable<DiverseCritter>, ILocomotionSubject {

    public enum SleepState {
        AWAKE(0), PREPARING(1), SLEEPING(2), AWAKENING(3);
        private final int id;
        SleepState(int id) { this.id = id; }
        public int getId() { return id; }
        public static SleepState byId(int id) {
            return Arrays.stream(values()).filter(s -> s.id == id).findFirst().orElse(AWAKE);
        }
    }

    public enum IdleVariant { NONE, STRETCH, SNIFF_LEFT, SNIFF_RIGHT, SIT, STAND_UP }

    private static final EntityDataAccessor<Boolean> IS_MOVING = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_MALE = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_FLAGS_ID = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> IS_JUVENILE = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_PREGNANT = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CAN_BREED = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> HUNGER = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> THIRST = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ENRICHMENT = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HYGIENE = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> DRINKING = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<BlockPos>> DRINK_POS = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Boolean> CLEANING = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ATTACKING = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> SLEEP_STATE_ID = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Boolean> DIURNAL = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BOOLEAN);

    protected static final EntityDataAccessor<Boolean> WANDERING = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_CRYING = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> IDLE_VARIANT = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> IS_ALERT = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_FLEEING = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> TEMP_TIER = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TEMP_COMFORT = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HUMIDITY_TIER = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HUMIDITY_COMFORT = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> RULES_OFF = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BYTE);

    private static final EntityDataAccessor<Optional<BlockPos>> MANTLE_LIP = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Byte> MANTLE_FACING = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> MANTLE_START = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> MANTLE_START_Y = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> MANTLE_LIP_Y = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> MANTLE_TIME_SCALE = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> MANTLE_FROM_CLIMB = SynchedEntityData.defineId(DiverseCritter.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    protected MantleController mantle;

    @Nullable
    protected FootSupport feet;

    public static final float WALK_STEP = 0.6F;
    private static final double UNDER_LEDGE = 1.0 / 64.0;

    @Override
    public float getStepHeight() {
        final float step = super.getStepHeight();
        if (this.mantle == null || this.isNewborn() || step < this.mantle.profile().minMantleHeight
                || !this.onGround()) {
            return step;
        }
        final Vec3 motion = this.getDeltaMovement();
        if (motion.x * motion.x + motion.z * motion.z < 1.0e-8
                || this.level().noCollision(this, this.getBoundingBox().move(motion.x, 0.0D, motion.z))) {
            return step;
        }
        final double ledge = this.mantle.ledgeInTheWay(motion.x, motion.z);
        return ledge <= step ? (float) Math.max(ledge - UNDER_LEDGE, 0.0) : step;
    }

    int prevHunger;
    int prevThirst;

    public int idleVariantCooldown = 0;
    public boolean isBeingCleaned = false;

    private double hungerLossAccum = 0.0;
    private double thirstLossAccum = 0.0;
    private double enrichmentLossAccum = 0.0;
    private double hygieneLossAccum = 0.0;
    public int attackAnimationTimeout = 0;

    public static final int TICKS_PER_DAY = 24000;
    public static final int TOTAL_GROWTH_TIME = 8 * TICKS_PER_DAY;
    public static final int JUVENILE_AGE_THRESHOLD = -4 * TICKS_PER_DAY;

    public int pregnancyTimer = 0;
    public int breedCooldown = 0;
    public static final int PREGNANCY_TIME_TICKS = 48000;

    private static final int HEAL_INTERVAL_TICKS = 1200;

    private static final int CRY_HUNGER = 3000;

    public static final double CAREGIVER_RANGE = 32.0D;

    public static final int ORPHAN_TIMEOUT_TICKS = 1200;

    private static final int CAREGIVER_CHECK_INTERVAL = 20;

    private @Nullable UUID caregiverUUID;

    private int lastCaregiverSeenTick;

    // -----------------------------------------------------------------------
    // ANIMACIONES (DeluxeLib)
    // -----------------------------------------------------------------------
    private final MobAnimator<DiverseCritter> animator = new MobAnimator<>(this);
    private final MovementHysteresis movingHysteresis = new MovementHysteresis();

    private final ThreatSensor threatSensor = new ThreatSensor(this);

    public ThreatSensor sensor() { return this.threatSensor; }

    private final Sedation sedation = new Sedation();

    public boolean isSedated() { return this.sedation.isSedated(); }

    public Sedation.DoseResult tryTranquilize() { return this.sedation.dose(); }

    public int tranquilizerCooldownTicks() { return this.sedation.cooldownTicks(); }

    @Override
    public @javax.annotation.Nonnull MobAnimator<DiverseCritter> animator() {
        return this.animator;
    }

    @Override
    public void registerAnimations() {
    }

    protected static final int P_GLIDE = 0;
    protected static final int P_CLIMB = 1;
    protected static final int P_SWIM = 2;
    protected static final int P_SLEEP = 3;
    protected static final int P_ATTACK = 4;
    protected static final int P_ALERT = 4;
    protected static final int P_ORDERED_SIT = 5;
    protected static final int P_ACTIVITY = 6;
    protected static final int P_IDLE_VARIANT = 7;
    protected static final int P_WALK = 8;
    protected static final int P_IDLE = 9;

    protected final StandardAnimation registerChain(String name,
                                                    Supplier<Object> enter, float enterSecs,
                                                    Supplier<Object> loop, float loopSecs,
                                                    Supplier<Object> exit, float exitSecs, int priority) {
        return this.registerChain(name, enter, enterSecs, loop, loopSecs, exit, exitSecs, priority, LAYER_ADULT);
    }

    protected static final int LAYER_ADULT = 0;
    protected static final int LAYER_BABY = 1;

    protected final StandardAnimation registerChain(String name,
                                                    Supplier<Object> enter, float enterSecs,
                                                    Supplier<Object> loop, float loopSecs,
                                                    Supplier<Object> exit, float exitSecs,
                                                    int priority, int layer) {
        StandardAnimation e = new StandardAnimation(name + "_enter",
                new AnimSource(enter), Loop.PLAY_ONCE, layer, priority, enterSecs);
        StandardAnimation l = new StandardAnimation(name + "_loop",
                new AnimSource(loop), Loop.REPEATING, layer, priority, loopSecs);
        StandardAnimation x = new StandardAnimation(name + "_exit",
                new AnimSource(exit), Loop.PLAY_ONCE, layer, priority, exitSecs);

        e.blendInMs(150).blendOutMs(120).setNextAnimation(name + "_loop");
        l.blendInMs(120).blendOutMs(150);
        x.blendInMs(120).blendOutMs(200).locksMovement();

        this.animator().register(e, l, x);
        return l;
    }

    protected final StandardAnimation registerSingle(String name, Supplier<Object> clip,
                                                     float seconds, Loop loop, int priority) {
        return this.registerSingle(name, clip, seconds, loop, priority, LAYER_ADULT);
    }

    protected final StandardAnimation registerSingle(String name, Supplier<Object> clip,
                                                     float seconds, Loop loop, int priority, int layer) {
        StandardAnimation a = new StandardAnimation(name + "_loop",
                new AnimSource(clip), loop, layer, priority, seconds);
        a.blendInMs(150).blendOutMs(200);
        this.animator().register(a);
        return a;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(0, new AnimationLockGoal(this));
        this.goalSelector.addGoal(5, new SeekComfortGoal(this, 1.1D));
    }

    public boolean isMoving() {
        return this.entityData.get(IS_MOVING);
    }

    public boolean isPerformingActivity() {
        return this.IsDrinking()
                || this.isCleaning()
                || this.isOrderedToSit()
                || this.isIdleLocked()
                || this.isDoingSpecialActivity()
                || this.animator().isMovementLocked();
    }

    protected DiverseCritter(EntityType<? extends TamableAnimal> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
        this.createInventory();
        this.lookControl = new CritterLookControl();
        this.moveControl = new DiverseCritter.CritterMoveControl();
        this.setPathfindingMalus(BlockPathTypes.WATER_BORDER, 0.0F);
    }

    public int maxHunger(){ return 100; }
    public int maxThirst(){ return 100; }
    public int maxEnrichment(){ return 100; }
    public int maxHygiene() { return 100; }

    protected double getHungerLossPerSecond() { return 10.0; }
    protected double getThirstLossPerSecond() { return 20.0; }
    protected double getEnrichmentLossPerSecond() { return 10.0; }
    protected double getHygieneLossPerSecond() { return 5.0; }

    public int getPreparingSleepDuration() { return 40; }
    public int getAwakeningDuration() { return 40; }
    protected boolean getDefaultDiurnal() { return true; }

    public boolean isOrderedSitPlaying() {
        return this.animator().isPlaying("ordered_sit_enter")
                || this.animator().isPlaying("ordered_sit_loop")
                || this.animator().isPlaying("ordered_sit_exit");
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(IS_MOVING, false);
        this.entityData.define(IS_MALE, true);
        this.entityData.define(HUNGER, maxHunger());
        this.entityData.define(THIRST, maxThirst());
        this.entityData.define(ENRICHMENT, maxEnrichment());
        this.entityData.define(HYGIENE, maxHygiene());
        this.entityData.define(DRINKING, false);
        this.entityData.define(CLEANING, false);
        this.entityData.define(ATTACKING, false);
        this.entityData.define(DRINK_POS, Optional.empty());
        this.entityData.define(DATA_FLAGS_ID, (byte)0);
        this.entityData.define(SLEEP_STATE_ID, SleepState.AWAKE.getId());
        this.entityData.define(DIURNAL, getDefaultDiurnal());
        this.entityData.define(WANDERING, false);
        this.entityData.define(IS_JUVENILE, false);
        this.entityData.define(IS_CRYING, false);
        this.entityData.define(IS_PREGNANT, false);
        this.entityData.define(CAN_BREED, true);
        this.entityData.define(IDLE_VARIANT, (byte) 0);
        this.entityData.define(IS_ALERT, false);
        this.entityData.define(IS_FLEEING, false);
        this.entityData.define(TEMP_TIER, TemperatureTier.MODERATE.ordinal());
        this.entityData.define(TEMP_COMFORT, 100);
        this.entityData.define(HUMIDITY_TIER, HumidityTier.MODERATE.ordinal());
        this.entityData.define(HUMIDITY_COMFORT, 100);
        this.entityData.define(RULES_OFF, (byte) 0);
        this.entityData.define(MANTLE_LIP, Optional.empty());
        this.entityData.define(MANTLE_FACING, (byte) Direction.SOUTH.get2DDataValue());
        this.entityData.define(MANTLE_START, 0);
        this.entityData.define(MANTLE_START_Y, 0.0F);
        this.entityData.define(MANTLE_LIP_Y, 0.0F);
        this.entityData.define(MANTLE_TIME_SCALE, 1.0F);
        this.entityData.define(MANTLE_FROM_CLIMB, false);
    }

    // -----------------------------------------------------------------------
    // MANTLE
    // -----------------------------------------------------------------------

    public float growthScale() {
        return 1.0F;
    }

    @Nullable
    public MantleController mantle() {
        return this.mantle;
    }

    public boolean isMantling() {
        return this.entityData.get(MANTLE_LIP).isPresent();
    }

    public void setMantleData(BlockPos lip, Direction facing, int startTick, float startY, float lipY, float timeScale,
                              boolean fromClimb) {
        this.entityData.set(MANTLE_FACING, (byte) facing.get2DDataValue());
        this.entityData.set(MANTLE_START, startTick);
        this.entityData.set(MANTLE_START_Y, startY);
        this.entityData.set(MANTLE_LIP_Y, lipY);
        this.entityData.set(MANTLE_TIME_SCALE, timeScale);
        this.entityData.set(MANTLE_FROM_CLIMB, fromClimb);
        this.entityData.set(MANTLE_LIP, Optional.of(lip));
    }

    public void clearMantleData() {
        this.entityData.set(MANTLE_LIP, Optional.empty());
    }

    @Override
    public boolean readMantle(MantleState out) {
        final Optional<BlockPos> lip = this.entityData.get(MANTLE_LIP);
        if (lip.isEmpty()) {
            return false;
        }
        final long now = this.level().getGameTime();
        final long startTick = now - ((int) now - this.entityData.get(MANTLE_START));
        final BlockPos pos = lip.get();
        out.set(pos.getX(), pos.getY(), pos.getZ(), this.entityData.get(MANTLE_LIP_Y),
                Direction.from2DDataValue(this.entityData.get(MANTLE_FACING)),
                this.entityData.get(MANTLE_START_Y), startTick);
        out.timeScale = this.entityData.get(MANTLE_TIME_SCALE);
        out.fromClimb = this.entityData.get(MANTLE_FROM_CLIMB);
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);
        if (this.mantle != null && this.mantle.holdsGravity()) {
            pCompound.remove("NoGravity");
        }
        pCompound.putBoolean("IsMale", this.getIsMale());
        pCompound.putInt("Hunger", this.getHunger());
        pCompound.putInt("Thirst", this.getThirst());
        pCompound.putInt("Enrichment", this.getEnrichment());
        pCompound.putInt("Hygiene", this.getHygiene());
        pCompound.putBoolean("Cleaning", this.isCleaning());
        if (this.caregiverUUID != null) {
            pCompound.putUUID("Caregiver", this.caregiverUUID);
        }
        pCompound.putInt("SleepState", this.getSleepState().getId());
        pCompound.putBoolean("Diurnal", this.isDiurnal());
        pCompound.putBoolean("Wandering", this.isWandering());
        pCompound.putInt("DiverseAge", this.getAge());
        pCompound.putBoolean("IsPregnant", this.isPregnant());
        pCompound.putBoolean("CanBreed", this.canBreed());
        pCompound.putInt("PregnancyTimer", this.pregnancyTimer);
        pCompound.putInt("BreedCooldown", this.breedCooldown);
        pCompound.putInt("TempComfort", this.getTemperatureComfort());
        pCompound.putInt("HumidityComfort", this.getHumidityComfort());
        pCompound.putBoolean("DOCWasReleased", this.wasReleased);
        pCompound.putBoolean("DOCInWild", this.inWild);
        if (this.sireOwner != null) {
            pCompound.putUUID("DOCSireOwner", this.sireOwner);
        }
        pCompound.putInt("TranqDrowsy", this.sedation.drowsyTicks());
        pCompound.putInt("TranqSedated", this.sedation.sedatedTicks());
        pCompound.putInt("TranqCooldown", this.sedation.cooldownTicks());
    }

    private Integer loadedNbtAge = null;

    private boolean wasReleased = false;

    public boolean wasReleased() {
        return this.wasReleased;
    }

    public void setWasReleased(boolean wasReleased) {
        this.wasReleased = wasReleased;
    }

    private boolean inWild = false;

    public boolean isInWild() {
        return this.inWild;
    }

    public void setInWild(boolean inWild) {
        this.inWild = inWild;
    }

    @Nullable
    private UUID sireOwner;

    public void setSireOwner(@Nullable UUID sireOwner) {
        this.sireOwner = sireOwner;
    }

    public int wildScaledCooldown(int ticks) {
        if (this.isTame()) return ticks;
        return PopulationMath.scaledCooldown(ticks, DOCServerConfig.population().wildBreedingRate());
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        if (!DOCServerConfig.releasedCanDespawn()) return false;
        return this.wasReleased && !this.isTame();
    }

    @Override
    public void readAdditionalSaveData(CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);
        this.wasReleased = pCompound.getBoolean("DOCWasReleased");
        if (pCompound.contains("DOCInWild")) {
            this.inWild = pCompound.getBoolean("DOCInWild");
        } else if (pCompound.contains("DiverseAge")) {
            this.inWild = !this.isTame();
        }
        this.sireOwner = pCompound.hasUUID("DOCSireOwner") ? pCompound.getUUID("DOCSireOwner") : null;
        if (pCompound.contains("DiverseAge")) {
            this.loadedNbtAge = pCompound.getInt("DiverseAge");
            if (this.loadedNbtAge != null) {
                this.setAge(this.loadedNbtAge);
            }
        }
        this.updateJuvenileState(this.getAge());
        if (pCompound.contains("IsMale")) this.setIsMale(pCompound.getBoolean("IsMale"));
        if (pCompound.contains("Hunger")) this.setHunger(pCompound.getInt("Hunger"));
        if (pCompound.contains("Thirst")) this.setThirst(pCompound.getInt("Thirst"));
        if (pCompound.contains("Enrichment")) this.setEnrichment(pCompound.getInt("Enrichment"));
        if (pCompound.contains("Hygiene")) {
            this.setHygiene(pCompound.getInt("Hygiene"));
        }
        this.setCleaning(pCompound.getBoolean("Cleaning"));
        if (pCompound.contains("SleepState")) {
            this.setSleepState(SleepState.byId(pCompound.getInt("SleepState")));
        }
        if (pCompound.contains("Diurnal")) {
            this.setDiurnal(pCompound.getBoolean("Diurnal"));
        }
        this.setWandering(pCompound.getBoolean("Wandering"));

        if (pCompound.contains("IsPregnant")) this.setPregnant(pCompound.getBoolean("IsPregnant"));
        if (pCompound.contains("CanBreed")) this.setCanBreed(pCompound.getBoolean("CanBreed"));
        if (pCompound.contains("PregnancyTimer")) this.pregnancyTimer = pCompound.getInt("PregnancyTimer");
        if (pCompound.contains("BreedCooldown")) this.breedCooldown = pCompound.getInt("BreedCooldown");
        if (pCompound.contains("TempComfort")) this.setTemperatureComfort(pCompound.getInt("TempComfort"));
        if (pCompound.contains("HumidityComfort")) this.setHumidityComfort(pCompound.getInt("HumidityComfort"));
        this.sedation.restore(pCompound.getInt("TranqDrowsy"), pCompound.getInt("TranqSedated"),
                pCompound.getInt("TranqCooldown"));

        this.lastCaregiverSeenTick = this.tickCount;
        this.caregiverUUID = pCompound.hasUUID("Caregiver") ? pCompound.getUUID("Caregiver") : null;
    }

    public Boolean getIsMale() { return this.entityData.get(IS_MALE); }
    public void setIsMale(Boolean isMale) { this.entityData.set(IS_MALE, isMale); }

    public boolean isPregnant() { return this.entityData.get(IS_PREGNANT); }
    public void setPregnant(boolean pregnant) { this.entityData.set(IS_PREGNANT, pregnant); }
    public boolean canBreed() { return this.entityData.get(CAN_BREED); }
    public void setCanBreed(boolean canBreed) { this.entityData.set(CAN_BREED, canBreed); }

    public int getHungerPercentage() { return (100 * this.getHunger())/this.maxHunger(); }
    public int getThirstPercentage() { return (100 * this.getThirst())/this.maxThirst(); }
    public int getEnrichmentPercentage() {return (100 * this.getEnrichment()) / this.maxEnrichment();}
    public int getHygienePercentage() {return (100 * this.getHygiene()) / this.maxHygiene();}

    public int getHunger() { return this.entityData.get(HUNGER); }
    public void setHunger(int hunger) { this.entityData.set(HUNGER, Math.max(0, Math.min(maxHunger(), hunger))); }
    public int getThirst() { return this.entityData.get(THIRST); }
    public void setThirst(int thirst) { this.entityData.set(THIRST, Math.max(0, Math.min(maxThirst(), thirst))); }
    public int getEnrichment() {return this.entityData.get(ENRICHMENT);}
    public void setEnrichment(int enrichment) { this.entityData.set(ENRICHMENT, Math.max(0, Math.min(maxEnrichment(), enrichment))); }
    public int getHygiene() { return this.entityData.get(HYGIENE); }
    public void setHygiene(int hygiene) { this.entityData.set(HYGIENE, Math.max(0, Math.min(maxHygiene(), hygiene))); }

    public boolean isCleaning() { return this.entityData.get(CLEANING); }
    public void setCleaning(boolean value) { this.entityData.set(CLEANING, value); }
    public boolean hasLowHygiene() { return this.getHygienePercentage() < 50; }

    public Boolean IsDrinking() { return this.entityData.get(DRINKING); }
    public void setIsDrinking(Boolean isDrinking) { this.entityData.set(DRINKING, isDrinking); }

    public BlockPos getDrinkPos() { return this.entityData.get(DRINK_POS).orElse(null); }
    public void setDrinkPos(BlockPos washingPos) { this.entityData.set(DRINK_POS, Optional.ofNullable(washingPos)); }

    public boolean isWandering() { return this.entityData.get(WANDERING); }
    public void setWandering(boolean value) { this.entityData.set(WANDERING, value); }
    public boolean isFollowing() { return !this.isNewborn() && !this.isOrderedToSit() && !this.isWandering(); }

    @Override public boolean isAttacking() { return this.entityData.get(ATTACKING); }
    @Override public void setAttacking(boolean attacking) { this.entityData.set(ATTACKING, attacking); }
    @Override public int attackAnimationTimeout() { return this.attackAnimationTimeout; }
    @Override public void setAttackAnimationTimeout(int timeout) { this.attackAnimationTimeout = timeout; }

    public boolean isJuvenile() {return this.entityData.get(IS_JUVENILE);}
    public boolean isNewborn() {return this.isBaby() && !isJuvenile();}
    protected boolean needsNursing() { return this.isNewborn() && (this.getHunger() < CRY_HUNGER || this.isThirsty()); }

    public boolean isCrying() { return this.entityData.get(IS_CRYING); }
    public void setCrying(boolean val) { this.entityData.set(IS_CRYING, val); }

    public SleepState getSleepState() { return SleepState.byId(this.entityData.get(SLEEP_STATE_ID)); }
    public void setSleepState(SleepState state) { this.entityData.set(SLEEP_STATE_ID, state.getId()); }

    public boolean isSleeping() { return getSleepState() == SleepState.SLEEPING; }
    public boolean isPreparingSleep() { return getSleepState() == SleepState.PREPARING; }
    public boolean isAwakeing() { return getSleepState() == SleepState.AWAKENING; }

    public boolean isDiurnal() { return this.entityData.get(DIURNAL); }
    public void setDiurnal(boolean value) { this.entityData.set(DIURNAL, value); }

    public void setDiurnalByPlayer(boolean value) {
        this.setDiurnal(value);
        this.scheduleChanged = true;
    }

    public boolean consumeScheduleChanged() {
        boolean changed = this.scheduleChanged;
        this.scheduleChanged = false;
        return changed;
    }

    private boolean scheduleChanged;

    public void clearStates() { this.setSleepState(SleepState.AWAKE); this.setCleaning(false); }

    private static byte toIdleByte(IdleVariant v) {
        return switch (v) {
            case NONE -> 0; case STRETCH -> 1; case SNIFF_LEFT -> 2;
            case SNIFF_RIGHT -> 3; case SIT -> 4; case STAND_UP -> 5;
        };
    }
    private static IdleVariant idleFromByte(byte b) {
        return switch (b) {
            case 1 -> IdleVariant.STRETCH; case 2 -> IdleVariant.SNIFF_LEFT;
            case 3 -> IdleVariant.SNIFF_RIGHT; case 4 -> IdleVariant.SIT; case 5 -> IdleVariant.STAND_UP;
            default -> IdleVariant.NONE;
        };
    }
    public void setIdleVariant(IdleVariant v) { this.entityData.set(IDLE_VARIANT, toIdleByte(v)); }
    public IdleVariant getIdleVariant() { return idleFromByte(this.entityData.get(IDLE_VARIANT)); }
    public boolean isIdleLocked() { return getIdleVariant() != IdleVariant.NONE; }

    public boolean isDoingSpecialActivity() { return false; }

    // -----------------------------------------------------------------------
    // GAMERULES
    // -----------------------------------------------------------------------
    private static final byte NEEDS_OFF = 1;
    private static final byte CLIMATE_OFF = 2;

    public boolean needsEnabled() { return (this.entityData.get(RULES_OFF) & NEEDS_OFF) == 0; }

    public boolean climateEnabled() { return (this.entityData.get(RULES_OFF) & CLIMATE_OFF) == 0; }

    private void syncGameRules() {
        GameRules rules = this.level().getGameRules();
        byte off = 0;
        if (!rules.getBoolean(DOCGameRules.CRITTER_NEEDS)) off |= NEEDS_OFF;
        if (!rules.getBoolean(DOCGameRules.CRITTER_CLIMATE)) off |= CLIMATE_OFF;
        if (off != this.entityData.get(RULES_OFF)) this.entityData.set(RULES_OFF, off);
    }

    private static final int TEMP_CHECK_INTERVAL = 40;
    private static final int TEMP_DANGER_DAMAGE_INTERVAL = 600;
    private static final float TEMP_DANGER_DAMAGE = 2.0F;
    private static final int TEMP_COMFORT_GAIN_PER_SECOND = 4;
    private static final int TEMP_STRESS_LOSS_PER_SECOND = 2;
    private static final int TEMP_DANGER_LOSS_PER_SECOND = 4;

    public TemperatureTier comfortTierMin() { return TemperatureTier.COOL; }
    public TemperatureTier comfortTierMax() { return TemperatureTier.WARM; }

    public TemperatureTier getTemperatureTier() { return TemperatureTier.byId(this.entityData.get(TEMP_TIER)); }

    public int getTemperatureZone() {
        if (!this.climateEnabled()) return 0;
        return getTemperatureTier().distanceOutside(comfortTierMin(), comfortTierMax());
    }

    public boolean isTemperatureComfortable() { return getTemperatureZone() == 0; }

    public int getTemperatureComfort() { return this.entityData.get(TEMP_COMFORT); }
    public void setTemperatureComfort(int value) {
        this.entityData.set(TEMP_COMFORT, Math.max(0, Math.min(100, value)));
    }

    private double getTemperatureLossMultiplier() {
        int zone = getTemperatureZone();
        if (zone >= 2) return 2.0;
        if (zone == 1) return 1.5;
        return 1.0;
    }

    private void tickTemperature() {
        if (!this.climateEnabled()) {
            setTemperatureComfort(100);
            return;
        }

        if (this.tickCount % TEMP_CHECK_INTERVAL == 0) {
            TemperatureTier tier = TemperatureSystem.getEffectiveTier(this.level(), this.blockPosition());
            this.entityData.set(TEMP_TIER, tier.ordinal());
        }

        if (this.tickCount % 20 == 0) {
            int zone = getTemperatureZone();
            int delta = zone == 0 ? TEMP_COMFORT_GAIN_PER_SECOND
                    : (zone == 1 ? -TEMP_STRESS_LOSS_PER_SECOND : -TEMP_DANGER_LOSS_PER_SECOND);
            setTemperatureComfort(getTemperatureComfort() + delta);
        }

        if (getTemperatureZone() >= 2 && this.tickCount % TEMP_DANGER_DAMAGE_INTERVAL == 0) {
            boolean tooCold = getTemperatureTier().ordinal() < comfortTierMin().ordinal();
            DamageSource source = DOCDamageTypes.source(this.level(),
                    tooCold ? DOCDamageTypes.HYPOTHERMIA : DOCDamageTypes.HEATSTROKE);
            this.hurt(source, TEMP_DANGER_DAMAGE);
        }
    }

    // -----------------------------------------------------------------------
    // HUMIDITY
    // -----------------------------------------------------------------------
    private static final int HUMIDITY_CHECK_INTERVAL = 40;
    private static final int HUMIDITY_DANGER_DAMAGE_INTERVAL = 600;
    private static final float HUMIDITY_DANGER_DAMAGE = 2.0F;
    private static final int HUMIDITY_COMFORT_GAIN_PER_SECOND = 4;
    private static final int HUMIDITY_STRESS_LOSS_PER_SECOND = 2;
    private static final int HUMIDITY_DANGER_LOSS_PER_SECOND = 4;

    public HumidityTier comfortHumidityMin() { return HumidityTier.MODERATE; }
    public HumidityTier comfortHumidityMax() { return HumidityTier.HUMID; }

    public HumidityTier getHumidityTier() { return HumidityTier.byId(this.entityData.get(HUMIDITY_TIER)); }

    public int getHumidityZone() {
        if (!this.climateEnabled()) return 0;
        return getHumidityTier().distanceOutside(comfortHumidityMin(), comfortHumidityMax());
    }

    public boolean isHumidityComfortable() { return getHumidityZone() == 0; }

    public int getHumidityComfort() { return this.entityData.get(HUMIDITY_COMFORT); }
    public void setHumidityComfort(int value) {
        this.entityData.set(HUMIDITY_COMFORT, Math.max(0, Math.min(100, value)));
    }

    private double getHumidityLossMultiplier() {
        int zone = getHumidityZone();
        if (zone >= 2) return 2.0;
        if (zone == 1) return 1.5;
        return 1.0;
    }

    private void tickHumidity() {
        if (!this.climateEnabled()) {
            setHumidityComfort(100);
            return;
        }

        if (this.tickCount % HUMIDITY_CHECK_INTERVAL == 0) {
            HumidityTier tier = HumiditySystem.getEffectiveTier(this.level(), this.blockPosition());
            this.entityData.set(HUMIDITY_TIER, tier.ordinal());
        }

        if (this.tickCount % 20 == 0) {
            int zone = getHumidityZone();
            int delta = zone == 0 ? HUMIDITY_COMFORT_GAIN_PER_SECOND
                    : (zone == 1 ? -HUMIDITY_STRESS_LOSS_PER_SECOND : -HUMIDITY_DANGER_LOSS_PER_SECOND);
            setHumidityComfort(getHumidityComfort() + delta);
        }

        if (getHumidityZone() >= 2 && this.tickCount % HUMIDITY_DANGER_DAMAGE_INTERVAL == 0) {
            this.hurt(DOCDamageTypes.source(this.level(), DOCDamageTypes.HUMIDITY), HUMIDITY_DANGER_DAMAGE);
        }
    }

    public int climateScoreAt(BlockPos pos) {
        if (!this.climateEnabled()) return 0;
        int t = TemperatureSystem.getEffectiveTier(this.level(), pos).distanceOutside(comfortTierMin(), comfortTierMax());
        int h = HumiditySystem.getEffectiveTier(this.level(), pos).distanceOutside(comfortHumidityMin(), comfortHumidityMax());
        return climateWeight(t) + climateWeight(h);
    }

    public static final int CLIMATE_DANGER_SCORE = 4;

    private static int climateWeight(int distance) {
        if (distance <= 0) return 0;
        return distance == 1 ? 1 : CLIMATE_DANGER_SCORE;
    }

    public boolean isClimbing() { return false; }

    public boolean canClimb() { return false; }

    public boolean isLargeAnimal() { return false; }

    public List<TagKey<EntityType<?>>> preyCategories() { return List.of(); }

    public double huntRange() { return 32.0D; }

    public static boolean isPreyFor(DiverseCritter hunter, LivingEntity target) {
        if (target == hunter || !target.isAlive()) return false;
        if (target.getType() == hunter.getType()) return false;
        if (target instanceof TamableAnimal tamable && tamable.isTame()) return false;
        return hunter.huntsCategoryOf(target.getType());
    }

    public static final int HUNT_COOLDOWN_AFTER_KILL = 400;
    private long huntCooldownUntil;

    public void onPreyKilled() {
        this.huntCooldownUntil = this.level().getGameTime() + HUNT_COOLDOWN_AFTER_KILL;
        this.setTarget(null);
    }

    public boolean huntsCategoryOf(EntityType<?> type) {
        for (TagKey<EntityType<?>> category : this.preyCategories()) {
            if (type.is(category)) return true;
        }
        return false;
    }

    public boolean canHunt() {
        if (!this.isHungry() || this.isBaby() || this.isSedated()) return false;
        if (this.level().getGameTime() < this.huntCooldownUntil) return false;
        if (this.getSleepState() != SleepState.AWAKE) return false;
        return !this.isTame() || (this.isWandering() && !this.isOrderedToSit());
    }

    public void onAteFood() {
        this.setHunger(this.maxHunger());
        var eco = DOCServerConfig.ecosystem();
        int pct = this.isLargeAnimal() ? eco.largeThirstFromFood() : eco.smallThirstFromFood();
        this.setThirst(this.getThirst() + this.maxThirst() * pct / 100);
    }

    @Override
    public boolean isLocomotionSuspended() {
        final IdleVariant idle = this.getIdleVariant();
        return this.getSleepState() != SleepState.AWAKE
                || this.isOrderedToSit() || this.isOrderedSitPlaying()
                || idle == IdleVariant.SIT || idle == IdleVariant.STAND_UP || idle == IdleVariant.STRETCH
                || this.isCleaning() || this.IsDrinking()
                || this.isClimbing()
                || this.isInWaterOrBubble()
                || this.isPassenger()
                || this.isDeadOrDying();
    }

    public void onStartEatingItem(ItemStack stack) {}
    public void onStopEatingItem() {}

    private Integer fixAgeOnFirstTick = null;

    @Override
    public void tick() {
        if (!this.level().isClientSide && this.fixAgeOnFirstTick != null) {
            this.setAge(this.fixAgeOnFirstTick);
            this.updateJuvenileState(this.fixAgeOnFirstTick);
            this.fixAgeOnFirstTick = null;
        }
        super.tick();

        if (!this.level().isClientSide()) {

            if (this.breedCooldown > 0) {
                this.breedCooldown--;
            }

            if (this.isPregnant()) {
                this.pregnancyTimer--;
                if (this.pregnancyTimer <= 0) {
                    this.giveBirth();
                }
            }

            if (this.tickCount % 20 == 0) this.syncGameRules();

            this.sedation.tick();
            this.tickTemperature();
            this.tickHumidity();
            double tempMultiplier = Math.max(getTemperatureLossMultiplier(), getHumidityLossMultiplier());

            if (!this.needsEnabled()) {
                if (this.getHunger() < this.maxHunger()) this.setHunger(this.maxHunger());
                if (this.getThirst() < this.maxThirst()) this.setThirst(this.maxThirst());
            } else {
                if (this.getHunger() > 0) {
                    double lossPerTick = getHungerLossPerSecond() / 60.0 * tempMultiplier;
                    hungerLossAccum += lossPerTick;
                    if (hungerLossAccum >= 1.0) {
                        int loss = (int) hungerLossAccum; hungerLossAccum -= loss;
                        this.prevHunger = this.getHunger(); this.setHunger(prevHunger - loss);
                    }
                }
                if (this.getThirst() > 0) {
                    double lossPerTick = getThirstLossPerSecond() / 60.0 * tempMultiplier;
                    thirstLossAccum += lossPerTick;
                    if (thirstLossAccum >= 1.0) {
                        int loss = (int) thirstLossAccum; thirstLossAccum -= loss;
                        this.prevThirst = this.getThirst(); this.setThirst(prevThirst - loss);
                    }
                }
            }
            if (this.getEnrichment() > 0 && !this.isNewborn()) {
                double lossPerTick = getEnrichmentLossPerSecond() / 60.0;
                enrichmentLossAccum += lossPerTick;
                if (enrichmentLossAccum >= 1.0) {
                    int loss = (int) enrichmentLossAccum; enrichmentLossAccum -= loss;
                    this.setEnrichment(this.getEnrichment() - loss);
                }
            }
            if (this.getHygiene() > 0) {
                double lossPerTick = getHygieneLossPerSecond() / 60.0;
                hygieneLossAccum += lossPerTick;
                if (hygieneLossAccum >= 1.0) {
                    int loss = (int) hygieneLossAccum; hygieneLossAccum -= loss;
                    this.setHygiene(this.getHygiene() - loss);
                }
            }

            if ((this.getHunger() <= 0 || this.getThirst() <= 0) && random.nextInt(10) > 8) {
                if (this.getHunger() <= 0) {
                    this.starve();
                } else if (this.getThirst() <= 0) {
                    this.dehydrate();
                }
            }

            this.tickPassiveHealing();
            this.tickCaregiverPresence();

            if (this.idleVariantCooldown > 0) this.idleVariantCooldown--;
        }

        if (this.isOrderedToSit()) {
            if (!this.level().isClientSide) this.getNavigation().stop();
            Vec3 currentDelta = this.getDeltaMovement();
            this.setDeltaMovement(0.0D, currentDelta.y, 0.0D);
        }

        if (!this.level().isClientSide()) {
            this.slideOffEdge();
        }
    }

    private static final double HEAD_ON = 0.5;
    private static final double SIDESTEP = 0.04;
    private static final double AIRBORNE_PUSH = 0.2;

    @Override
    public void push(Entity other) {
        super.push(other);
        if (this.level().isClientSide() || this.zza <= 0.0F || this.isMantling() || this.isClimbing()) {
            return;
        }
        final double dx = other.getX() - this.getX();
        final double dz = other.getZ() - this.getZ();
        final double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance < 1.0e-3) {
            return;
        }
        final double yaw = Math.toRadians(this.getYRot());
        if ((-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / distance < HEAD_ON) {
            return;
        }
        this.push(-Math.cos(yaw) * SIDESTEP, 0.0D, -Math.sin(yaw) * SIDESTEP);
    }

    @Override
    public void push(double pushX, double y, double pushZ) {
        final double scale = this.onGround() ? 1.0D : AIRBORNE_PUSH;
        final double x = pushX * scale;
        final double z = pushZ * scale;
        final double yaw = Math.toRadians(this.getYRot());
        final double aheadX = -Math.sin(yaw);
        final double aheadZ = Math.cos(yaw);
        final double back = -(x * aheadX + z * aheadZ);
        if (back <= 0.0D) {
            super.push(x, y, z);
            return;
        }
        final double side = x * aheadZ - z * aheadX;
        final double aside = Math.copySign(Math.sqrt(x * x + z * z), side);
        super.push(aheadZ * aside, y, -aheadX * aside);
    }

    private void slideOffEdge() {
        if (this.feet == null || !this.onGround() || this.isMantling() || this.isClimbing()
                || this.isPassenger() || this.isInWaterOrBubble() || this.isNoGravity()) {
            return;
        }
        if (!this.feet.check(this.level(), this.getX(), this.getY(), this.getZ(), this.yBodyRot,
                this.growthScale(), this.getBbWidth() * 0.5F)) {
            return;
        }
        if (this.zza > 0.0F) {
            final double yaw = Math.toRadians(this.getYRot());
            if (-Math.sin(yaw) * this.feet.slideX + Math.cos(yaw) * this.feet.slideZ < 0.0D) {
                return;
            }
        }
        final Vec3 motion = this.getDeltaMovement();
        final double along = motion.x * this.feet.slideX + motion.z * this.feet.slideZ;
        if (along < FootSupport.SLIDE_SPEED) {
            final double push = FootSupport.SLIDE_SPEED - along;
            this.setDeltaMovement(motion.x + this.feet.slideX * push, motion.y, motion.z + this.feet.slideZ * push);
        }
    }

    protected void giveBirth() {
        ServerLevel serverLevel = (ServerLevel) this.level();
        AgeableMob baby = this.getBreedOffspring(serverLevel, this);

        if (baby != null) {
            baby.setBaby(true);
            baby.moveTo(this.getX(), this.getY(), this.getZ(), 0.0F, 0.0F);

            if (baby instanceof DiverseCritter cria) {
                cria.setCaregiver(this.getUUID());

                UUID owner = this.isTame() ? this.getOwnerUUID() : this.sireOwner;
                if (owner != null) {
                    cria.setTame(true);
                    cria.setOwnerUUID(owner);
                    cria.setInWild(false);
                } else {
                    cria.setInWild(true);
                }
            }

            serverLevel.addFreshEntityWithPassengers(baby);

            if (baby instanceof DiverseCritter cria && cria.isInWild()) {
                WildPopulation.record(cria, PopulationEvent.WILD_BIRTH);
            }

            serverLevel.broadcastEntityEvent(this, (byte) 18);
        }

        this.sireOwner = null;
        this.setPregnant(false);
        this.pregnancyTimer = 0;
        this.breedCooldown = this.wildScaledCooldown(96000 + this.random.nextInt(24000));
    }

    protected void starve() { this.hurt(DOCDamageTypes.source(this.level(), DOCDamageTypes.STARVATION), 1); }
    protected void dehydrate() { this.hurt(DOCDamageTypes.source(this.level(), DOCDamageTypes.DEHYDRATION), 1); }

    public class CritterLookControl extends LookControl {
        public CritterLookControl() { super(DiverseCritter.this); }
        @Override public void tick() { if (DiverseCritter.this.getSleepState() == SleepState.AWAKE) super.tick(); }
        @Override protected boolean resetXRotOnTick() { return !DiverseCritter.this.isCrouching(); }
    }
    public class CritterMoveControl extends MoveControl {
        public CritterMoveControl() { super(DiverseCritter.this); }
        public void tick() { if (DiverseCritter.this.canMove()) super.tick(); }
    }

    private boolean inventoryOpen;
    private DiverseInventory inventory;
    private void createInventory() {
        SimpleContainer simplecontainer = this.getInventory();
        this.inventory = new DiverseInventory(this);
        if (simplecontainer != null) simplecontainer.removeListener(this);
        this.getInventory().addListener(this);
    }
    public void openGUI(Player player) {
        if (!this.level().isClientSide()) {
            ServerPlayer sp = (ServerPlayer) player;
            if (sp.containerMenu != sp.inventoryMenu) sp.closeContainer();
            sp.nextContainerCounter();
            DOCNetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new OpenStatsScreenPacket(sp.containerCounter, this.getId()));
            sp.containerMenu = new DOCStatsMenu(sp.containerCounter, this.getInventory(), sp.getInventory());
            sp.initMenu(sp.containerMenu);
            this.inventoryOpen = true;
            MinecraftForge.EVENT_BUS.post(new PlayerContainerEvent.Open(sp, sp.containerMenu));
        }
    }
    @Nullable public SimpleContainer getInventory() { return this.inventory; }
    public void closeInventory() { this.inventoryOpen = false; }
    @Override public void containerChanged(Container pContainer) {}

    public boolean isThirsty() { return getThirst() <= (int)(maxThirst() * 0.5f); }
    public boolean isHungry() { return getHunger() <= (int)(maxHunger() * 0.5f); }

    public boolean hasUrgentNeed() {
        return isHungry() || isThirsty() || getTemperatureZone() >= 2 || getHumidityZone() >= 2;
    }
    public boolean isEnrichmentNeeded() { return getEnrichment() <= (int)(maxEnrichment() * 0.5f); }

    public boolean canMove() {
        return getSleepState() == SleepState.AWAKE
                && !this.isOrderedToSit() && !this.isCleaning();
    }

    protected void messageState(String state, Player player) {
        player.displayClientMessage(this.getName().copy().append(Component.literal(" is now " + state)), true);
    }

    @Override
    public InteractionResult mobInteract(Player pPlayer, InteractionHand pHand) {
        ItemStack itemstack = pPlayer.getItemInHand(pHand);

        if (itemstack.is(DOCItems.GUIDEBOOK.get())) {
            if (pPlayer instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                boolean added = com.evirapo.diversityofcritters.common.guidebook.GuidebookDiscoveries.discover(serverPlayer, this.getType());
                serverPlayer.displayClientMessage(Component.translatable(added
                        ? "message.diversityofcritters.guidebook.discovered"
                        : "message.diversityofcritters.guidebook.already", this.getType().getDescription()), true);
                if (added) {
                    this.level().playSound(null, serverPlayer.blockPosition(), net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN,
                            net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (itemstack.is(DOCItems.ZOO_BOOK.get())) {
            this.openGUI(pPlayer);
            return InteractionResult.SUCCESS;
        }

        if (this.isBaby() && itemstack.is(DOCItems.FILLED_NURSER_BOTTLE.get())) {
            if (!this.level().isClientSide) {
                if (!this.isTame()) {
                    this.tame(pPlayer);
                }

                this.setHunger(this.maxHunger());
                this.setThirst(this.maxThirst());

                this.ageUp(AgeableMob.getSpeedUpSecondsWhenFeeding(-this.getAge()), true);

                this.level().broadcastEntityEvent(this, (byte) 7);

                itemstack.hurtAndBreak(1, pPlayer, (player) -> {
                    player.broadcastBreakEvent(pHand);
                });

                if (itemstack.isEmpty()) {
                    pPlayer.setItemInHand(pHand, new ItemStack(DOCItems.EMPTY_NURSER_BOTTLE.get()));
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (this.isOwnedBy(pPlayer) && itemstack.is(DOCItems.TRAINING_STICK.get())) {
            if (this.isNewborn()) {
                if (level().isClientSide) pPlayer.displayClientMessage(Component.literal("Too young to follow orders!"), true);
                return InteractionResult.PASS;
            }

            if (level().isClientSide) return InteractionResult.CONSUME;

            if (!this.isOrderedToSit() && !this.isWandering()) {
                this.setWandering(true);
                this.setOrderedToSit(false);
                this.setInSittingPose(false);
                this.messageState("wandering", pPlayer);
            }
            else {
                boolean willSit = !this.isOrderedToSit();

                if (willSit) {
                    this.setCleaning(false);
                    this.setAttacking(false);
                    this.getNavigation().stop();
                    this.setTarget(null);

                    setModeSit(true);
                    this.level().playSound(null, this.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.NEUTRAL, 0.6f, 1.0f);
                } else {
                    this.setWandering(false);
                    this.setOrderedToSit(false);
                    this.setInSittingPose(false);
                }
                this.messageState(willSit ? "sit" : "following", pPlayer);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        if (this.isBaby() && this.isFood(itemstack)) {
            return InteractionResult.PASS;
        }

        return super.mobInteract(pPlayer, pHand);
    }

    protected void setModeSit(boolean sit) {
        this.setWandering(false);
        this.setOrderedToSit(sit);
        this.setInSittingPose(sit);
        if (sit) {
            if (!level().isClientSide) {
                this.getNavigation().stop();
                this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 0.0D);
            }
            this.setSprinting(false);
            this.setJumping(false);
            Vec3 dm = this.getDeltaMovement();
            this.setDeltaMovement(0.0D, dm.y, 0.0D);
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData,
                                        @Nullable CompoundTag dataTag) {

        SpawnGroupData res = super.finalizeSpawn(level, difficulty, reason, spawnData, dataTag);

        if (reason != MobSpawnType.EVENT) {
            if (dataTag == null || !dataTag.contains("IsMale")) {
                this.setIsMale(this.random.nextBoolean());
            }
        }

        if (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION) {
            this.inWild = true;
        }

        if (reason == MobSpawnType.EVENT && this.loadedNbtAge != null) {

            if (this.getAge() > this.loadedNbtAge) {
                this.setAge(this.loadedNbtAge);
                this.updateJuvenileState(this.loadedNbtAge);
            }
        }

        return res;
    }

    @Override
    public void tame(Player pPlayer) {
        if (!this.level().isClientSide && this.inWild) {
            this.inWild = false;
            WildPopulation.record(this, PopulationEvent.TAME);
        }
        super.tame(pPlayer);
    }

    @Override
    public void aiStep() {
        if (getSleepState() != SleepState.AWAKE) setTarget(null);
        super.aiStep();
        if (!this.level().isClientSide) {
            boolean movingNow = this.zza > 0.0F && this.getDeltaMovement().horizontalDistanceSqr() > 2.5E-7
                    || !this.getNavigation().isDone();
            boolean moving = this.movingHysteresis.tick(movingNow);
            if (moving != this.entityData.get(IS_MOVING)) {
                this.entityData.set(IS_MOVING, moving);
            }

            this.threatSensor.tick();
        }
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (getSleepState() != SleepState.AWAKE || this.isOrderedToSit() || this.IsDrinking() || this.isCleaning()) {
            if (!level().isClientSide) {
                this.getNavigation().stop();
                this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 0.0D);
            }
            Vec3 dm = this.getDeltaMovement();
            this.setDeltaMovement(0.0D, dm.y, 0.0D);
            super.travel(Vec3.ZERO);
            return;
        }
        super.travel(travelVector);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean result = super.hurt(source, amount);
        if (!this.level().isClientSide && result) {
            if (this.isCleaning()) this.setCleaning(false);
        }
        return result;
    }

    // -----------------------------------------------------------------------
    // DIET
    // -----------------------------------------------------------------------
    public abstract CritterDietConfig getDietConfig();

    @Override
    public boolean canMate(Animal otherAnimal) {
        if (otherAnimal == this || !this.canBreed()) return false;
        if (!(otherAnimal instanceof DiverseCritter otherCritter)) return false;
        if (!otherCritter.canBreed()) return false;

        if (this.getIsMale() == otherCritter.getIsMale()) return false;
        if (this.isPregnant() || otherCritter.isPregnant()) return false;
        if (this.isOrderedToSit() || otherCritter.isOrderedToSit()) return false;
        if (this.isBaby() || otherCritter.isBaby()) return false;
        if (!this.isTemperatureComfortable() || !otherCritter.isTemperatureComfortable()) return false;
        if (!this.isHumidityComfortable() || !otherCritter.isHumidityComfortable()) return false;

        return this.breedCooldown <= 0 && otherCritter.breedCooldown <= 0;
    }

    @Override
    public void setBaby(boolean pBaby) {
        this.setAge(pBaby ? -TOTAL_GROWTH_TIME : 0);
    }

    @Override
    public void setAge(int pAge) {
        if (pAge == -24000) {
            int currentAge = this.getAge();
            if (currentAge < -40000) {
                return;
            }
        }

        super.setAge(pAge);
        this.updateJuvenileState(pAge);
    }

    private void updateJuvenileState(int age) {
        boolean isJuvenile = age < 0 && age >= JUVENILE_AGE_THRESHOLD;
        if (this.entityData.get(IS_JUVENILE) != isJuvenile) {
            this.entityData.set(IS_JUVENILE, isJuvenile);
        }
    }

    @Override
    protected float getJumpPower() {
        return this.isNewborn() ? 0.0F : super.getJumpPower();
    }

    @Override
    public boolean canPickUpLoot() {
        return !this.isNewborn();
    }

    @Override
    public void ageUp(int pAmount, boolean pForced) {
        if (pForced) {
            super.ageUp(pAmount, true);
        }
    }

    // -----------------------------------------------------------------------
    // WARINESS & FLIGHT
    // -----------------------------------------------------------------------

    public boolean isAlert() { return this.entityData.get(IS_ALERT); }
    public void setAlert(boolean value) { this.entityData.set(IS_ALERT, value); }

    public boolean isFleeing() { return this.entityData.get(IS_FLEEING); }
    public void setFleeing(boolean value) { this.entityData.set(IS_FLEEING, value); }

    public boolean isWary() { return false; }

    public boolean isThreat(LivingEntity other) {
        return other instanceof Player player && !player.isSpectator() && !player.isCreative();
    }

    public double innerThreatRadius() { return 4.0D; }

    public double outerThreatRadius() { return 10.0D; }

    public int alertDwellTicks() { return 80; }

    public double fleeSpeed() { return 1.6D; }

    public double safeDistance() { return 16.0D; }

    public int maxFleeTicks() { return 200; }

    public int reSleepCooldownTicks() { return 6000; }

    // -----------------------------------------------------------------------
    // CURADO PASIVO
    // -----------------------------------------------------------------------

    private void tickPassiveHealing() {
        if ((this.tickCount + this.getId()) % HEAL_INTERVAL_TICKS != 0) return;
        if (this.getHealth() >= this.getMaxHealth()) return;
        if (this.getHunger() <= this.maxHunger() / 2) return;
        if (this.getThirst() <= this.maxThirst() / 2) return;

        this.heal(1.0F);
    }

    // -----------------------------------------------------------------------
    // VINCULO MADRE-CRIA
    // -----------------------------------------------------------------------

    public @Nullable UUID getCaregiver() { return this.caregiverUUID; }

    public void setCaregiver(@Nullable UUID uuid) {
        this.caregiverUUID = uuid;
        this.lastCaregiverSeenTick = this.tickCount;
    }

    public void clearCaregiver() {
        this.caregiverUUID = null;
    }

    public boolean isOrphan() {
        return this.isNewborn() && this.caregiverUUID == null;
    }

    public int ticksSinceCaregiverSeen() {
        return this.tickCount - this.lastCaregiverSeenTick;
    }

    private void tickCaregiverPresence() {
        if (this.caregiverUUID == null) return;
        if (!this.isNewborn()) {
            this.clearCaregiver();
            return;
        }
        if (this.tickCount % CAREGIVER_CHECK_INTERVAL != 0) return;

        Entity caregiver = ((ServerLevel) this.level()).getEntity(this.caregiverUUID);
        if (caregiver instanceof DiverseCritter mother
                && mother.isAlive()
                && this.distanceTo(mother) <= CAREGIVER_RANGE) {
            this.lastCaregiverSeenTick = this.tickCount;
        }

        if (this.ticksSinceCaregiverSeen() > ORPHAN_TIMEOUT_TICKS) {
            this.clearCaregiver();
        }
    }

    @Override
    public void die(DamageSource pDamageSource) {
        if (!this.level().isClientSide) {
            if (this.inWild && !this.isTame() && !this.dead && !this.isRemoved()) {
                PopulationEvent event = WildDeathRules.classify(pDamageSource, this.lastHurtByPlayer);
                if (event != null) WildPopulation.record(this, event);
            }

            for (DiverseCritter ward : this.level().getEntitiesOfClass(
                    DiverseCritter.class,
                    this.getBoundingBox().inflate(CAREGIVER_RANGE),
                    other -> other.isNewborn() && this.getUUID().equals(other.getCaregiver()))) {
                ward.clearCaregiver();
            }
        }
        super.die(pDamageSource);
    }
}
