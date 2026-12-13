package dev.limea.idol;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animation.*;

public interface Prop extends GeoEntity {
    RawAnimation IDLE=RawAnimation.begin().thenLoop("idle");
    @Override default void registerControllers(AnimatableManager.ControllerRegistrar c){
        c.add(new AnimationController<Prop>(this,"loop",0,s->s.setAndContinue(IDLE)));
    }
}
