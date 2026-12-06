package pepjebs.arrowentitylootdrop.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pepjebs.arrowentitylootdrop.ArrowEntityLootDropMod;

import java.util.ArrayList;
import java.util.Random;

@Mixin(LivingEntity.class)
public class ArrowDropLivingEntityMixin {

    @Unique
    private final ArrayList<ItemStack> arrowsInEntity = new ArrayList<>();

    @Inject(method = "actuallyHurt", at = @At("TAIL"))
    private void addArrowsOnDamage(ServerLevel level, DamageSource source, float amount, CallbackInfo ci) {
        var srcEntity = source.getDirectEntity();
        // Ensure arrow
        if (!(srcEntity instanceof Arrow || srcEntity instanceof SpectralArrow)
                || ((AbstractArrow) srcEntity).pickup == AbstractArrow.Pickup.CREATIVE_ONLY) {
            return;
        }
        // Don't add if it "breaks"
        if (ArrowEntityLootDropMod.CONFIG != null
                && (new Random()).nextFloat() < ArrowEntityLootDropMod.CONFIG.arrowBreakingChance) {
            return;
        }
        // Only add default arrow if set
        if (ArrowEntityLootDropMod.CONFIG != null
                && (new Random()).nextFloat() < (1.0f - ArrowEntityLootDropMod.CONFIG.preserveNonDefaultChance)) {
            addToArrowsInEntity(new ItemStack(Items.ARROW));
            return;
        }
        // Preserve arrow type (copy, so we never touch the arrow entity's own stack)
        if (srcEntity instanceof Arrow arrow) {
            addToArrowsInEntity(arrow.getPickupItemStackOrigin().copyWithCount(1));
        } else {
            addToArrowsInEntity(new ItemStack(Items.SPECTRAL_ARROW));
        }
    }

    @Inject(method = "die", at = @At("TAIL"))
    private void dropArrowsOnKill(DamageSource damageSource, CallbackInfo ci) {
        var entity = (LivingEntity) (Object) this;
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        for (var stack : arrowsInEntity) {
            level.addFreshEntity(new ItemEntity(level, entity.getX(), entity.getY(), entity.getZ(), stack));
        }
        arrowsInEntity.clear();
    }

    @Unique
    private void addToArrowsInEntity(ItemStack stack) {
        for (var i : arrowsInEntity) {
            // Same item AND same components, so different tipped arrows don't merge into one stack
            if (ItemStack.isSameItemSameComponents(i, stack)
                    && i.getCount() + stack.getCount() <= i.getMaxStackSize()) {
                i.grow(stack.getCount());
                return;
            }
        }
        arrowsInEntity.add(stack);
    }
}
