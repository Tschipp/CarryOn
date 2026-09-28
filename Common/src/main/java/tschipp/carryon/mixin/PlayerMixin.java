package tschipp.carryon.mixin;


import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.platform.Services;

@Mixin(Player.class)
public abstract class PlayerMixin extends LivingEntity {

    private PlayerMixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Migrates carry data saved by Carry On 2.1.2 and older, which stored it directly in the player NBT.
     * The data is now saved by the Forge capability / Fabric attachment, so the old key is never written again.
     */
    @Inject(method = "readAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("RETURN"))
    private void onReadAdditionalSaveData(CompoundTag tag, CallbackInfo info)
    {
        if (tag.contains(CarryOnData.SERIALIZATION_KEY)) {
            CarryOnData data = new CarryOnData(tag.getCompound(CarryOnData.SERIALIZATION_KEY));
            // Store without syncing: the player is still being loaded and not connected yet
            Services.PLATFORM.setCarryData((Player) (Object) this, data);
        }
    }

}
