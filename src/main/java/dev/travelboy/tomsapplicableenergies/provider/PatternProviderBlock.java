package dev.travelboy.tomsapplicableenergies.provider;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;
import com.tom.storagemod.block.IInventoryCable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A Tom's Simple Storage node: joins the cable network like a terminal and faces the machine it fills. It always faces
 * the block it was placed against (arrows on its sides point there). Cables connect on every side except the front.
 */
public class PatternProviderBlock extends BaseEntityBlock implements IInventoryCable {
	public static final DirectionProperty FACING = BlockStateProperties.FACING;
	/** What the provider's patterns do, shown on the back of the block. */
	public static final EnumProperty<ProviderMode> MODE = EnumProperty.create("mode", ProviderMode.class);
	public static final MapCodec<PatternProviderBlock> CODEC = simpleCodec(PatternProviderBlock::new);

	public PatternProviderBlock(Properties props) {
		super(props);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MODE, ProviderMode.NONE));
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, MODE);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		// always face the block that was clicked (sneaking or not): that is the machine it fills
		Direction face = ctx.getClickedFace().getOpposite();
		return defaultBlockState().setValue(FACING, face);
	}

	@Override
	public boolean canConnectFrom(BlockState state, Direction dir) {
		return dir != state.getValue(FACING);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rot) {
		return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof PatternProviderBlockEntity be && player instanceof ServerPlayer sp) {
			sp.openMenu(be, buf -> buf.writeBlockPos(pos));
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	@Nullable
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PatternProviderBlockEntity(pos, state);
	}

	@Override
	@Nullable
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (level.isClientSide)
			return null;
		return createTickerHelper(type, ProviderContent.PROVIDER_BE.get(), (l, p, s, be) -> be.serverTick());
	}
}
