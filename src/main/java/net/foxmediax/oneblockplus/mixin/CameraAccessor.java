
package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface CameraAccessor {

    @Invoker("setPosition")
    void oneblockplus$setPosition(Vec3 position);

    @Invoker("setRotation")
    void oneblockplus$setRotation(
            float yRot,
            float xRot,
            float roll
    );
}
