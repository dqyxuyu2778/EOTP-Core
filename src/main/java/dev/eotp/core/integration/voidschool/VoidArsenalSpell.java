package dev.eotp.core.integration.voidschool;

import dev.eotp.core.EOTPCore;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.network.casting.CancelCastPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.tslat.aoa3.content.item.weapon.greatblade.AoAGreatblade;
import net.tslat.aoa3.content.item.weapon.maul.AoAMaul;
import java.util.*;

public final class VoidArsenalSpell extends AbstractSpell {
    public static final ResourceLocation ID=EOTPCore.id("void_arsenal");
    private final DefaultConfig defaults=new DefaultConfig().setMinRarity(SpellRarity.EPIC).setSchoolResource(EOTPCore.id("void")).setMaxLevel(1).setCooldownSeconds(0).build();
    private List<Item> weapons;
    private static final class Channel implements ICastData {
        final ItemStack ring;final net.minecraft.resources.ResourceKey<Level> dimension;int volley,ticks,openAt=-1;double hoverY;
        final Vec3 forward,floor;final List<VoidArsenalPortal> portals=new ArrayList<>();
        Channel(LivingEntity caster){ring=VoidRingCasting.equipped(caster);dimension=caster.level().dimension();
            forward=FrontalSalvo.direction((ServerPlayer)caster);floor=caster.position();
            hoverY=caster.getY();for(double h=.5;h<=6;h+=.5){if(!caster.level().noCollision(caster,caster.getBoundingBox().move(0,h,0)))break;hoverY=caster.getY()+h;}
        }
        public void reset(){portals.forEach(VoidArsenalPortal::close);portals.clear();}
    }
    public VoidArsenalSpell(){baseManaCost=60;manaCostPerLevel=0;baseSpellPower=8;spellPowerPerLevel=0;castTime=72000;}
    @Override public ResourceLocation getSpellResource(){return ID;}
    @Override public DefaultConfig getDefaultConfig(){return defaults;}
    @Override public CastType getCastType(){return CastType.CONTINUOUS;}
    @Override public SchoolType getSchoolType(){return VoidContent.SCHOOL.get();}
    @Override public boolean allowCrafting(){return false;}
    @Override public boolean allowLooting(){return false;}
    @Override public int getManaCost(int level){return 3*SpellRegistry.MAGIC_MISSILE_SPELL.get().getManaCost(level);}
    @Override public Optional<SoundEvent> getCastStartSound(){return Optional.empty();}
    @Override public Optional<SoundEvent> getCastFinishSound(){return Optional.empty();}
    private List<Item> weapons(){
        if(weapons==null)weapons=BuiltInRegistries.ITEM.stream().filter(item->BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("aoa3")&&(item instanceof AoAGreatblade||item instanceof AoAMaul)).toList();
        return weapons;
    }
    @Override public boolean checkPreCastConditions(Level level,int spellLevel,LivingEntity caster,MagicData magic){
        boolean ready=caster instanceof ServerPlayer p&&p.isAlive()&&!p.isSpectator()&&!p.isPassenger()&&p.containerMenu==p.inventoryMenu&&!VoidRingCasting.equipped(p).isEmpty()&&!weapons().isEmpty();
        if(!ready&&caster instanceof ServerPlayer p)p.displayClientMessage(Component.translatable("ui.eotp_core.void_arsenal_requires_ring").withStyle(ChatFormatting.RED),true);
        return ready;
    }
    @Override public void onServerPreCast(Level level,int spellLevel,LivingEntity caster,MagicData magic){
        if (caster instanceof ServerPlayer player) VoidArsenalHover.send(player, false, 0);
        magic.setAdditionalCastData(new Channel(caster));super.onServerPreCast(level,spellLevel,caster,magic);
    }
    private boolean valid(LivingEntity caster,MagicData magic){return magic!=null&&magic.getAdditionalCastData() instanceof Channel state&&caster.isAlive()&&!caster.isSpectator()&&VoidRingCasting.equipped(caster)==state.ring&&!state.ring.isEmpty()&&caster.level().dimension()==state.dimension;}
    @Override public void onServerCastTick(Level level,int spellLevel,LivingEntity caster,MagicData magic){
        if(!(caster instanceof ServerPlayer p))return;
        if(!valid(caster,magic)||p.containerMenu!=p.inventoryMenu||p.isPassenger()){CancelCastPacket.cancelCast(p,true);return;}
        Channel state=(Channel)magic.getAdditionalCastData();state.ticks++;
        var suspension=p.getEffect(VoidArsenalContent.SUSPENSION);
        if(suspension==null||suspension.getDuration()<5)p.addEffect(new net.minecraft.world.effect.MobEffectInstance(VoidArsenalContent.SUSPENSION,10,0,false,false,false));
        boolean hovering = !state.portals.isEmpty();
        if (hovering) {
            double drift = state.hoverY - p.getY();
            if (Math.abs(drift) > .10 && level.noCollision(p, p.getBoundingBox().move(0, drift, 0))) {
                p.connection.teleport(p.getX(), state.hoverY, p.getZ(), p.getYRot(), p.getXRot());
            }
            p.setDeltaMovement(p.getDeltaMovement().multiply(.35, 0, .35));
            p.resetFallDistance();
        } else if(state.ticks%2==0){
            double y=net.minecraft.util.Mth.clamp((state.hoverY-p.getY())*.3,-.32,.32);Vec3 motion=p.getDeltaMovement().multiply(.35,0,.35).add(0,y,0);
            p.setDeltaMovement(motion);p.hasImpulse=true;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
        }
        if(state.portals.isEmpty()&&(Math.abs(state.hoverY-p.getY())<.35||state.ticks>=60)){
            state.hoverY=p.getY();state.openAt=state.ticks;
            p.setDeltaMovement(p.getDeltaMovement().multiply(.35,0,.35));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
            VoidArsenalHover.send(p, true, state.hoverY);
            Vec3 right=new Vec3(state.forward.z,0,-state.forward.x),anchor=p.getEyePosition().subtract(state.forward.scale(3.8));
            Vec3 aim=state.floor.add(state.forward.scale(12));

            for(int row=0;row<VoidArsenalGeometry.ROWS;row++)for(int column=0;column<VoidArsenalGeometry.COLUMNS;column++){
                double x=VoidArsenalGeometry.horizontal(column),y=VoidArsenalGeometry.vertical(row);
                var gate=new VoidArsenalPortal(VoidArsenalContent.PORTAL.get(),level);gate.setPos(anchor.add(right.scale(x)).add(0,y,0));
                gate.initialize(p,aim,weapons().get(level.random.nextInt(weapons().size())).getDefaultInstance(),level.random.nextInt(VoidArsenalContent.PORTAL_THEMES));
                gate.scheduleOpening(VoidArsenalGeometry.openingDelay(column,row),VoidArsenalGeometry.flashColor(column,row));
                level.addFreshEntity(gate);state.portals.add(gate);
            }
        }
        // Iron still owns validation, continuous payment and cancellation. Schedule once per
        // visual wave on the same server tick hook used by the scroll ring.
        if(state.openAt<0||state.ticks-state.openAt<VoidArsenalGeometry.volleyTick(state.volley))return;
        ServerPlayer player=p;
        var salvo=new FrontalSalvo(player,state.floor,state.forward,state.volley);
        for(int i=0;i<VoidArsenalGeometry.SHOTS_PER_VOLLEY;i++){
            int index=VoidArsenalGeometry.slot(state.volley,i);
            var gate=state.portals.get(index);
            if(gate.isRemoved()||!gate.isOpen())continue;
            Vec3 aim=salvo.destination(player,salvo.fromGate(index,state.volley));
            gate.queueShot(aim,weapons().get(level.random.nextInt(weapons().size())).getDefaultInstance(),
                 getSpellPower(spellLevel,caster),level.random.nextInt(7),VoidArsenalGeometry.preFire(i),salvo);
        }
        state.volley++;
    }
    @Override public void onCast(Level level,int spellLevel,LivingEntity caster,CastSource source,MagicData magic){}
    @Override public void onServerCastComplete(Level level,int spellLevel,LivingEntity caster,MagicData magic,boolean cancelled){
        if(magic.getAdditionalCastData() instanceof Channel state)state.portals.forEach(VoidArsenalPortal::close);
        if (caster instanceof ServerPlayer player) VoidArsenalHover.send(player, false, 0);
        caster.removeEffect(VoidArsenalContent.SUSPENSION);
        if(caster.isAlive())caster.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING,120,0,false,false,false));
        super.onServerCastComplete(level,spellLevel,caster,magic,cancelled);
    }
    @Override public List<MutableComponent> getUniqueInfo(int spellLevel,LivingEntity caster){return List.of(Component.translatable("ui.eotp_core.void_arsenal_volley"),Component.translatable("ui.irons_spellbooks.damage",String.format(Locale.ROOT,"%.1f",getSpellPower(spellLevel,caster))),Component.translatable("ui.eotp_core.void_arsenal_echo"));}
}
