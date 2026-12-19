package ru.containmentprotocol.block;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;

public class FacilityEmergencyLightBlock extends Block {
    public static final BooleanProperty EMERGENCY = BooleanProperty.of("emergency");

    public FacilityEmergencyLightBlock(AbstractBlock.Settings settings) {
        super(settings.luminance(state -> state.get(EMERGENCY) ? 15 : 0));
        setDefaultState(getStateManager().getDefaultState().with(EMERGENCY, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(EMERGENCY);
    }
}