package dev.limea.idol;

import net.minecraft.server.level.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid=Limea.ID)
public final class Hooks {
    static final SimpleChannel LINK=NetworkRegistry.newSimpleChannel(Limea.id("stage"),()->"1","1"::equals,"1"::equals);
    static int cameraId=-1;
    record Look(int id){}
    static void setup(){
        LINK.messageBuilder(Look.class,0,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((msg,b)->b.writeVarInt(msg.id())).decoder(b->new Look(b.readVarInt()))
            .consumerMainThread((msg,ctx)->cameraId=msg.id()).add();
    }
    static void charm(LivingEntity e,Idol b){
        if(!e.level().isClientSide){
            e.getPersistentData().putUUID("LimeaCharm",b.getUUID());
            e.addEffect(new MobEffectInstance(Limea.CHARM.get(),90,0));
            if(e instanceof ServerPlayer sp)LINK.send(PacketDistributor.PLAYER.with(()->sp),new Look(b.getId()));
        }
    }
    static boolean charmedBy(LivingEntity e,Idol b){
        var n=e.getPersistentData();
        return e.hasEffect(Limea.CHARM.get())&&n.hasUUID("LimeaCharm")&&n.getUUID("LimeaCharm").equals(b.getUUID());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void damage(LivingDamageEvent e){
        if(e.getSource().getEntity() instanceof LivingEntity att&&att.hasEffect(Limea.AMP.get())){
            var inst=att.getEffect(Limea.AMP.get());
            if(inst!=null){
                int lv=Math.min(inst.getAmplifier()+1,20);
                e.setAmount(e.getAmount()*(float)(1<<lv));
            }
        }
        if(e.getEntity().hasEffect(Limea.SLIME_ARMOR.get())){
            var inst=e.getEntity().getEffect(Limea.SLIME_ARMOR.get());
            if(inst!=null){
                int lv=Math.min(inst.getAmplifier()+1,20);
                e.setAmount(e.getAmount()*(float)Math.pow(0.2,lv));
            }
        }
        if(e.getEntity() instanceof Idol)e.setAmount(e.getAmount()*.25f);
    }
    @SubscribeEvent public static void jump(LivingEvent.LivingJumpEvent e){
        var mob=e.getEntity();
        if(mob.hasEffect(Limea.STICKY.get()))mob.setDeltaMovement(mob.getDeltaMovement().multiply(1,0,1));
    }
    @SubscribeEvent public static void tick(LivingEvent.LivingTickEvent e){
        var ent=e.getEntity();
        if(!(ent.level() instanceof ServerLevel sl))return;
        if(ent.hasEffect(Limea.SLIME_ARMOR.get())&&ent.tickCount%4==0){
            sl.sendParticles(Limea.GEL.get(),ent.getX(),ent.getY()+.9,ent.getZ(),3,.42,.52,.42,.02);
        }
        var n=ent.getPersistentData();
        if(!n.hasUUID("LimeaCharm"))return;
        if(!ent.hasEffect(Limea.CHARM.get())||!(sl.getEntity(n.getUUID("LimeaCharm")) instanceof Idol b)||!b.isAlive()){
            n.remove("LimeaCharm");ent.removeEffect(Limea.CHARM.get());
        }else if(ent instanceof ServerPlayer sp&&sp.tickCount%20==0){
            LINK.send(PacketDistributor.PLAYER.with(()->sp),new Look(b.getId()));
        }else if(!(ent instanceof Player)){
            var d=b.getEyePosition().subtract(ent.getEyePosition());
            float yaw=(float)Math.toDegrees(Math.atan2(-d.x,d.z));
            ent.setYRot(yaw);ent.setYBodyRot(yaw);ent.setYHeadRot(yaw);
        }
    }
    static boolean trapped(LivingEntity e){
        return !e.level().isClientSide && !e.level().getEntitiesOfClass(Prison.class,e.getBoundingBox().inflate(2),c->c.holds(e)).isEmpty();
    }
    @SubscribeEvent public static void hit(AttackEntityEvent e){
        if(!(e.getTarget() instanceof Prison)&&trapped(e.getEntity()))e.setCanceled(true);
    }
    @SubscribeEvent public static void interact(PlayerInteractEvent e){
        if(e.isCancelable()&&trapped(e.getEntity()))e.setCanceled(true);
    }
    @SubscribeEvent public static void use(LivingEntityUseItemEvent.Start e){
        if(trapped(e.getEntity()))e.setCanceled(true);
    }
}
