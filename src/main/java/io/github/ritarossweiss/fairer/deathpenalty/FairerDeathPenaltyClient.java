package io.github.ritarossweiss.fairer.deathpenalty;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

// 客户端
@Mod(value = FairerDeathPenalty.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = FairerDeathPenalty.MODID, value = Dist.CLIENT)
public class FairerDeathPenaltyClient {
    public FairerDeathPenaltyClient(ModContainer container) {

    }
    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        FairerDeathPenalty.LOGGER.info("FairerDeathPenalty 客户端初始化");
        FairerDeathPenalty.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
    }
}
