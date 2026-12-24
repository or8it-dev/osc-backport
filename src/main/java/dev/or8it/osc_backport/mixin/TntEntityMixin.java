package dev.or8it.osc_backport.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.TntEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Mixin(TntEntity.class)
public abstract class TntEntityMixin extends Entity {

    public TntEntityMixin(EntityType<?> type, World world) {
        super(type, world);
    }

    @Unique
    private record HitBlock(BlockPos pos, double distSq) {}

    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/TntEntity;move(Lnet/minecraft/entity/MovementType;Lnet/minecraft/util/math/Vec3d;)V"
            )
    )
    private void osc$sweptHoneyCollisionMove(TntEntity instance, MovementType movementType, Vec3d movement) {
        Vec3d startPos = this.getPos();
        Box startBox = this.getBoundingBox().contract(1.0E-5);

        this.move(movementType, movement);

        Vec3d endPos = this.getPos();
        Vec3d delta = endPos.subtract(startPos);
        double distSq = delta.lengthSquared();

        // Skip if stationary OR if TNT has already been launched at high speed (> 32 blocks/tick)
        if (distSq < 1.0E-12 || distSq > 1024.0) {
            return;
        }

        Box endBox = this.getBoundingBox().contract(1.0E-5);
        Box sweptBox = startBox.stretch(delta);

        int minX = MathHelper.floor(sweptBox.minX);
        int minY = MathHelper.floor(sweptBox.minY);
        int minZ = MathHelper.floor(sweptBox.minZ);
        int maxX = MathHelper.floor(sweptBox.maxX);
        int maxY = MathHelper.floor(sweptBox.maxY);
        int maxZ = MathHelper.floor(sweptBox.maxZ);

        double halfX = (startBox.maxX - startBox.minX) * 0.5;
        double halfY = (startBox.maxY - startBox.minY) * 0.5;
        double halfZ = (startBox.maxZ - startBox.minZ) * 0.5;
        Vec3d startCenter = startBox.getCenter();
        Vec3d endCenter = startCenter.add(delta);

        World world = this.getWorld();
        List<HitBlock> hits = new ArrayList<>();

        for (BlockPos pos : BlockPos.iterate(minX, minY, minZ, maxX, maxY, maxZ)) {
            // CRITICAL: Never force-load or generate ungenerated chunks!
            if (!world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) {
                continue;
            }
            BlockState state = world.getBlockState(pos);
            if (state.isOf(Blocks.HONEY_BLOCK)) {
                Box blockBox = new Box(pos);
                if (!endBox.intersects(blockBox)) {
                    Box expanded = blockBox.expand(halfX, halfY, halfZ);
                    if (expanded.contains(startCenter)) {
                        hits.add(new HitBlock(pos.toImmutable(), 0.0));
                    } else {
                        Optional<Vec3d> hit = expanded.raycast(startCenter, endCenter);
                        if (hit.isPresent()) {
                            hits.add(new HitBlock(pos.toImmutable(), hit.get().squaredDistanceTo(startCenter)));
                        }
                    }
                }
            }
        }

        if (!hits.isEmpty()) {
            hits.sort(Comparator.comparingDouble(HitBlock::distSq));
            for (HitBlock hit : hits) {
                if (this.isRemoved()) {
                    return;
                }
                BlockState state = world.getBlockState(hit.pos());
                if (state.isOf(Blocks.HONEY_BLOCK)) {
                    state.onEntityCollision(world, hit.pos(), this);
                }
            }
        }
    }
}
