package dev.limea.idol;

import java.util.List;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.brewing.*;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;
import software.bernie.geckolib.GeckoLib;

@Mod(Limea.ID)
public final class Limea {
    public static final String ID = "limea";
    public static ResourceLocation id(String path) { return new ResourceLocation(ID,path); }
    static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,ID);
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final DeferredRegister<MobEffect> EFFECTS=DeferredRegister.create(ForgeRegistries.MOB_EFFECTS,ID);
    static final DeferredRegister<Potion> POTIONS=DeferredRegister.create(ForgeRegistries.POTIONS,ID);
    static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> PARTICLES=DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES,ID);
    static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,ID);
    static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,ID);

    static <T extends Entity> RegistryObject<EntityType<T>> entity(String name,EntityType.EntityFactory<T> factory,float w,float h,boolean monster) {
        return TYPES.register(name,()->EntityType.Builder.of(factory,monster?MobCategory.MONSTER:MobCategory.MISC)
            .sized(w,h).clientTrackingRange(10).updateInterval(monster?3:1).build(ID+":"+name));
    }
    static final RegistryObject<EntityType<Idol>> BOSS=entity("slime_idol",Idol::new,1.12f,2.12f,true);
    static final RegistryObject<EntityType<Fan>> FAN=entity("fan_slime",Fan::new,2.04f,2.04f,true);
    static final RegistryObject<EntityType<Fan>> GIANT=entity("giant_slime",Fan::new,2.04f,2.04f,true);
    static final RegistryObject<EntityType<Prison>> PRISON=entity("slime_prison",Prison::new,2.55f,2.8f,false);
    static final RegistryObject<EntityType<StageEffect>> HEART=entity("heart",StageEffect::new,.46f,.46f,false);
    static final RegistryObject<EntityType<StageEffect>> NOTE=entity("note",StageEffect::new,.46f,.52f,false);
    static final RegistryObject<EntityType<StageEffect>> GREEN=entity("green_ring",StageEffect::new,1,.25f,false);
    static final RegistryObject<EntityType<StageEffect>> SONIC=entity("sonic_ring",StageEffect::new,1.7f,1.7f,false);
    static final RegistryObject<EntityType<StageEffect>> DROP=entity("spotlight",StageEffect::new,3,3,false);
    static final RegistryObject<MobEffect> CHARM=EFFECTS.register("charm",()->new Debuff(0xff639e));
    static final RegistryObject<MobEffect> STICKY=EFFECTS.register("sticky",()->new Debuff(0x81e635)
        .addAttributeModifier(Attributes.MOVEMENT_SPEED,"1463afe9-dc44-4cd5-ab3c-6fac80f76492",-.75,AttributeModifier.Operation.MULTIPLY_TOTAL));
    static final RegistryObject<MobEffect> AMP=EFFECTS.register("attack_amp",()->new Buff(0xff3b30));
    static final RegistryObject<Potion> POTION_AMP_1=POTIONS.register("attack_amp",()->new Potion("attack_amp",new MobEffectInstance(AMP.get(),3600,0)));
    static final RegistryObject<Potion> POTION_AMP_2=POTIONS.register("attack_amp_2",()->new Potion("attack_amp",new MobEffectInstance(AMP.get(),3600,1)));
    static final RegistryObject<Potion> POTION_AMP_3=POTIONS.register("attack_amp_3",()->new Potion("attack_amp",new MobEffectInstance(AMP.get(),3600,2)));
    static final RegistryObject<MobEffect> SLIME_ARMOR=EFFECTS.register("slime_armor",()->new Buff(0x66e040));
    static final RegistryObject<Potion> POTION_ARMOR_1=POTIONS.register("slime_armor",()->new Potion("slime_armor",new MobEffectInstance(SLIME_ARMOR.get(),3600,0)));
    static final RegistryObject<Potion> POTION_ARMOR_2=POTIONS.register("slime_armor_2",()->new Potion("slime_armor",new MobEffectInstance(SLIME_ARMOR.get(),3600,1)));
    static final RegistryObject<Potion> POTION_ARMOR_3=POTIONS.register("slime_armor_3",()->new Potion("slime_armor",new MobEffectInstance(SLIME_ARMOR.get(),3600,2)));
    static final RegistryObject<SimpleParticleType> HEART_FX=PARTICLES.register("love",()->new SimpleParticleType(false));
    static final RegistryObject<SimpleParticleType> NOTE_FX=PARTICLES.register("melody",()->new SimpleParticleType(false));
    static final RegistryObject<SimpleParticleType> GEL=PARTICLES.register("gel",()->new SimpleParticleType(false));
    static final RegistryObject<SimpleParticleType> STAR=PARTICLES.register("spark",()->new SimpleParticleType(false));
    static final RegistryObject<Item> EGG=ITEMS.register("slime_idol_spawn_egg",()->new ForgeSpawnEggItem(BOSS,0x88de33,0xffff85,new Item.Properties()));
    static final RegistryObject<Item> JEWEL=ITEMS.register("encore_jewel",Jewel::new);
    static final RegistryObject<Item> MIC=ITEMS.register("live_mic",LiveMic::new);
    static RegistryObject<SoundEvent> sound(String s){return SOUNDS.register(s,()->SoundEvent.createVariableRangeEvent(id(s)));}
    static final RegistryObject<SoundEvent> MUSIC=sound("live"), ENCORE=sound("encore"), POP=sound("pop"), BEAT=sound("beat"), CAST=sound("cast");
    static final RegistryObject<CreativeModeTab> LIMEA_TAB=TABS.register("limea_tab",()->CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.limea.limea_tab"))
        .icon(()->new ItemStack(MIC.get()))
        .displayItems((params,out)->{
            out.accept(EGG.get());
            out.accept(MIC.get());
            out.accept(JEWEL.get());
            Item[] vessels={Items.POTION,Items.SPLASH_POTION,Items.LINGERING_POTION,Items.TIPPED_ARROW};
            Potion[] pots={POTION_AMP_1.get(),POTION_AMP_2.get(),POTION_AMP_3.get(),POTION_ARMOR_1.get(),POTION_ARMOR_2.get(),POTION_ARMOR_3.get()};
            for(Item v:vessels)for(Potion p:pots)out.accept(PotionUtils.setPotion(new ItemStack(v),p));
        }).build());

    public Limea() {
        GeckoLib.initialize();
        IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        TYPES.register(bus); ITEMS.register(bus); EFFECTS.register(bus); POTIONS.register(bus); PARTICLES.register(bus); SOUNDS.register(bus); TABS.register(bus);
        bus.addListener(this::attributes); bus.addListener(this::tabs); bus.addListener(this::commonSetup);
        Hooks.setup();
    }
    void commonSetup(FMLCommonSetupEvent e) {
        e.enqueueWork(()->{
            BrewingRecipeRegistry.addRecipe(new PotionMix(Potions.AWKWARD,Items.EMERALD,POTION_AMP_1.get()));
            BrewingRecipeRegistry.addRecipe(new PotionMix(POTION_AMP_1.get(),Items.GLOWSTONE_DUST,POTION_AMP_2.get()));
            BrewingRecipeRegistry.addRecipe(new PotionMix(POTION_AMP_2.get(),Items.GLOWSTONE_DUST,POTION_AMP_3.get()));
            BrewingRecipeRegistry.addRecipe(new PotionMix(Potions.AWKWARD,Items.SLIME_BALL,POTION_ARMOR_1.get()));
            BrewingRecipeRegistry.addRecipe(new PotionMix(POTION_ARMOR_1.get(),Items.GLOWSTONE_DUST,POTION_ARMOR_2.get()));
            BrewingRecipeRegistry.addRecipe(new PotionMix(POTION_ARMOR_2.get(),Items.GLOWSTONE_DUST,POTION_ARMOR_3.get()));
        });
    }
    static final class PotionMix implements IBrewingRecipe {
        private final Potion in,out; private final Item reagent;
        PotionMix(Potion in,Item reagent,Potion out){this.in=in;this.reagent=reagent;this.out=out;}
        @Override public boolean isInput(ItemStack s){Item it=s.getItem();return (it==Items.POTION||it==Items.SPLASH_POTION||it==Items.LINGERING_POTION)&&PotionUtils.getPotion(s)==in;}
        @Override public boolean isIngredient(ItemStack s){return s.is(reagent);}
        @Override public ItemStack getOutput(ItemStack i,ItemStack r){return isInput(i)&&isIngredient(r)?PotionUtils.setPotion(new ItemStack(i.getItem()),out):ItemStack.EMPTY;}
    }
    void tabs(BuildCreativeModeTabContentsEvent e) {
        if(e.getTabKey()==CreativeModeTabs.SPAWN_EGGS)e.accept(EGG.get());
        if(e.getTabKey()==CreativeModeTabs.TOOLS_AND_UTILITIES){e.accept(JEWEL.get());e.accept(MIC.get());}
    }
    void attributes(EntityAttributeCreationEvent e) {
        e.put(BOSS.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,Idol.HP)
            .add(Attributes.ARMOR,20).add(Attributes.ARMOR_TOUGHNESS,10).add(Attributes.ATTACK_DAMAGE,16)
            .add(Attributes.MOVEMENT_SPEED,.33).add(Attributes.KNOCKBACK_RESISTANCE,1).add(Attributes.FOLLOW_RANGE,64).build());
        e.put(FAN.get(),Mob.createMobAttributes().add(Attributes.ATTACK_DAMAGE).build());
        e.put(GIANT.get(),Mob.createMobAttributes().add(Attributes.ATTACK_DAMAGE).build());
        e.put(PRISON.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,36).build());
    }
    static final class Debuff extends MobEffect { Debuff(int c){super(MobEffectCategory.HARMFUL,c);} }
    static final class Buff extends MobEffect { Buff(int c){super(MobEffectCategory.BENEFICIAL,c);} }
    static final class Jewel extends Item {
        Jewel(){super(new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());}
        @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand hand){
            if(!l.isClientSide){
                p.removeEffect(CHARM.get());p.removeEffect(STICKY.get());
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,180,2));
                p.getCooldowns().addCooldown(this,600);p.playSound(ENCORE.get(),1,1);
            }
            return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand),l.isClientSide);
        }
    }
    static final class LiveMic extends Item {
        LiveMic(){super(new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());}
        private static int mode(ItemStack stack){
            var tag=stack.getTag();
            int m=tag!=null?tag.getInt("Mode"):0;
            return m<0||m>4?0:m;
        }
        @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand hand){
            ItemStack stack=p.getItemInHand(hand);
            if(!l.isClientSide){
                int m=mode(stack);
                if(p.isShiftKeyDown()){
                    m=(m+1)%5;
                    stack.getOrCreateTag().putInt("Mode",m);
                    p.displayClientMessage(Component.translatable("msg.limea.mic.mode",Component.translatable("msg.limea.mic."+m)),true);
                    p.playSound(CAST.get(),1,1.15f+m*.1f);
                }else{
                    Vec3 look=p.getLookAngle().normalize();
                    Vec3 eye=p.getEyePosition();
                    int cd=30;
                    switch(m){
                        case 0 -> {
                            for(int i=-2;i<=2;i++){
                                boolean heart=(i&1)==0;
                                Vec3 v=look.yRot((float)(i*.16)).scale(.95);
                                StageEffect.spawn(p,heart?HEART.get():NOTE.get(),eye.add(look.scale(.6)),v,(i&1)==0);
                            }
                            p.playSound(POP.get(),1,1.15f);cd=30;
                        }
                        case 1 -> {
                            for(int i=0;i<3;i++){
                                StageEffect.spawn(p,SONIC.get(),eye.add(look.scale(.8+i*1.3)),look.scale(1.05),false);
                            }
                            p.playSound(BEAT.get(),1.2f,1.25f);cd=50;
                        }
                        case 2 -> {
                            StageEffect.spawn(p,GREEN.get(),p.position(),Vec3.ZERO,false);
                            p.playSound(BEAT.get(),1.5f,1);cd=60;
                        }
                        case 3 -> {
                            Vec3 center=p.position().add(look.x*7,0,look.z*7);
                            StageEffect.spawn(p,DROP.get(),center,Vec3.ZERO,false);
                            for(int i=0;i<4;i++){
                                double a=i*Math.PI*.5;
                                StageEffect.spawn(p,DROP.get(),center.add(Math.cos(a)*4.5,0,Math.sin(a)*4.5),Vec3.ZERO,false);
                            }
                            p.playSound(CAST.get(),1.2f,1.1f);cd=100;
                        }
                        case 4 -> {
                            if(l instanceof ServerLevel sl&&Fan.activeCount(sl,p)>=Fan.MAX_MINIONS){
                                p.displayClientMessage(Component.translatable("msg.limea.mic.cap"),true);cd=10;
                            }else{
                                Fan f=FAN.get().create(l);
                                if(f!=null){
                                    Vec3 sp=p.position().add(look.x*2.5,.3,look.z*2.5);
                                    f.moveTo(sp.x,sp.y,sp.z,p.getYRot(),0);
                                    f.init(p,4,7);l.addFreshEntity(f);
                                }
                                p.playSound(ENCORE.get(),1.1f,1.2f);cd=160;
                            }
                        }
                    }
                    p.getCooldowns().addCooldown(this,cd);
                }
            }
            return InteractionResultHolder.sidedSuccess(stack,l.isClientSide);
        }
        @Override public void appendHoverText(ItemStack stack,Level l,List<Component> tip,TooltipFlag flag){
            int m=mode(stack);
            tip.add(Component.translatable("msg.limea.mic.mode",Component.translatable("msg.limea.mic."+m)));
            tip.add(Component.translatable("tooltip.limea.mic.hint"));
        }
    }
}
