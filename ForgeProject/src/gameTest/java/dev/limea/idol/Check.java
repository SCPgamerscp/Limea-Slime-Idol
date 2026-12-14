package dev.limea.idol;
import net.minecraftforge.gametest.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.nbt.*;
@GameTestHolder("limea")
@PrefixGameTestTemplate(false)
public final class Check {
 @GameTest(template="room",timeoutTicks=180)
 public static void show(GameTestHelper h){
  Idol b=h.spawn(Limea.BOSS.get(),2,2,2);
  h.assertTrue(b.getMaxHealth()==2500 && b.getHealth()==2500,"actual health "+b.getHealth());
  b.hurt(b.damageSources().magic(),100);
  h.assertTrue(b.getHealth()==2475,"75% resistance "+b.getHealth());
  b.setHealth(1200);h.assertTrue(b.fever(),"fever");
  b.invulnerableTime=0;b.hurt(b.damageSources().magic(),100000);
  h.assertTrue(b.isAlive()&&b.encore()&&b.action()==Routine.ENCORE,"encore");
  h.runAfterDelay(61,()->{
   h.assertTrue(b.getHealth()>=1750&&b.getHealth()<1752,"70% recovery "+b.getHealth());
   h.assertTrue(b.hasEffect(MobEffects.REGENERATION),"regen");
   b.invulnerableTime=0;b.hurt(b.damageSources().magic(),100000);
   h.assertTrue(b.isDeadOrDying(),"final death");
  });
  h.runAfterDelay(119,()->{h.assertTrue(b.isRemoved(),"death cleanup");h.succeed();});
 }
 @GameTest(template="room",batch="potion_scaling")
 public static void potionScalingAboveTwenty(GameTestHelper h){
  h.assertTrue(PotionScaling.amplifyDamage(2f,20)==4_194_304f,"level 21 attack");
  h.assertTrue(PotionScaling.amplifyDamage(1f,32)==8_589_934_592f,"level 33 does not wrap a shift");
  h.assertTrue(Float.isFinite(PotionScaling.amplifyDamage(1f,255)),"highest command level stays finite");
  h.assertTrue(PotionScaling.reduceDamage(1f,20)<PotionScaling.reduceDamage(1f,19),"level 21 armor");
  h.succeed();
 }
 @GameTest(template="room",batch="splitting")
 public static void split(GameTestHelper h){
  var box=new net.minecraft.world.phys.AABB(h.absolutePos(new net.minecraft.core.BlockPos(2,2,2))).inflate(24);
  var l=h.getLevel();
  h.spawn(Limea.FAN.get(),2,2,2).init(null,4,7);
  for(int generation=0;generation<=7;generation++){
   var live=l.getEntitiesOfClass(Fan.class,box,p->!p.giant()&&p.isAlive());
   h.assertTrue(live.size()==(1<<generation),"generation "+generation+" count "+live.size());
   for(var f:live){
    h.assertTrue(f.getSize()==4&&f.getEffect(MobEffects.DAMAGE_BOOST).getAmplifier()==4,"fan stats");
    if(generation<7||f==live.get(0)){f.setHealth(0);f.remove(Entity.RemovalReason.KILLED);}else f.discard();
   }
  }
  var small=l.getEntitiesOfClass(Fan.class,box,p->p.isAlive()&&!p.giant());
  h.assertTrue(small.size()>=2&&small.size()<=4&&small.stream().allMatch(f->f.getSize()==2),"size down on eighth kill");
  small.forEach(Entity::discard);h.succeed();
 }
 @GameTest(template="room",batch="giant")
 public static void giant(GameTestHelper h){
  var f=h.spawn(Limea.GIANT.get(),2,2,2);f.init(null,20,0);
  var box=f.getBoundingBox().inflate(10);
  f.setHealth(0);f.remove(Entity.RemovalReason.KILLED);
  var kids=h.getLevel().getEntitiesOfClass(Fan.class,box,p->p.giant()&&p.isAlive());
  h.assertTrue(kids.size()>=2&&kids.size()<=4,"giant split");
  for(Fan k:kids){
   h.assertTrue(k.getSize()==10&&k.getEffect(MobEffects.REGENERATION).getAmplifier()==4&&k.getEffect(MobEffects.DAMAGE_BOOST).getAmplifier()==4,"giant inherited buffs");
   k.discard();
  }
  h.succeed();
 }
 @GameTest(template="room",batch="timer")
 public static void timer(GameTestHelper h){
  var f=h.spawn(Limea.FAN.get(),2,2,2);f.init(null,4,7);var n=new CompoundTag();f.addAdditionalSaveData(n);
  n.putInt("IdleDespawnTicks",3599);f.readAdditionalSaveData(n);f.hurt(f.damageSources().magic(),1);
  var n2=new CompoundTag();f.addAdditionalSaveData(n2);h.assertTrue(n2.getInt("IdleDespawnTicks")==0,"timer reset");
  f.readAdditionalSaveData(n);f.tick();h.assertTrue(f.isRemoved(),"despawn at 3600");h.succeed();
 }
 @GameTest(template="room",batch="effects")
 public static void effects(GameTestHelper h){
  Idol b=h.spawn(Limea.BOSS.get(),2,2,2);
  for(var ref:java.util.List.of(Limea.GREEN,Limea.DROP,Limea.NOTE,Limea.HEART,Limea.SONIC)){
   StageEffect.spawn(b,ref.get(),b.position(),net.minecraft.world.phys.Vec3.ZERO,true);
  }
  var e=h.getLevel().getEntitiesOfClass(StageEffect.class,b.getBoundingBox().inflate(2));
  h.assertTrue(e.size()==5,"effects spawn");
  for(String path:new String[]{"press","sonic"}){
   var reg=h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE);
   h.assertTrue(reg.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,Limea.id(path))).is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR),"damage "+path);
  }
  var cage=h.spawn(Limea.PRISON.get(),4,2,2);
  h.assertTrue(cage.getHealth()==36,"prison hp");
  cage.discard();b.discard();h.runAfterDelay(4,()->{h.assertTrue(e.stream().allMatch(Entity::isRemoved),"owner cleanup");h.succeed();});
 }
 @GameTest(template="room",batch="rhythm")
 public static void rhythm(GameTestHelper h){
  h.assertTrue(StageEffect.contact(0,1.8,4.5,4.32),"ground hit");
  h.assertTrue(!StageEffect.contact(.92,2.72,4.5,4.32),"jump avoidance");
  h.assertTrue(!StageEffect.contact(0,1.8,2,4.32),"behind wavefront");
  h.assertTrue(Routine.cooldown(false,false,20)==80&&Routine.cooldown(false,true,20)==52&&Routine.cooldown(true,true,20)==38,"cooldowns");
  for(Routine a:Routine.values())for(int t=0;t<a.length;t++)h.assertTrue(a.face(t)>=1&&a.face(t)<=60,"face ID");
  h.succeed();
 }
 @GameTest(template="room",batch="live")
 public static void live(GameTestHelper h){
  var l=h.getLevel();var p=h.makeMockSurvivalPlayer();var b=h.spawn(Limea.BOSS.get(),2,2,2);
  p.setPos(b.position().add(0,0,3));
  var box=b.getBoundingBox().inflate(20);
  b.cast(Routine.DANCE_BARRAGE,p);b.perform(l,Routine.DANCE_BARRAGE,10,p);
  var projectiles=l.getEntitiesOfClass(StageEffect.class,box);
  h.assertTrue(projectiles.size()==5&&projectiles.stream().anyMatch(StageEffect::pink)&&projectiles.stream().anyMatch(v->!v.pink()),"salvo");
  projectiles.forEach(Entity::discard);
  b.cast(Routine.SHOUT_BEAM,p);b.perform(l,Routine.SHOUT_BEAM,12,p);
  b.cast(Routine.BOUNCE_STEP,p);
  for(int i=1;i<=59;i++)b.perform(l,Routine.BOUNCE_STEP,i,p);
  h.assertTrue(l.getEntitiesOfClass(StageEffect.class,box).stream().filter(v->v.getType()==Limea.GREEN.get()).count()==3,"triple bounce");
  h.assertTrue(l.getEntitiesOfClass(StageEffect.class,box).stream().anyMatch(v->v.getType()==Limea.SONIC.get()),"shout");
  b.cast(Routine.SPOTLIGHT,p);b.perform(l,Routine.SPOTLIGHT,4,p);
  h.assertTrue(l.getEntitiesOfClass(StageEffect.class,box).stream().filter(v->v.getType()==Limea.DROP.get()).count()==7,"spotlights");
  b.cast(Routine.PRISON_CAST,p);b.perform(l,Routine.PRISON_CAST,25,p);
  h.assertTrue(Hooks.trapped(p),"capture");b.perform(l,Routine.PRISON_CAST,100,p);
  h.assertTrue(b.action()==Routine.BODY_PRESS,"press followup");b.releaseCage();
  h.assertTrue(!Hooks.trapped(p),"release");b.discard();
  l.getEntitiesOfClass(StageEffect.class,box).forEach(Entity::discard);h.succeed();
 }
 @GameTest(template="room",batch="autograph")
 public static void autograph(GameTestHelper h){
  var l=h.getLevel();var b=h.spawn(Limea.BOSS.get(),2,2,2);var p=h.makeMockSurvivalPlayer();
  p.setPos(b.position().add(0,0,2));var box=b.getBoundingBox().inflate(18);
  b.cast(Routine.SUMMON,p);b.perform(l,Routine.SUMMON,20,p);
  h.assertTrue(l.getEntitiesOfClass(Fan.class,box).size()==1,"1 fan");
  l.getEntitiesOfClass(Fan.class,box).forEach(Entity::discard);
  b.setHealth(1000);CompoundTag n=new CompoundTag();b.addAdditionalSaveData(n);n.putInt("StageCursor",4);b.readAdditionalSaveData(n);
  b.cast(Routine.SUMMON,p);b.perform(l,Routine.SUMMON,20,p);
  h.assertTrue(l.getEntitiesOfClass(Fan.class,box,f->f.getSize()==20&&f.giant()).size()==3,"3 giant slimes");
  l.getEntitiesOfClass(Fan.class,box).forEach(Entity::discard);
  var pos=b.blockPosition().below();var block=net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();l.setBlockAndUpdate(pos,block);
  b.cast(Routine.HUG,p);b.perform(l,Routine.HUG,35,p);
  h.assertTrue(l.getBlockState(pos).equals(block),"preserve stage");b.discard();h.succeed();
 }
}
