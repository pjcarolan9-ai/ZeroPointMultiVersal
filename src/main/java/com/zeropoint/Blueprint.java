package com.zeropoint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import java.io.DataInputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** A structure stored block by block in data/zeropoint/builds, placed a little at a time. */
final class Blueprint {
    private static final Map<String, Blueprint> loaded = new HashMap<>();
    private int radius, height;
    private BlockState[] palette;
    private short[] pos;
    private byte[] type;

    static Blueprint get(String name) { return loaded.computeIfAbsent(name, Blueprint::read); }

    private static Blueprint read(String name) {
        String path = "/data/zeropoint/builds/" + name + ".bin";
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(Blueprint.class.getResourceAsStream(path)))) {
            Blueprint b = new Blueprint();
            b.radius = in.readUnsignedShort();
            b.height = in.readUnsignedShort();
            b.palette = new BlockState[in.readUnsignedShort()];
            for (int i = 0; i < b.palette.length; i++) b.palette[i] = parse(in.readUTF());
            int count = in.readInt();
            b.pos = new short[count * 3];
            b.type = new byte[count];
            for (int i = 0; i < count; i++) {
                for (int k = 0; k < 3; k++) b.pos[i * 3 + k] = in.readShort();
                b.type[i] = in.readByte();
            }
            return b;
        } catch (Exception e) {
            throw new IllegalStateException("Cannot read blueprint " + name, e);
        }
    }

    /** Reads "minecraft:name" or "minecraft:name[key=value]". */
    private static BlockState parse(String text) {
        int bracket = text.indexOf('[');
        String id = bracket < 0 ? text : text.substring(0, bracket);
        BlockState state = BuiltInRegistries.BLOCK.get(new ResourceLocation(id)).defaultBlockState();
        if (state.getBlock() instanceof LeavesBlock) state = state.setValue(LeavesBlock.PERSISTENT, true);
        if (bracket >= 0) {
            String[] pair = text.substring(bracket + 1, text.length() - 1).split("=");
            Property<?> property = state.getBlock().getStateDefinition().getProperty(pair[0]);
            if (property != null) state = with(state, property, pair[1]);
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
        return property.getValue(value).map(v -> state.setValue(property, v)).orElse(state);
    }

    /**
     * Continues from "step": first clears the air above the site, then places the blocks from the ground up.
     * Returns the new step, or -1 once finished.
     */
    int build(ServerLevel level, BlockPos origin, int step) {
        int width = radius * 2 + 1, clear = width * width * height;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int changed = 0, seen = 0;
        while (changed < 2500 && seen < 30000) {
            BlockState want;
            if (step < clear) {
                int x = step % width - radius, z = step / width % width - radius, y = step / (width * width) + 1;
                p.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                want = x * x + z * z <= radius * radius ? Blocks.AIR.defaultBlockState() : null;
            } else {
                int i = step - clear;
                if (i >= type.length) return -1;
                p.set(origin.getX() + pos[i * 3], origin.getY() + pos[i * 3 + 1], origin.getZ() + pos[i * 3 + 2]);
                want = palette[type[i] & 255];
            }
            step++;
            seen++;
            if (want != null && level.getBlockState(p) != want) {
                level.setBlock(p, want, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                changed++;
            }
        }
        return step;
    }
}
