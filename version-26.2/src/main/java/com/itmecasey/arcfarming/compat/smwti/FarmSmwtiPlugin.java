package com.itmecasey.arcfarming.compat.smwti;

import com.itmecasey.arcfarming.block.FencePostBlockEntity;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.arcfarming.compat.MachineLines;
import com.itmecasey.smwti.api.CommonRegistration;
import com.itmecasey.smwti.api.ISmwtiPlugin;
import com.itmecasey.smwti.api.SmwtiPlugin;

/** Show Me What This Is finds this by its annotation, so nothing here loads without it. */
@SmwtiPlugin
public class FarmSmwtiPlugin implements ISmwtiPlugin {
    @Override
    public void register(CommonRegistration registration) {
        registration.serverBlock((tooltip, level, pos, entity, detailed) -> {
            if (entity instanceof MachineBlockEntity || entity instanceof FencePostBlockEntity) {
                MachineLines.lines(entity).forEach(tooltip::add);
            }
        });
    }
}
