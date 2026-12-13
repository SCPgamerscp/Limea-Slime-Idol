package dev.limea.idol;

import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

public class StageEffect extends Projectile implements Prop {
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private static final EntityDataAccessor<Boolean> PINK=SynchedEntityData.defineId(StageEffect.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> BORN=SynchedEntityData.defineId(StageEffect.class,EntityDataSerializers.LONG);
    private final Set<UUID> hit=new HashSet<>();
    public StageEffect(EntityType<? extends StageEffect> t,Level l){super(t,l);noCulling=true;setNoGravity(true);}
    @Override protected void defineSynchedData(){entityData.define(PINK,false);entityData.define(BORN,0L);}
    static void spawn(LivingEntity owner,EntityType<StageEffect> type,Vec3 pos,Vec3 speed,boolean pink){
        StageEffect e=type.create(owner.level());if(e==null)return;
        e.setPos(pos);e.setOwner(owner);e.setDeltaMovement(speed);e.entityData.set(PINK,pink);e.entityData.set(BORN,owner.level().getGameTime());
        e.setYRot((float)Math.toDegrees(Math.atan2(-speed.x,speed.z)));e.yRotO=e.getYRot();
        owner.level().addFreshEntity(e);
    }
    boolean pink(){return entityData.get(PINK);}
    int age(){return (int)Math.max(0,level().getGameTime()-entityData.get(BORN));}
    private static boolean enemy(LivingEntity owner,Entity e){
        if(!(e instanceof LivingEntity t)||t==owner||!t.isAlive()||t instanceof Prison)return false;
        if(owner instanceof Idol b)return !(t instanceof Idol)&&!(t instanceof Fan)&&b.canAttack(t);
        if(t instanceof Fan f&&f.ownedBy(owner))return false;
        return true;
    }
    private DamageSource directSource(LivingEntity owner){
        return owner instanceof Player p?damageSources().playerAttack(p):damageSources().mobAttack(owner);
    }
    static void pierce(LivingEntity owner,LivingEntity target,String path,float amount){
        var reg=owner.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        target.hurt(new DamageSource(reg.getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE,Limea.id(path))),owner),amount);
    }
    static void column(ServerLevel l,Vec3 pos,double r){
        if(l.getGameTime()%2!=0)return;
        for(int i=0;i<16;i++){
            double a=Math.PI*i/8;
            l.sendParticles(Limea.STAR.get(),pos.x+Math.sin(a)*r,pos.y+.08,pos.z+Math.cos(a)*r,1,0,.03,0,0);
        }
        l.sendParticles(Limea.STAR.get(),pos.x,pos.y+4.8,pos.z,13,.43,3,.43,0);
    }
    static boolean contact(double dy,double top,double distance,double radius){
        return dy<.84&&top>-.12&&Math.abs(distance-radius)<.59;
    }
    @Override public void tick(){
        super.tick();
        boolean green=getType()==Limea.GREEN.get(),drop=getType()==Limea.DROP.get(),sonic=getType()==Limea.SONIC.get();
        int t=age();
        if(level().isClientSide){
            if(!green&&!drop){
                setPos(position().add(getDeltaMovement()));
                level().addParticle(sonic?Limea.NOTE_FX.get():pink()?Limea.HEART_FX.get():Limea.GEL.get(),getX(),getY(),getZ(),0,.018,0);
            }
            return;
        }
        ServerLevel l=(ServerLevel)level();
        if(t>100||!(getOwner() instanceof LivingEntity owner)||!owner.isAlive()){discard();return;}
        if(green){
            double r=.54*t;
            for(LivingEntity p:l.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(r+1,1.1,r+1))){
                double d=Math.hypot(p.getX()-getX(),p.getZ()-getZ());
                if(enemy(owner,p)&&contact(p.getY()-getY(),p.getBoundingBox().maxY-getY(),d,r)&&hit.add(p.getUUID())){
                    p.hurt(directSource(owner),18);p.knockback(.8,getX()-p.getX(),getZ()-p.getZ());
                }
            }
            if(t>=32)discard();return;
        }
        if(drop){
            if(t<45)column(l,position(),2.55);
            else if(t>=57){
                for(LivingEntity p:l.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(1.9,2,1.9)))
                    if(enemy(owner,p)&&p.distanceToSqr(this)<12.25)p.hurt(directSource(owner),32);
                l.sendParticles(Limea.GEL.get(),getX(),getY()+.4,getZ(),55,1.52,.3,1.52,.13);
                playSound(Limea.BEAT.get(),2,.74f);discard();
            }
            return;
        }
        Vec3 v=getDeltaMovement();
        if(sonic){
            for(LivingEntity p:l.getEntitiesOfClass(LivingEntity.class,getBoundingBox().expandTowards(v).inflate(.32))){
                if(enemy(owner,p)&&hit.add(p.getUUID())){
                    p.invulnerableTime=0;pierce(owner,p,"sonic",9);
                    p.push(v.x*.96,.22,v.z*.96);p.hurtMarked=true;
                }
            }
        }else{
            HitResult h=ProjectileUtil.getHitResultOnMoveVector(this,e->enemy(owner,e));
            if(h instanceof EntityHitResult er&&er.getEntity() instanceof LivingEntity p&&enemy(owner,p)){
                p.hurt(damageSources().thrown(this,owner),10);
                if(pink()){
                    if(owner instanceof Idol b)Hooks.charm(p,b);
                    else p.addEffect(new MobEffectInstance(Limea.CHARM.get(),90,0));
                }else p.addEffect(new MobEffectInstance(Limea.STICKY.get(),72,0));
            }
            if(h.getType()!=HitResult.Type.MISS){discard();return;}
        }
        setPos(position().add(v));if(t>=60)discard();
    }
    @Override protected void addAdditionalSaveData(CompoundTag n){super.addAdditionalSaveData(n);n.putLong("Born",entityData.get(BORN));n.putBoolean("Pink",pink());}
    @Override protected void readAdditionalSaveData(CompoundTag n){super.readAdditionalSaveData(n);entityData.set(BORN,n.getLong("Born"));entityData.set(PINK,n.getBoolean("Pink"));}
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
}
