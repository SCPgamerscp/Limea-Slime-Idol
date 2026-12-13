package dev.limea.idol;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

public class Fan extends Slime implements Prop {
    static final int MAX_MINIONS=100;
    static int activeCount(ServerLevel l,Entity ref){
        return l.getEntitiesOfClass(Fan.class,ref.getBoundingBox().inflate(128),f->f.isAlive()&&!f.isDeadOrDying()&&!f.isRemoved()).size();
    }
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private UUID singer;
    private int splits=7,idle;
    private boolean split;
    public Fan(EntityType<? extends Slime> t,Level level){super(t,level);setPersistenceRequired();}
    boolean giant(){return getType()==Limea.GIANT.get();}
    boolean ownedBy(Entity e){return e!=null&&singer!=null&&singer.equals(e.getUUID());}
    private boolean ally(Entity e){
        if(e==null)return false;
        if(ownedBy(e))return true;
        if(e instanceof Fan f)return singer==null?f.singer==null:singer.equals(f.singer);
        if(e instanceof Idol)return singer==null;
        return false;
    }
    void init(LivingEntity master,int size,int remaining){
        if(master!=null)singer=master.getUUID();
        setSize(size,true);splits=remaining;buff();
    }
    void buff(){
        if(!hasEffect(MobEffects.DAMAGE_BOOST))addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,-1,4,false,false));
        if(giant()&&!hasEffect(MobEffects.REGENERATION))addEffect(new MobEffectInstance(MobEffects.REGENERATION,-1,4,false,false));
    }
    @Override public boolean canAttack(LivingEntity target){
        return !ally(target)&&super.canAttack(target);
    }
    @Override public void setTarget(LivingEntity target){
        super.setTarget(ally(target)?null:target);
    }
    @Override public void tick(){
        super.tick();
        if(level() instanceof ServerLevel l&&isAlive()){
            if(tickCount%20==1)buff();
            if(!giant()&&++idle>=3600)discard();
            LivingEntity cur=getTarget();
            if(ally(cur))setTarget(null);
            Entity master=singer!=null?l.getEntity(singer):null;
            if(master instanceof Idol boss&&boss.isAlive()){
                LivingEntity bt=boss.getTarget();
                if(bt!=null&&bt.isAlive()&&!ally(bt)&&canAttack(bt)&&cur!=bt)setTarget(bt);
            }else if(master instanceof Player p&&p.isAlive()){
                LivingEntity pt=p.getLastHurtMob();
                if(pt!=null&&pt.isAlive()&&!ally(pt)&&canAttack(pt)){
                    if(cur!=pt)setTarget(pt);
                }else if(cur==null||!cur.isAlive()){
                    Monster near=l.getEntitiesOfClass(Monster.class,getBoundingBox().inflate(16),m->m.isAlive()&&!ally(m)&&canAttack(m))
                        .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
                    if(near!=null)setTarget(near);
                }
            }
        }
    }
    @Override public void push(Entity e){
        super.push(e);
        if(!level().isClientSide&&e instanceof LivingEntity target&&!(target instanceof Player)&&!ally(target)&&target==getTarget()&&isDealsDamage()){
            dealDamage(target);
        }
    }
    @Override public boolean hurt(DamageSource s,float n){
        if(ally(s.getEntity()))return false;
        boolean ok=super.hurt(s,n);if(ok)idle=0;return ok;
    }
    @Override public void remove(RemovalReason reason){
        if(level() instanceof ServerLevel l && isDeadOrDying()&&!split&&!isRemoved()){
            split=true;
            Entity master=singer!=null?l.getEntity(singer):null;
            if(!giant()&&master instanceof Idol boss)boss.fanLost();
            int size=getSize();boolean same=!giant()&&splits>0;
            int room=Math.max(0,MAX_MINIONS-activeCount(l,this));
            int count=Math.min(room,same?2:size>1?2+random.nextInt(3):0);
            for(int i=0;i<count;i++){
                Fan child=(giant()?Limea.GIANT:Limea.FAN).get().create(l);
                if(child==null)continue;
                double theta=i*2*Math.PI/count;
                child.moveTo(getX()+Math.sin(theta)*size*.23,getY()+.45,getZ()+Math.cos(theta)*size*.23,random.nextFloat()*360,0);
                child.singer=singer;
                child.init(master instanceof LivingEntity le?le:null,same?size:size/2,same?splits-1:0);
                l.addFreshEntity(child);
            }
            if(size>1)setSize(1,false);
        }
        super.remove(reason);
    }
    @Override public void addAdditionalSaveData(CompoundTag n){
        super.addAdditionalSaveData(n);n.putInt("SameSizeSplitsLeft",splits);n.putInt("IdleDespawnTicks",idle);
        if(singer!=null)n.putUUID("Singer",singer);
    }
    @Override public void readAdditionalSaveData(CompoundTag n){
        super.readAdditionalSaveData(n);if(n.contains("SameSizeSplitsLeft"))splits=n.getInt("SameSizeSplitsLeft");
        idle=n.getInt("IdleDespawnTicks");if(n.hasUUID("Singer"))singer=n.getUUID("Singer");
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
}
