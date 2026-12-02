package com.omnimine.block;

import com.omnimine.OmniConfig;
import com.omnimine.enchant.InventoryBreakerEnchantment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * L'oeuf special (l'oeuf du dragon mine avec la pioche en bedrock). Pose, il couve : toutes les quelques ticks il se
 * fissure un peu plus (les fissures de minage vanilla, 10 etapes), puis il eclot et une pioche en bois enchantee
 * Inventory Breaker en sort. Il ne se teleporte jamais.
 */
public class SpecialEggBlock extends Block {
    /** Etape de la couvee : 0 = intact, 9 = sur le point d'eclore (c'est aussi l'etape de fissures affichee). */
    public static final IntegerProperty HATCH = IntegerProperty.create("hatch", 0, 9);

    private static final VoxelShape SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 16.0D, 15.0D);
    private static final int STAGES = 10;

    public SpecialEggBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(HATCH, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HATCH);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Duree d'une etape, en ticks (la couvee entiere dure eggHatchSeconds). */
    private static int stepTicks() {
        return Math.max(2, OmniConfig.EGG_HATCH_SECONDS.get() * 20 / STAGES);
    }

    /** Identifiant (negatif : jamais celui d'un joueur) sous lequel les fissures de cet oeuf sont envoyees. */
    private static int breakerId(BlockPos pos) {
        return Integer.MIN_VALUE + (pos.hashCode() & 0x3FFFFFFF);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, level, pos, oldState, moving);
        if (!level.isClientSide && !oldState.is(this)) {
            level.scheduleTick(pos, this, stepTicks());
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!level.isClientSide && !newState.is(this)) {
            level.destroyBlockProgress(breakerId(pos), pos, -1);
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int stage = state.getValue(HATCH);
        Vec3 c = Vec3.atCenterOf(pos);
        if (stage >= STAGES - 1) {
            hatch(level, pos, c);
            return;
        }
        int next = stage + 1;
        level.setBlock(pos, state.setValue(HATCH, next), 3);
        level.destroyBlockProgress(breakerId(pos), pos, next);
        level.playSound(null, pos, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 1.0F + next * 0.1F,
                0.6F + next * 0.07F);
        level.sendParticles(ParticleTypes.PORTAL, c.x, c.y, c.z, 8 + next * 3, 0.35D, 0.45D, 0.35D, 0.35D);
        if (next >= 5) {
            level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, next, 0.3D, 0.4D, 0.3D, 0.02D);
        }
        level.scheduleTick(pos, this, stepTicks());
    }

    /** L'oeuf eclot : flash, souffle de dragon, et la pioche en bois jaillit. */
    private static void hatch(ServerLevel level, BlockPos pos, Vec3 c) {
        level.destroyBlockProgress(breakerId(pos), pos, -1);
        level.removeBlock(pos, false);
        level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 1.6F, 0.7F);
        level.playSound(null, pos, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.BLOCKS, 2.0F, 1.1F);
        level.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 6, 0.4D, 0.4D, 0.4D, 0.0D);
        level.sendParticles(ParticleTypes.DRAGON_BREATH, c.x, c.y, c.z, 90, 0.5D, 0.5D, 0.5D, 0.12D);
        level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 70, 0.4D, 0.6D, 0.4D, 0.25D);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 80, 0.3D, 0.3D, 0.3D, 0.6D);
        ItemEntity pick = new ItemEntity(level, c.x, c.y + 0.1D, c.z, InventoryBreakerEnchantment.pickaxe());
        pick.setDeltaMovement(0.0D, 0.42D, 0.0D);
        pick.setUnlimitedLifetime();
        pick.setGlowingTag(true);
        level.addFreshEntity(pick);
    }
}
