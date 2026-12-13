package dev.limea.idol;

import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

public class Prison extends PathfinderMob implements Prop {
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private UUID owner, captive;
    public Prison(EntityType<? extends PathfinderMob> type,Level l){
        super(type,l);setNoAi(true);setNoGravity(true);setPersistenceRequired();
    }
    public void trap(Idol b,LivingEntity victim,Vec3 pos){
        owner=b.getUUID();captive=victim.getUUID();setPos(pos);
        victim.stopRiding();victim.stopUsingItem();
        if(victim instanceof Player p)p.displayClientMessage(Component.translatable("msg.limea.escape"),true);
    }
    boolean holds(LivingEntity e){return e.getUUID().equals(captive)&&isAlive();}
    @Override public boolean isPushable(){return false;}
    @Override public void push(Entity other){}
    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel l)||!isAlive())return;
        LivingEntity v=captive!=null&&l.getEntity(captive) instanceof LivingEntity le?le:null;
        boolean skip=v instanceof Player p&&(p.isCreative()||p.isSpectator());
        if(tickCount>115||v==null||!v.isAlive()||skip||owner==null||
            !(l.getEntity(owner) instanceof Idol b)||!b.isAlive()||
            (b.action()!=Routine.PRISON_CAST&&b.action()!=Routine.BODY_PRESS)){discard();return;}
        v.setDeltaMovement(Vec3.ZERO);v.fallDistance=0;
        if(v.distanceToSqr(this)>.012)v.teleportTo(getX(),getY(),getZ());
        if(v instanceof Player p&&p.isShiftKeyDown()&&tickCount%10==0)hurt(damageSources().playerAttack(p),6);
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
}
