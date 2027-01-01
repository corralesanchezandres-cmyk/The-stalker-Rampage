package com.stalkerrampage;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

public class StalkerEntity extends Monster {
    private static final EntityDimensions STANDING = EntityDimensions.scalable(0.6F, 2.8F);
    private static final EntityDimensions BENT = EntityDimensions.scalable(0.6F, 1.9F);
    private int doorTicks;

    public StalkerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setMaxUpStep(1.0F);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.MOVEMENT_SPEED, 0.40) // mas rapido que un jugador corriendo
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.5));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 32.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    // El camino se calcula como si midiera 2 bloques, porque puede agacharse.
    @Override
    protected PathNavigation createNavigation(Level level) {
        GroundPathNavigation nav = new GroundPathNavigation(this, level) {
            @Override
            protected PathFinder createPathFinder(int maxNodes) {
                nodeEvaluator = new WalkNodeEvaluator() {
                    @Override
                    public void prepare(PathNavigationRegion region, Mob mob) {
                        super.prepare(region, mob);
                        entityHeight = 2;
                    }
                };
                nodeEvaluator.setCanPassDoors(true);
                nodeEvaluator.setCanOpenDoors(true);
                return new PathFinder(nodeEvaluator, maxNodes);
            }
        };
        return nav;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return pose == Pose.CROUCHING ? BENT : STANDING;
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return size.height * 0.88F;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        Vec3 dir = target == null ? getLookAngle() : target.position().subtract(position());
        dir = new Vec3(dir.x, 0, dir.z).normalize();

        // Si no encuentra camino (puerta de hierro), va directo hacia ti.
        if (target != null && getNavigation().isDone() && distanceToSqr(target) > 4) {
            getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
        }

        boolean bend = blocked(Vec3.ZERO) || blocked(dir.scale(0.5)) || blocked(dir);
        setPose(bend ? Pose.CROUCHING : Pose.STANDING);
        breakDoors();
    }

    // true si de pie chocaria pero agachado cabe
    private boolean blocked(Vec3 offset) {
        Vec3 at = position().add(offset);
        AABB tall = STANDING.makeBoundingBox(at).deflate(0.01);
        AABB low = BENT.makeBoundingBox(at).deflate(0.01);
        return !level().noCollision(this, tall) && level().noCollision(this, low);
    }

    private void breakDoors() {
        if (getTarget() == null || !ForgeEventFactory.getMobGriefingEvent(level(), this)) return;
        AABB area = getBoundingBox().inflate(0.7, 0, 0.7);
        for (BlockPos pos : BlockPos.betweenClosed(
                BlockPos.containing(area.minX, area.minY, area.minZ),
                BlockPos.containing(area.maxX, area.maxY, area.maxZ))) {
            Block block = level().getBlockState(pos).getBlock();
            if (block instanceof DoorBlock || block instanceof FenceGateBlock) {
                swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                if (++doorTicks >= 10) { // medio segundo de golpes
                    level().levelEvent(1021, pos, 0); // sonido de puerta rota
                    level().destroyBlock(pos, true, this);
                    doorTicks = 0;
                }
                return;
            }
        }
        doorTicks = 0;
    }
}
