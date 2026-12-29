package com.evirapo.diversityofcritters.common.entity.custom;

import com.evirapo.diversityofcritters.client.animations.BearCuscusAnims;
import com.evirapo.diversityofcritters.common.entity.DOCEntities;
import com.evirapo.diversityofcritters.common.entity.ai.*;
import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.entity.util.CritterDietConfig;
import com.evirapo.diversityofcritters.common.humidity.HumidityTier;
import com.evirapo.diversityofcritters.common.item.DOCItems;
import com.evirapo.diversityofcritters.common.spawn.DOCSpecies;
import com.evirapo.diversityofcritters.common.spawn.SpawnRuleEngine;
import com.evirapo.diversityofcritters.common.temperature.TemperatureTier;
import com.evirapo.diversityofcritters.misc.tags.DoCTags;
import net.darkblade.deluxelib.anim.AnimSource;
import net.darkblade.deluxelib.anim.Loop;
import net.darkblade.deluxelib.anim.StandardAnimation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fluids.FluidType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BearCuscusEntity extends DiverseCritter {

    private static final EntityDataAccessor<Boolean> IS_EATING_PLANT =
            SynchedEntityData.defineId(BearCuscusEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> EATING_ITEM =
            SynchedEntityData.defineId(BearCuscusEntity.class, EntityDataSerializers.ITEM_STACK);

    private static final double ADULT_SPEED = 0.17D;
    private static final double JUVENILE_SPEED = 0.14D;
    private static final double NEWBORN_SPEED = 0.1D;
    private static final int CRY_HUNGER = 3000;

    private int tamingFeedsLeft = 0;

    public BearCuscusEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(IS_EATING_PLANT, false);
        this.entityData.define(EATING_ITEM, ItemStack.EMPTY);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, ADULT_SPEED)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new CritterNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();

        this.goalSelector.addGoal(0, new CustomFloatGoal(this));
        this.goalSelector.addGoal(1, new SleepBehaviorGoal(this));
        this.goalSelector.addGoal(2, new FindCryingBabyGoal(this, 1.25D, 24.0D));
        this.goalSelector.addGoal(3, new CritterOrderedSitGoal(this));
        this.goalSelector.addGoal(4, new NaturalMateGoal(this, 1.0D));
        this.goalSelector.addGoal(5, new TemptGoal(this, 1.15D, Ingredient.of(DoCTags.Items.BEAR_CUSCUS_FOOD), false) {
            @Override public boolean canUse() { return isTame() && super.canUse(); }
            @Override public boolean canContinueToUse() { return isTame() && super.canContinueToUse(); }
        });
        this.goalSelector.addGoal(6, new FollowOwnerGoal(this, 1.25D, 8.0F, 2.0F, false) {
            @Override public boolean canUse() { return isFollowing() && super.canUse(); }
            @Override public boolean canContinueToUse() { return isFollowing() && super.canContinueToUse(); }
        });
        this.goalSelector.addGoal(8, new CritterCleanChainGoal(this));
        this.goalSelector.addGoal(9, new CritterMotherCleanBabyGoal<>(this, BearCuscusEntity.class, 1.2D, 16.0D));
        this.goalSelector.addGoal(10, new CritterEatItemChainGoal(this, DoCTags.Items.BEAR_CUSCUS_FOOD));
        this.goalSelector.addGoal(11, new FindFoodBowlGoal(this, 1.1D, 16));
        this.goalSelector.addGoal(12, new FindWaterBowlGoal(this, 1.1D, 16));
        this.goalSelector.addGoal(13, new CritterDrinkChainGoal(this) {
            @Override
            protected String @NotNull [] chooseChain() {
                return new String[]{null, "drink_loop", null};
            }
        });
        this.goalSelector.addGoal(14, new BearCuscusEatLeavesChainGoal(this, 1.1D, 12));
        this.goalSelector.addGoal(17, new CritterIdleVariantGoal(this));
        this.goalSelector.addGoal(18, new CritterFollowParentGoal(this, 1.0D));
        this.goalSelector.addGoal(19, new WaterAvoidingRandomStrollGoal(this, 1.0D) {
            @Override public boolean canUse() { return (!isTame() || isWandering()) && super.canUse(); }
        });
        this.goalSelector.addGoal(20, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(21, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(22, new CritterIdleGestureGoal(this, 120, 120)
                .add(IdleVariant.STRETCH, "stretch", 20)
                .add(IdleVariant.SNIFF_LEFT, "sniff_left", 25)
                .add(IdleVariant.SNIFF_RIGHT, "sniff_right", 25));
    }

    // -----------------------------------------------------------------------
    // Animations
    // -----------------------------------------------------------------------

    @Override
    public void registerAnimations() {
        StandardAnimation idle = new StandardAnimation("idle",
                new AnimSource(() -> BearCuscusAnims.IDLE), Loop.REPEATING, LAYER_ADULT, P_IDLE, 2.0F);
        StandardAnimation walk = new StandardAnimation("walk",
                new AnimSource(() -> BearCuscusAnims.WALK), Loop.REPEATING, LAYER_ADULT, P_WALK, 0.9662F);
        StandardAnimation run = new StandardAnimation("run",
                new AnimSource(() -> BearCuscusAnims.WALK), Loop.REPEATING, LAYER_ADULT, P_WALK, 0.9662F);
        StandardAnimation swim = new StandardAnimation("swim",
                new AnimSource(() -> BearCuscusAnims.SWIM), Loop.REPEATING, LAYER_ADULT, P_SWIM, 2.0F);
        StandardAnimation sleepEnter = new StandardAnimation("sleep_enter",
                new AnimSource(() -> BearCuscusAnims.PREPARING_SLEEP), Loop.REPEATING, LAYER_ADULT, P_SLEEP, 1.5F);
        StandardAnimation sleepLoop = new StandardAnimation("sleep_loop",
                new AnimSource(() -> BearCuscusAnims.SLEEP), Loop.REPEATING, LAYER_ADULT, P_SLEEP, 4.0F);
        StandardAnimation sleepExit = new StandardAnimation("sleep_exit",
                new AnimSource(() -> BearCuscusAnims.AWAKENING), Loop.REPEATING, LAYER_ADULT, P_SLEEP, 1.5F);

        idle.blendInMs(250).blendOutMs(150);
        walk.blendInMs(150).blendOutMs(150).playbackSpeed(1.15F);
        run.blendInMs(150).blendOutMs(150).playbackSpeed(1.8F);
        swim.blendInMs(200).blendOutMs(200);
        sleepEnter.blendInMs(200).blendOutMs(200);
        sleepLoop.blendInMs(300).blendOutMs(300);
        sleepExit.blendInMs(200).blendOutMs(200);

        idle.setPlayCondition(a -> this.groundLocomotionAllowed() && !this.isMoving());
        walk.setPlayCondition(a -> this.groundLocomotionAllowed() && this.isMoving() && !this.isSprinting());
        run.setPlayCondition(a -> this.groundLocomotionAllowed() && this.isMoving() && this.isSprinting());
        swim.setPlayCondition(a -> this.isInWaterOrBubble() && this.isAlive());
        sleepEnter.setPlayCondition(a -> this.getSleepState() == SleepState.PREPARING);
        sleepLoop.setPlayCondition(a -> this.getSleepState() == SleepState.SLEEPING);
        sleepExit.setPlayCondition(a -> this.getSleepState() == SleepState.AWAKENING);

        this.animator().register(idle, walk, run, swim, sleepEnter, sleepLoop, sleepExit);

        registerChain("ordered_sit", () -> BearCuscusAnims.SIT_STARTING, 1.0F,
                () -> BearCuscusAnims.SIT, 2.0F,
                () -> BearCuscusAnims.SIT_ENDING, 1.0F, P_ORDERED_SIT)
                .setPlayCondition(a -> this.isOrderedToSit());
        registerChain("clean", () -> BearCuscusAnims.GROOMING_STARTING, 0.5F,
                () -> BearCuscusAnims.GROOMING, 0.5F,
                () -> BearCuscusAnims.GROOMING_ENDING, 0.5F, P_ACTIVITY)
                .setPlayCondition(a -> this.isCleaning());
        registerChain("eat", () -> BearCuscusAnims.EATING_STARTING, 0.5F,
                () -> BearCuscusAnims.EATING, 1.0F,
                () -> BearCuscusAnims.EATING_ENDING, 0.5F, P_ACTIVITY)
                .setPlayCondition(a -> this.isEatingPlant());
        registerSingle("drink", () -> BearCuscusAnims.DRINK, 2.0F, Loop.REPEATING, P_ACTIVITY)
                .setPlayCondition(a -> this.IsDrinking());

        registerSingle("stretch", () -> BearCuscusAnims.STAND_UP, 2.0F, Loop.PLAY_ONCE, P_IDLE_VARIANT)
                .setPlayCondition(a -> this.getIdleVariant() == IdleVariant.STRETCH);
        registerSingle("sniff_left", () -> BearCuscusAnims.SNIFF_LEFT, 2.0F, Loop.PLAY_ONCE, P_IDLE_VARIANT)
                .setPlayCondition(a -> this.getIdleVariant() == IdleVariant.SNIFF_LEFT);
        registerSingle("sniff_right", () -> BearCuscusAnims.SNIFF_RIGHT, 2.0F, Loop.PLAY_ONCE, P_IDLE_VARIANT)
                .setPlayCondition(a -> this.getIdleVariant() == IdleVariant.SNIFF_RIGHT);

        registerChain("idle_sit", () -> BearCuscusAnims.SIT_STARTING, 1.0F,
                () -> BearCuscusAnims.SIT, 6.0F,
                () -> BearCuscusAnims.SIT_ENDING, 1.0F, P_IDLE_VARIANT)
                .setPlayCondition(a -> this.getIdleVariant() == IdleVariant.SIT);
        registerChain("idle_stand_up", () -> BearCuscusAnims.LAY_STARTING, 1.0F,
                () -> BearCuscusAnims.LAY, 2.0F,
                () -> BearCuscusAnims.LAY_ENDING, 1.0F, P_IDLE_VARIANT)
                .setPlayCondition(a -> this.getIdleVariant() == IdleVariant.STAND_UP);
    }

    private boolean groundLocomotionAllowed() {
        return this.isAlive()
                && this.getSleepState() == SleepState.AWAKE
                && !this.isInWaterOrBubble();
    }

    // -----------------------------------------------------------------------
    // Ticking
    // -----------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide) {
            double speed = this.isNewborn() ? NEWBORN_SPEED : this.isJuvenile() ? JUVENILE_SPEED : ADULT_SPEED;
            if (this.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue() != speed) {
                this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed);
            }

            boolean crying = this.isNewborn() && this.getHunger() < CRY_HUNGER;
            if (crying && (!this.isCrying() || this.tickCount % 80 == 0)) {
                this.playSound(SoundEvents.FOX_SCREECH, 0.5F, 2.0F);
            }
            this.setCrying(crying);
        }

        BlockPos water = this.getDrinkPos();
        if (this.IsDrinking() && water != null) {
            if (this.distanceToSqr(water.getX() + 0.5D, water.getY() + 0.5D, water.getZ() + 0.5D) >= 3.0D) {
                this.setIsDrinking(false);
            } else if (this.level().isClientSide && this.random.nextInt(3) == 0) {
                for (int i = 0; i < 4; i++) {
                    this.level().addParticle(ParticleTypes.SPLASH, water.getX() + this.random.nextDouble() / 2,
                            water.getY() + 0.8F, water.getZ() + this.random.nextDouble() / 2, 0.0D, 0.0D, 0.0D);
                }
            }
        }
    }

    @Override
    public void customServerAiStep() {
        this.setSprinting(this.getMoveControl().hasWanted() && this.getMoveControl().getSpeedModifier() >= 1.25D);
    }

    @Override
    public void jumpInFluid(FluidType type) {
        this.setDeltaMovement(this.getDeltaMovement().add(0.0D,
                0.04F * this.getAttributeValue(ForgeMod.SWIM_SPEED.get()) / 3, 0.0D));
    }

    @Override
    public void sinkInFluid(FluidType type) {
        this.setDeltaMovement(this.getDeltaMovement().add(0.0D,
                -0.04F * this.getAttributeValue(ForgeMod.SWIM_SPEED.get()) / 6, 0.0D));
    }

    // -----------------------------------------------------------------------
    // Interaction
    // -----------------------------------------------------------------------

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean food = stack.is(DoCTags.Items.BEAR_CUSCUS_FOOD);
        boolean bottle = stack.is(DOCItems.FILLED_NURSER_BOTTLE.get());

        if (!this.isTame() && (this.isNewborn() ? bottle : food)) {
            if (this.level().isClientSide()) return InteractionResult.CONSUME;
            this.feedToTame(player, hand, stack, bottle);
            return InteractionResult.SUCCESS;
        }

        if (food && !this.isBaby()
                && (this.getHunger() < this.maxHunger() || this.getHealth() < this.getMaxHealth())) {
            if (!this.level().isClientSide()) {
                this.onAteFood();
                var properties = stack.getFoodProperties(this);
                if (properties != null) this.heal(properties.getNutrition());
                if (!player.getAbilities().instabuild) stack.shrink(1);
                this.level().broadcastEntityEvent(this, (byte) 7);
                this.gameEvent(GameEvent.EAT, this);
            }
            return InteractionResult.SUCCESS;
        }

        return super.mobInteract(player, hand);
    }

    private void feedToTame(Player player, InteractionHand hand, ItemStack stack, boolean bottle) {
        if (!player.getAbilities().instabuild) {
            if (bottle) {
                stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            } else {
                stack.shrink(1);
            }
        }
        if (bottle) {
            this.setHunger(this.maxHunger());
            this.setThirst(this.maxThirst());
        }

        if (this.tamingFeedsLeft <= 0) this.tamingFeedsLeft = 3 + this.random.nextInt(3);
        this.tamingFeedsLeft--;
        if (this.tamingFeedsLeft > 0 || ForgeEventFactory.onAnimalTame(this, player)) {
            this.level().broadcastEntityEvent(this, (byte) 6);
            return;
        }
        this.tame(player);
        this.navigation.recomputePath();
        this.level().broadcastEntityEvent(this, (byte) 7);
        this.setWandering(true);
        this.setOrderedToSit(false);
        this.setInSittingPose(true);
    }

    // -----------------------------------------------------------------------
    // Species traits
    // -----------------------------------------------------------------------

    @Override public TemperatureTier comfortTierMin()    { return TemperatureTier.COOL; }
    @Override public TemperatureTier comfortTierMax()    { return TemperatureTier.HOT; }
    @Override public HumidityTier    comfortHumidityMin() { return HumidityTier.MODERATE; }
    @Override public HumidityTier    comfortHumidityMax() { return HumidityTier.WET; }

    @Override public int maxHunger()     { return 4000; }
    @Override public int maxThirst()     { return 4000; }
    @Override public int maxEnrichment() { return 4000; }
    @Override public int maxHygiene()    { return 4000; }
    @Override public int getPreparingSleepDuration() { return 20; }
    @Override public int getAwakeningDuration()      { return 20; }
    @Override protected boolean getDefaultDiurnal()  { return true; }
    @Override protected double getHungerLossPerSecond()     { return 3.33; }
    @Override protected double getThirstLossPerSecond()     { return 5.0; }
    @Override protected double getEnrichmentLossPerSecond() { return 2.5; }
    @Override protected double getHygieneLossPerSecond()    { return 1.5; }

    @Override
    public float growthScale() {
        return this.isNewborn() ? 0.4F : this.isJuvenile() ? 0.65F : 1.0F;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return false;
    }

    @Override
    public CritterDietConfig getDietConfig() {
        return new CritterDietConfig(false, true, true, 0, 200, 200, 300);
    }

    public boolean isEatingPlant() { return this.entityData.get(IS_EATING_PLANT); }
    public ItemStack getEatingItem() { return this.entityData.get(EATING_ITEM); }

    @Override
    public void onStartEatingItem(ItemStack stack) {
        this.entityData.set(EATING_ITEM, stack.copy());
        this.entityData.set(IS_EATING_PLANT, true);
    }

    @Override
    public void onStopEatingItem() {
        this.entityData.set(IS_EATING_PLANT, false);
        this.entityData.set(EATING_ITEM, ItemStack.EMPTY);
    }

    @Override
    public boolean isDoingSpecialActivity() {
        return this.isEatingPlant();
    }

    public static boolean checkBearCuscusSpawnRules(EntityType<BearCuscusEntity> type, LevelAccessor level,
                                                    MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return SpawnRuleEngine.evaluate(DOCSpecies.BEAR_CUSCUS, level, spawnType, pos, random).allowed();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(@NotNull ServerLevel level, @NotNull AgeableMob otherParent) {
        BearCuscusEntity baby = DOCEntities.BEAR_CUSCUS.get().create(level);
        if (baby != null) baby.setIsMale(this.random.nextBoolean());
        return baby;
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("TamingFeedsLeft", this.tamingFeedsLeft);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.tamingFeedsLeft = tag.getInt("TamingFeedsLeft");
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.isSleeping() ? SoundEvents.FOX_SLEEP : SoundEvents.FOX_AMBIENT;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource source) {
        return SoundEvents.FOX_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.FOX_DEATH;
    }

    @Override
    public SoundEvent getEatingSound(@NotNull ItemStack stack) {
        return SoundEvents.FOX_EAT;
    }
}
