package dev.eotp.core.compat.aurora;

import com.hollingsworth.arsnouveau.common.capability.SourceStorage;
import dev.eotp.core.compat.aurora.SourceEnchantingRecipe.Dose;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/** One physical vessel, with the normal Ars view and a typed extension. Null kind implies ordinary source. */
final class EnchantingVessel extends SourceStorage implements SpecialSourcePort {
    private final boolean output;
    private final Runnable changed;
    private final Predicate<SpecialSource> accept;
    private int special;
    private SpecialSource kind;

    EnchantingVessel(boolean output, Runnable changed, Predicate<SpecialSource> accept) {
        super(SourceEnchantingRecipe.CAPACITY,output ? 0 : SourceEnchantingRecipe.CAPACITY, SourceEnchantingRecipe.CAPACITY);
        this.output=output;
        this.changed=changed;
        this.accept=accept;
    }
    @Override public SpecialSource kind() { return kind; }
    @Override public int physicalCapacity() { return capacity; }
    @Override public int specialAmount() { return special; }
    @Override public boolean acceptsExternalSpecial() { return !output; }
    @Override public void onContentsChanged() { changed.run(); }
    Dose dose() { return Dose.of(kind,source+special); }

    @Override public int getSourceCapacity() { return special>0 ? 0 : capacity; }
    @Override public void setSource(int amount) {
        if (special>0 || output || !accept.test(null)) return;
        int before=source;
        super.setSource(amount);
        if (source!=before) onContentsChanged();
    }
    @Override public boolean canReceive() { return !output && special==0 && super.canReceive() && accept.test(null); }
    @Override public int receiveSource(int amount, boolean simulate) {
        return !output && special==0 ? super.receiveSource(amount,simulate) : 0;
    }
    @Override public int receive(SpecialSource type, long amount, boolean simulate) {
        if (output || type==null || source!=0 || (kind!=null && type!=kind) || !accept.test(type)) return 0;
        int n=(int)Math.clamp(amount,0,capacity-special);
        if (n>0 && !simulate) { kind=type; special+=n; onContentsChanged(); }
        return n;
    }
    @Override public int extract(SpecialSource type, long amount, boolean simulate) {
        if (type==null || type!=kind) return 0;
        int n=(int)Math.clamp(amount,0,special);
        if (n>0 && !simulate) {
            special-=n;
            if (special==0) kind=null;
            onContentsChanged();
        }
        return n;
    }
    void pay(Dose charge) {
        int moved=charge.special()==null ? extractSource(charge.amount(),false) : extract(charge.special(),charge.amount(),false);
        if (moved!=charge.amount()) throw new IllegalStateException("Unreserved dose");
    }
    boolean canStore(Dose value) {
        return output && (source+special==0 || kind==value.special()) && capacity-source-special>=value.amount();
    }
    void finish(Dose value) {
        if (!canStore(value)) throw new IllegalStateException("Output not reserved");
        kind=value.special();
        if (kind==null) source+=value.amount(); else special+=value.amount();
        onContentsChanged();
    }
    static void save(CompoundTag tag, String key, Dose v) {
        if (v==null) return;
        var t = new CompoundTag();
        t.putString("Id",v.id().toString());
        t.putInt("Amount",v.amount());
        tag.put(key,t);
    }
    static Dose read(CompoundTag tag, String key) {
        var t=tag.getCompound(key);
        int count=t.getInt("Amount");
        var id=ResourceLocation.tryParse(t.getString("Id"));
        if (count<1 || count>SourceEnchantingRecipe.CAPACITY || id==null ||
                !SourceEnchantingRecipe.ORDINARY.equals(id) && SpecialSource.byId(id)==null) return null;
        return new Dose(id,count);
    }
    void restore(Dose v) {
        kind=v==null ? null : v.special();
        source=v!=null && kind==null ? v.amount() : 0;
        special=v!=null && kind!=null ? v.amount() : 0;
    }
}
