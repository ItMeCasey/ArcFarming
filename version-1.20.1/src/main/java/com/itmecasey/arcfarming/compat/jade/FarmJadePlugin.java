package com.itmecasey.arcfarming.compat.jade;

import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.block.FencePostBlock;
import com.itmecasey.arcfarming.block.MachineBlock;
import com.itmecasey.arcfarming.compat.MachineLines;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade finds this by its annotation; the server sends the lines and the client prints them. */
@WailaPlugin
public class FarmJadePlugin implements IWailaPlugin {
    private static final String TAG = "arcfarming_lines";

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(ServerData.INSTANCE, com.itmecasey.arcfarming.block.MachineBlockEntity.class);
        registration.registerBlockDataProvider(ServerData.INSTANCE, com.itmecasey.arcfarming.block.FencePostBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Lines.INSTANCE, MachineBlock.class);
        registration.registerBlockComponent(Lines.INSTANCE, FencePostBlock.class);
    }

    private enum ServerData implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            BlockEntity entity = accessor.getBlockEntity();
            if (entity != null) {
                ListTag lines = new ListTag();
                MachineLines.lines(entity).forEach(line -> lines.add(StringTag.valueOf(Component.Serializer.toJson(line))));
                data.put(TAG, lines);
            }
        }

        @Override
        public ResourceLocation getUid() {
            return com.itmecasey.arcfarming.Ids.of("machine_data");
        }
    }

    private enum Lines implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            for (Tag json : accessor.getServerData().getList(TAG, Tag.TAG_STRING)) {
                Component line = Component.Serializer.fromJson(json.getAsString());
                if (line != null) {
                    tooltip.add(line);
                }
            }
        }

        @Override
        public ResourceLocation getUid() {
            return com.itmecasey.arcfarming.Ids.of("machine");
        }
    }
}
