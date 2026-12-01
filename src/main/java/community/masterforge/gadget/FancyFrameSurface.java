package community.masterforge.gadget;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Model states for entity rendering. The frame itself is an ItemFrame entity. */
public final class FancyFrameSurface extends Block {
    public static final EnumProperty<FancyFrame.Style> STYLE = EnumProperty.create("style", FancyFrame.Style.class);
    public static final BooleanProperty MAP = BooleanProperty.create("map");

    public FancyFrameSurface(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STYLE, FancyFrame.Style.JEWEL).setValue(MAP, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STYLE, MAP);
    }
}
