package dev.limea.idol;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;


@Mod.EventBusSubscriber(modid=Limea.ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class StageClient {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(Limea.BOSS.get(),ctx->new Render<Idol>(ctx,"slime_idol"));
        e.registerEntityRenderer(Limea.FAN.get(),ctx->new Render<Fan>(ctx,"fan_slime"));
        e.registerEntityRenderer(Limea.GIANT.get(),ctx->new Render<Fan>(ctx,"giant_slime"));
        e.registerEntityRenderer(Limea.PRISON.get(),ctx->new Render<Prison>(ctx,"slime_prison"));
        e.registerEntityRenderer(Limea.HEART.get(),ctx->new Render<StageEffect>(ctx,"heart"));
        e.registerEntityRenderer(Limea.NOTE.get(),ctx->new Render<StageEffect>(ctx,"note"));
        e.registerEntityRenderer(Limea.SONIC.get(),ctx->new Render<StageEffect>(ctx,"sonic_ring"));
        e.registerEntityRenderer(Limea.GREEN.get(),ctx->new Render<StageEffect>(ctx,"green_ring"));
        e.registerEntityRenderer(Limea.DROP.get(),ctx->new Render<StageEffect>(ctx,"spotlight"));
    }
    @SubscribeEvent public static void particles(RegisterParticleProvidersEvent e){
        for(var ref:java.util.List.of(Limea.HEART_FX,Limea.NOTE_FX,Limea.GEL,Limea.STAR))
            e.registerSpriteSet(ref.get(),sprites->(opt,level,x,y,z,vx,vy,vz)->new Glitter(level,x,y,z,vx,vy,vz,sprites));
    }
    static class Glitter extends TextureSheetParticle {
        Glitter(ClientLevel l,double x,double y,double z,double vx,double vy,double vz,SpriteSet sprites){
            super(l,x,y,z);pickSprite(sprites);xd=vx;yd=vy+.022;zd=vz;hasPhysics=false;quadSize=.105f+random.nextFloat()*.092f;lifetime=14+random.nextInt(12);
        }
        @Override public void tick(){super.tick();alpha=Math.max(0,1-(float)age/lifetime);roll+=.035f;oRoll=roll-.035f;}
        @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
        @Override protected int getLightColor(float f){return 0xf000f0;}
    }
    static final class Model<T extends Entity & GeoEntity> extends GeoModel<T>{
        private final String name;
        Model(String name){this.name=name;}
        @Override public ResourceLocation getTextureResource(T e){
            String tint=(name.equals("heart")||name.equals("note"))&&e instanceof StageEffect fx&&!fx.pink()?"_blue":"";
            return Limea.id("textures/entity/"+name+tint+".png");
        }
        @Override public ResourceLocation getModelResource(T e){return Limea.id("geo/"+name+".geo.json");}
        @Override public ResourceLocation getAnimationResource(T e){return Limea.id("animations/"+name+".animation.json");}
        @Override public RenderType getRenderType(T e,ResourceLocation t){
            return e instanceof Idol||e instanceof Fan?RenderType.entityCutoutNoCull(t):RenderType.entityTranslucent(t);
        }
        @Override public void setCustomAnimations(T e,long id,AnimationState<T> state){
            if(e instanceof Idol b){
                Routine action=b.action();
                int face=action==Routine.IDLE&&state.isMoving()?4:action.face(b.age());
                for(int i=1;i<=60;i++){
                    boolean hide=face!=i;
                    getBone("expr_"+i).ifPresent(bone->bone.setHidden(hide));
                }
            }else if(e instanceof StageEffect fx){
                float time=fx.age()+state.getPartialTick();
                if(name.equals("green_ring")){
                    float scale=Math.max(.05f,.54f*time);
                    getBone("root").ifPresent(bone->{bone.setScaleX(scale);bone.setScaleZ(scale);});
                }
                if(name.equals("spotlight")){
                    getBone("beam").ifPresent(bone->bone.setHidden(time>=45));
                    getBone("blob").ifPresent(bone->{bone.setHidden(time<45);bone.setPosY(16*12*Math.max(0,1-(time-45)*(time-45)/144));});
                }
            }
        }
    }
    static final class Render<T extends Entity & GeoEntity> extends GeoEntityRenderer<T>{
        Render(EntityRendererProvider.Context c,String n){super(c,new Model<T>(n));}
        @Override protected float getDeathMaxRotation(T e){return 0;}
        @Override protected void applyRotations(T e,PoseStack stack,float age,float yaw,float partial){
            super.applyRotations(e,stack,age,yaw,partial);
            if(e instanceof Fan fan){
                float s=fan.getSize()*.52f;stack.scale(s,s,s);
            }
        }
    }
    static final class Live extends AbstractTickableSoundInstance {
        final Idol singer;
        Live(Idol b){
            super(Limea.MUSIC.get(),SoundSource.MUSIC,RandomSource.create());singer=b;
            looping=true;relative=true;attenuation=SoundInstance.Attenuation.NONE;volume=.56f;
        }
        @Override public void tick(){
            var p=Minecraft.getInstance().player;
            if(p==null||singer.isRemoved()||!singer.isAlive()||singer.level()!=p.level()||p.distanceTo(singer)>56)stop();
            else pitch=singer.encore()?1.12f:singer.fever()?1.055f:1;
        }
    }
    @Mod.EventBusSubscriber(modid=Limea.ID,value=Dist.CLIENT)
    public static final class Frame {
        static Live current;
        @SubscribeEvent public static void input(MovementInputUpdateEvent e){
            if(e.getEntity().hasEffect(Limea.STICKY.get()))e.getInput().jumping=false;
        }
        @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
            if(e.phase!=TickEvent.Phase.END)return;
            var mc=Minecraft.getInstance();var p=mc.player;
            if(p==null||mc.level==null){current=null;Hooks.cameraId=-1;return;}
            if(p.hasEffect(Limea.STICKY.get()))p.setJumping(false);
            if(!mc.isPaused()&&p.tickCount%4==0){
                for(var other:mc.level.players()){
                    if(other.distanceToSqr(p)>48*48)continue;
                    if(other.hasEffect(Limea.CHARM.get()))mc.level.addParticle(Limea.HEART_FX.get(),other.getRandomX(.9),other.getY()+1.8,other.getRandomZ(.9),0,.05,0);
                    if(other.hasEffect(Limea.STICKY.get()))mc.level.addParticle(Limea.GEL.get(),other.getRandomX(.85),other.getY()+.08,other.getRandomZ(.85),0,.02,0);
                }
            }
            if(p.tickCount%20==0&&(current==null||current.isStopped()||!mc.getSoundManager().isActive(current))){
                for(Idol b:mc.level.getEntitiesOfClass(Idol.class,p.getBoundingBox().inflate(44),b->b.isAlive()&&b.distanceTo(p)<44)){
                    current=new Live(b);mc.getSoundManager().play(current);break;
                }
            }
        }
        @SubscribeEvent public static void look(TickEvent.RenderTickEvent event){
            if(event.phase!=TickEvent.Phase.START)return;
            var mc=Minecraft.getInstance();var p=mc.player;
            if(p==null||mc.level==null||!p.hasEffect(Limea.CHARM.get()))return;
            if(mc.level.getEntity(Hooks.cameraId) instanceof Idol b&&b.isAlive()){
                Vec3 d=b.getEyePosition(event.renderTickTime).subtract(p.getEyePosition(event.renderTickTime));
                p.setYRot((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
                p.setXRot((float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance())));
                p.yRotO=p.getYRot();p.xRotO=p.getXRot();
            }
        }
    }
}
