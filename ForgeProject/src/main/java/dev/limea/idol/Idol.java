package dev.limea.idol;

import java.util.*;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;
import static dev.limea.idol.Routine.*;

public class Idol extends Monster implements GeoEntity {
    static final int HP=2500;
    static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(Idol.class,EntityDataSerializers.INT);
    static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(Idol.class,EntityDataSerializers.LONG);
    static final EntityDataAccessor<Boolean> ENCORED=SynchedEntityData.defineId(Idol.class,EntityDataSerializers.BOOLEAN);
    static final EntityDataAccessor<Boolean> FEVER_LOCKED=SynchedEntityData.defineId(Idol.class,EntityDataSerializers.BOOLEAN);
    private final ServerBossEvent bar=new ServerBossEvent(getDisplayName(),BossEvent.BossBarColor.GREEN,BossEvent.BossBarOverlay.NOTCHED_10);
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private static final Map<Routine,RawAnimation> CLIPS=new EnumMap<>(Routine.class);
    static {
        for(Routine a:values())CLIPS.put(a,a.loop()?RawAnimation.begin().thenLoop(a.clip()):
            (a==DEATH?RawAnimation.begin().thenPlayAndHold(a.clip()):RawAnimation.begin().thenPlay(a.clip())));
    }
    private int rest=35, speech, cursor;
    private boolean giant, airborne;
    private Vec3 aim=Vec3.ZERO, origin=Vec3.ZERO;
    private UUID focus, cage;
    private static final Routine[] OPEN={DANCE_BARRAGE,BOUNCE_STEP,SHOUT_BEAM,SUMMON};
    private static final Routine[] FEVER={PRISON_CAST,SPOTLIGHT,DANCE_BARRAGE,SUMMON,SHOUT_BEAM,BOUNCE_STEP,DANCE_BARRAGE,SUMMON};
    public Idol(EntityType<? extends Monster> t,Level l){super(t,l);setPersistenceRequired();xpReward=250;}
    private boolean enemy(Entity e){
        return e instanceof LivingEntity t&&t!=this&&!(t instanceof Idol)&&!(t instanceof Fan)&&!(t instanceof Prison)&&canAttack(t);
    }
    @Override public double getAttributeValue(Attribute a){
        return a==Attributes.MAX_HEALTH?HP:super.getAttributeValue(a);
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    @Override protected void defineSynchedData(){
        super.defineSynchedData();entityData.define(ACTION,0);entityData.define(START,0L);entityData.define(ENCORED,false);entityData.define(FEVER_LOCKED,false);
    }
    Routine action(){return Routine.values()[entityData.get(ACTION)];}
    int age(){return (int)Math.max(0,level().getGameTime()-entityData.get(START));}
    boolean encore(){return entityData.get(ENCORED);}
    boolean fever(){return encore()||entityData.get(FEVER_LOCKED)||getHealth()<=getMaxHealth()*.5f;}
    void start(Routine a){
        navigation.stop();entityData.set(ACTION,a.ordinal());entityData.set(START,level().getGameTime());
        if(airborne){setNoGravity(false);airborne=false;setDeltaMovement(Vec3.ZERO);}
        if(!a.loop())playSound(Limea.CAST.get(),1,a==ENCORE?1.45f:1);
    }
    void tell(String key){
        for(ServerPlayer p:bar.getPlayers())p.displayClientMessage(Component.translatable("msg.limea."+key),true);
    }
    void fanLost(){if(speech<=0&&isAlive()){tell("fan");speech=120;}}
    @Override public void startSeenByPlayer(ServerPlayer p){super.startSeenByPlayer(p);bar.addPlayer(p);}
    @Override public void stopSeenByPlayer(ServerPlayer p){super.stopSeenByPlayer(p);bar.removePlayer(p);}
    @Override public boolean isInvulnerableTo(DamageSource s){
        return action()==ENCORE||s.getEntity()==this||s.getEntity() instanceof Fan||s.is(DamageTypes.FALL)||super.isInvulnerableTo(s);
    }
    @Override public boolean hurt(DamageSource s,float amount){
        boolean ok=super.hurt(s,amount);
        if(ok&&!level().isClientSide&&s.getEntity() instanceof LivingEntity att&&enemy(att)){
            LivingEntity cur=getTarget();
            if(cur==null||!cur.isAlive())setTarget(att);
        }
        return ok;
    }
    @Override public void die(DamageSource s){
        if(!level().isClientSide && !encore() && !isRemoved()){
            entityData.set(ENCORED,true);entityData.set(FEVER_LOCKED,true);setHealth(1);releaseCage();start(ENCORE);
            tell("encore");playSound(Limea.ENCORE.get(),3,1);return;
        }
        if(!level().isClientSide && action()!=DEATH){releaseCage();start(DEATH);bar.setProgress(0);}
        super.die(s);
    }
    @Override protected void tickDeath(){
        deathTime++;
        if(!level().isClientSide && deathTime>=DEATH.length && !isRemoved()){
            burst(Limea.STAR.get(),60);level().broadcastEntityEvent(this,(byte)60);remove(RemovalReason.KILLED);
        }
    }
    @Override protected void dropCustomDeathLoot(DamageSource s,int looting,boolean byPlayer){
        super.dropCustomDeathLoot(s,looting,byPlayer);spawnAtLocation(Limea.JEWEL.get());spawnAtLocation(Limea.MIC.get());spawnAtLocation(Items.SLIME_BALL,32);
    }
    private void burst(SimpleParticleType type,int count){
        ((ServerLevel)level()).sendParticles(type,getX(),getY()+1.25,getZ(),count,.85,.72,.85,.085);
    }
    void releaseCage(){
        if(cage!=null && level() instanceof ServerLevel l && l.getEntity(cage) instanceof Prison p)p.discard();
        cage=null;
    }
    private void track(Vec3 at){
        Vec3 d=at.subtract(position());
        float yaw=(float)Math.toDegrees(Math.atan2(-d.x,d.z));
        setYRot(yaw);setYBodyRot(yaw);setYHeadRot(yaw);
        setXRot((float)-Math.toDegrees(Math.atan2(at.y-getEyeY(),d.horizontalDistance())));
    }
    void cast(Routine a,LivingEntity p){
        focus=p.getUUID();aim=p.position();origin=position();start(a);
        if(a==PRISON_CAST||a==SPOTLIGHT)tell(a==SPOTLIGHT?"drop":"photo");
        if(a==HUG)tell("hug");
        if(a==SUMMON)giant=fever()&&Math.floorMod(cursor-1,8)==3;
    }
    private void idle(){
        if(rest>0)rest--;
        if(rest<=0){
            LivingEntity charmed=level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(18),e->enemy(e)&&Hooks.charmedBy(e,this))
              .stream().min(Comparator.comparingDouble(e->distanceToSqr(e))).orElse(null);
            if(charmed!=null){cast(HUG,charmed);return;}
        }
        LivingEntity p=getTarget();
        if(!enemy(p))return;
        track(p.getEyePosition());
        if(distanceTo(p)>7){if(tickCount%8==0)navigation.moveTo(p,1.12);}
        else navigation.stop();
        if(rest<=0&&distanceTo(p)<32){
            Routine[] pool=fever()?FEVER:OPEN;
            cast(pool[Math.floorMod(cursor++,pool.length)],p);
        }
    }
    private void jumpPath(Vec3 to,int step,int duration,double height){
        if(step==0){origin=position();airborne=true;setNoGravity(true);navigation.stop();}
        double f=(step+1.0)/duration;
        Vec3 pos=origin.lerp(to,f).add(0,4*height*f*(1-f),0);
        setDeltaMovement(Vec3.ZERO);fallDistance=0;
        move(MoverType.SELF,pos.subtract(position()));
        if(step==duration-1){setNoGravity(false);airborne=false;}
    }
    void summon(){
        int n=giant?3:1;
        if(level() instanceof ServerLevel sl)n=Math.min(n,Math.max(0,Fan.MAX_MINIONS-Fan.activeCount(sl,this)));
        for(int i=0;i<n;i++){
            double a=i*Math.PI*2/n;
            Fan f=(giant?Limea.GIANT:Limea.FAN).get().create(level());
            if(f==null)continue;
            f.moveTo(getX()+Math.sin(a)*(giant?9:3),getY()+.32,getZ()+Math.cos(a)*(giant?9:3),getYRot(),0);
            f.init(this,giant?20:4,giant?0:7);level().addFreshEntity(f);
        }
    }
    private void salvo(LivingEntity p,int t){
        Vec3 at=position().add(0,1.46,0);
        Vec3 d=p.getEyePosition().subtract(at).normalize();
        int radius=encore()?4:2;
        for(int i=-radius;i<=radius;i++){
            boolean heart=((t+i)&1)==0;
            Vec3 v=d.yRot((float)(i*.17+.08*Math.sin(t*.33))).scale(encore()?.89:.71);
            StageEffect.spawn(this,heart?Limea.HEART.get():Limea.NOTE.get(),at,v,(i+t/3&1)==0);
        }
        playSound(Limea.POP.get(),.9f,1.06f+t*.005f);
    }
    void perform(ServerLevel l,Routine a,int t,LivingEntity p){
        if(a==ENCORE){
            if(t%4==0){burst(Limea.HEART_FX.get(),9);burst(Limea.NOTE_FX.get(),8);}
            if(t>=a.length){setHealth(getMaxHealth()*.7f);start(IDLE);rest=12;cursor=0;}
            return;
        }
        if(p!=null&&a!=BODY_PRESS&&a!=BOUNCE_STEP&&a!=HUG)track(p.getEyePosition());
        switch(a){
            case DANCE_BARRAGE -> {
                if(p!=null&&t>=10&&t<=52&&(t-10)%(encore()?3:6)==0)salvo(p,t);
                if(p!=null&&t>=26&&Hooks.charmedBy(p,this)&&distanceTo(p)<=18){cast(HUG,p);return;}
            }
            case HUG -> {
                if(p==null){start(IDLE);rest=20;return;}
                if(t==1)track(p.getEyePosition());
                Vec3 pos=position().add(Vec3.directionFromRotation(0,getYRot()).scale(1.06));
                if(t<=34){
                    Vec3 dv=pos.subtract(p.position());p.setDeltaMovement(dv.scale(Math.min(.42,1.6/Math.max(.01,dv.length()))));p.hurtMarked=true;
                    if(t>=22&&dv.length()<2){p.teleportTo(pos.x,pos.y,pos.z);p.setDeltaMovement(Vec3.ZERO);}
                    if(t%3==0)burst(Limea.HEART_FX.get(),6);
                }
                if(t==35){
                    for(int i=0;i<72;i++){
                        double q=i*Math.PI/36;
                        Vec3 side=Vec3.directionFromRotation(0,getYRot()+90).scale(2.6*Math.pow(Math.sin(q),3));
                        double y=(13*Math.cos(q)-5*Math.cos(2*q)-2*Math.cos(3*q)-Math.cos(4*q))*.15;
                        l.sendParticles(Limea.HEART_FX.get(),pos.x+side.x,pos.y+2+y,pos.z+side.z,1,.01,.01,.01,0);
                    }
                    p.removeEffect(Limea.CHARM.get());l.explode(this,pos.x,pos.y+1,pos.z,7f,Level.ExplosionInteraction.NONE);
                }
            }
            case BOUNCE_STEP -> {
                int m=(t-1)%20;
                if(m==0){Vec3 d=p==null?Vec3.ZERO:p.position().subtract(position()).multiply(1,0,1);
                    aim=position().add(d.scale(Math.min(1,5/Math.max(.001,d.length()))));track(aim.add(0,1,0));}
                if(m<16)jumpPath(aim,m,16,2.7);
                if(m==15){StageEffect.spawn(this,Limea.GREEN.get(),position(),Vec3.ZERO,false);playSound(Limea.BEAT.get(),2,1);burst(Limea.GEL.get(),20);}
            }
            case SHOUT_BEAM -> {
                if(t>=12&&t<=40&&(t-12)%(encore()?3:5)==0&&p!=null){
                    Vec3 at=position().add(0,1.36,0);
                    StageEffect.spawn(this,Limea.SONIC.get(),at,p.getEyePosition().subtract(at).normalize().scale(.99),false);
                    playSound(Limea.BEAT.get(),1,1.25f);
                }
            }
            case PRISON_CAST -> {
                if(t<25)StageEffect.column(l,aim,1.36);
                if(t==25&&p!=null&&p.distanceToSqr(aim)<4){
                    Prison cell=Limea.PRISON.get().create(l);
                    if(cell!=null){cell.trap(this,p,aim);l.addFreshEntity(cell);cage=cell.getUUID();}
                }
                if(t>=40&&cage!=null){
                    if(l.getEntity(cage) instanceof Prison cell&&cell.isAlive()){
                        if(t>=100){start(BODY_PRESS);return;}
                        return;
                    }
                    cage=null;
                }
            }
            case BODY_PRESS -> {
                if(t<=28)jumpPath(aim,t-1,28,8);
                if(t==28){
                    releaseCage();burst(Limea.GEL.get(),65);playSound(Limea.BEAT.get(),2,.65f);
                    for(LivingEntity hit:l.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(3.5,2,3.5)))
                        if(enemy(hit))StageEffect.pierce(this,hit,"press",42);
                }
            }
            case SPOTLIGHT -> {
                if(t==4){
                    for(int i=0;i<(encore()?10:7);i++){
                        double theta=i*2.4,r=i==0?0:4+random.nextDouble()*6;
                        StageEffect.spawn(this,Limea.DROP.get(),aim.add(r*Math.cos(theta),0,r*Math.sin(theta)),Vec3.ZERO,false);
                    }
                }
            }
            case SUMMON -> {if(t==20){burst(Limea.STAR.get(),36);summon();}}
            default -> {}
        }
        if(t>=a.length){start(IDLE);rest=cooldown(encore(),fever(),random.nextInt(21));}
    }
    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel l)||!isAlive())return;
        if(speech>0)speech--;
        if(!entityData.get(FEVER_LOCKED)&&(encore()||getHealth()<=getMaxHealth()*.5f))entityData.set(FEVER_LOCKED,true);
        if(!hasEffect(MobEffects.REGENERATION)&&tickCount%5==0)
            addEffect(new MobEffectInstance(MobEffects.REGENERATION,-1,1,false,false));
        if(!isNoAi()){
            if(action()==IDLE)idle();
            else{
                LivingEntity p=focus!=null&&l.getEntity(focus) instanceof LivingEntity le?le:null;
                perform(l,action(),age(),p!=null&&enemy(p)&&distanceToSqr(p)<96*96?p:null);
            }
        }
        bar.setColor(encore()?BossEvent.BossBarColor.PINK:fever()?BossEvent.BossBarColor.YELLOW:BossEvent.BossBarColor.GREEN);
        bar.setProgress(Mth.clamp(getHealth()/getMaxHealth(),0,1));
        bar.setName(Component.translatable(encore()?"msg.limea.final":fever()?"msg.limea.fever":"msg.limea.open",getDisplayName(),Mth.ceil(getHealth())));
    }
    @Override public void addAdditionalSaveData(CompoundTag n){
        super.addAdditionalSaveData(n);n.putBoolean("HasEncored",encore());n.putBoolean("HasFevered",entityData.get(FEVER_LOCKED)||fever());n.putInt("StageCursor",cursor);
        n.putBoolean("EncorePlaying",action()==ENCORE);
    }
    @Override public void readAdditionalSaveData(CompoundTag n){
        super.readAdditionalSaveData(n);entityData.set(ENCORED,n.getBoolean("HasEncored"));entityData.set(FEVER_LOCKED,n.getBoolean("HasFevered")||n.getBoolean("HasEncored"));cursor=n.getInt("StageCursor");setNoGravity(false);
        if(n.getBoolean("EncorePlaying"))setHealth(getMaxHealth()*.7f);
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar c){
        c.add(new AnimationController<Idol>(this,"live",1,s->s.setAndContinue(CLIPS.get(action()==IDLE&&s.isMoving()?WALK:action()))));
    }
}
