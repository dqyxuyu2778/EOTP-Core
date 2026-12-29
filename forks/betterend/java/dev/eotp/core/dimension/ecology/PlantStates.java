package dev.eotp.core.dimension.ecology;
import java.util.List;
import net.minecraft.world.level.block.state.properties.*;
public final class PlantStates {
    public static final Property<String> CACTUS_BOTTOM=new EcologicalBlock.StateNames("bottom",List.of("empty","sand","moss"));
    public static final Property<String> PENTA=new EcologicalBlock.StateNames("shape",List.of("bottom","middle","pre_bottom","pre_top","top"));
    public static final Property<String> HYDRALUX=new EcologicalBlock.StateNames("shape",List.of("flower_big_bottom","flower_big_top","flower_small_bottom","flower_small_top","roots","vine"));
    public static final IntegerProperty ROTATION=IntegerProperty.create("rotation",0,3);
    public static final BooleanProperty SMALL=BooleanProperty.create("small");
    public static final BooleanProperty TOP=BooleanProperty.create("top");
    public static final BooleanProperty IS_FLOOR=BooleanProperty.create("is_floor");
    public static final IntegerProperty SIZE=IntegerProperty.create("size",0,7);
    public static final BooleanProperty LEAF=BooleanProperty.create("leaf");
}
