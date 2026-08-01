package com.lowgravity;

import com.lowgravity.client.FlightController;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(LowGravity.MOD_ID)
public class LowGravity {
    public static final String MOD_ID = "lowgravity";
    public static final Logger LOGGER = LoggerFactory.getLogger(LowGravity.MOD_ID);

    public LowGravity(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("Low Gravity mod initialized!");
        
        // 仅在客户端注册事件
        if (FMLEnvironment.dist == Dist.CLIENT) {
            NeoForge.EVENT_BUS.addListener(this::onClientTick);
        }
    }
    
    private void onClientTick(ClientTickEvent.Post event) {
        // FlightController.tick() 会在 mixin 中调用
        // 这里只是作为备用事件处理点
    }
}
