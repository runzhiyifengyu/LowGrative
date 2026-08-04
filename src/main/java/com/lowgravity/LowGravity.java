package com.lowgravity;

import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(LowGravity.MOD_ID)
public class LowGravity {
    public static final String MOD_ID = "lowgravity";
    public static final Logger LOGGER = LoggerFactory.getLogger(LowGravity.MOD_ID);

    public LowGravity() {
        LOGGER.info("Low Gravity mod initialized!");
    }
}
