package com.marrybye.fortuneores.mixins;

import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.ChunkProviderServer;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.marrybye.fortuneores.common.world.OreGenSuppressor;

/**
 * Marks the window in which {@link MixinWorld} is allowed to deny ore placements.
 *
 * <p>
 * {@code ChunkProviderServer.populate} is the one funnel every ore generator passes through: it runs the inner chunk
 * provider's population and then FML's {@code GameRegistry.generateWorld}, which drives every modded
 * {@code IWorldGenerator}. Outside of that window ore blocks are placed by players, machines and structures. The
 * MixinExtras {@link WrapMethod} wrapper always closes the window in a {@code finally} block, even if chunk population
 * throws an exception.
 */
@Mixin(ChunkProviderServer.class)
public class MixinChunkProviderServer {

    @WrapMethod(method = "populate")
    private void fortuneores$wrapPopulate(IChunkProvider provider, int chunkX, int chunkZ, Operation<Void> original) {
        OreGenSuppressor.beginWorldGen();
        try {
            original.call(provider, chunkX, chunkZ);
        } finally {
            OreGenSuppressor.endWorldGen();
        }
    }
}
