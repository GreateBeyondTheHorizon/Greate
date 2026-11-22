package electrolyte.greate.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.waterwheel.LargeWaterWheelBlockEntity;
import com.simibubi.create.content.kinetics.waterwheel.WaterWheelBlockEntity;
import electrolyte.greate.content.kinetics.base.KineticBlockEntityAccessor;
import electrolyte.greate.content.kinetics.base.KineticNetworkAccessor;
import net.createmod.catnip.data.Pair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(KineticNetwork.class)
public abstract class MixinKineticNetwork implements KineticNetworkAccessor {

    @Shadow(remap = false) public Map<KineticBlockEntity, Float> members;
    @Shadow(remap = false) public Long id;

    @Shadow(remap = false)
    public abstract void sync();

    @Unique private final Pair<Integer, Integer> greate$networkInformation = Pair.of(0,0); //first = regular WW, second = large WW

    @Inject(method = "updateFromNetwork", at = @At("HEAD"), remap = false)
    private void greate$updateFromNetwork(CallbackInfo ci, @Local(name = "be") KineticBlockEntity be) {
        ((KineticBlockEntityAccessor) be).greate$setWaterWheelCount(greate$networkInformation.getFirst());
        ((KineticBlockEntityAccessor) be).greate$setLargeWaterWheelCount(greate$networkInformation.getSecond());
    }

    @Inject(method = "add", at = @At("HEAD"), remap = false)
    private void greate$add(KineticBlockEntity be, CallbackInfo ci) {
        if(members.containsKey(be)) return;
        if(be instanceof LargeWaterWheelBlockEntity) {
            greate$networkInformation.setSecond(greate$networkInformation.getSecond() + 1);
            sync();
        } else if(be instanceof WaterWheelBlockEntity) {
            greate$networkInformation.setFirst(greate$networkInformation.getFirst() + 1);
            sync();
        }
    }

    @Inject(method = "addSilently", at = @At("HEAD"), remap = false)
    private void greate$addSilently(KineticBlockEntity be, float lastCapacity, float lastStress, CallbackInfo ci) {
        if(members.containsKey(be)) return;
        if(be instanceof LargeWaterWheelBlockEntity) {
            greate$networkInformation.setSecond(greate$networkInformation.getSecond() + 1);
            sync();
        } else if(be instanceof WaterWheelBlockEntity) {
            greate$networkInformation.setFirst(greate$networkInformation.getFirst() + 1);
            sync();
        }
    }

    @Inject(method = "remove", at = @At("HEAD"), remap = false)
    private void greate$remove(KineticBlockEntity be, CallbackInfo ci) {
        if(!members.containsKey(be)) return;
        if(be instanceof LargeWaterWheelBlockEntity) {
            greate$networkInformation.setSecond(greate$networkInformation.getSecond() - 1);
            sync();
        } else if(be instanceof WaterWheelBlockEntity) {
            greate$networkInformation.setFirst(greate$networkInformation.getFirst() - 1);
            sync();
        }
    }

    @Override
    public Pair<Integer, Integer> greate$getNetworkInfo() {
        return greate$networkInformation;
    }
}
