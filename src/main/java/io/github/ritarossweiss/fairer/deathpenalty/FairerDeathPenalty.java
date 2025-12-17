// java
package io.github.ritarossweiss.fairer.deathpenalty;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

// 服务端
@Mod(FairerDeathPenalty.MODID)
public class FairerDeathPenalty {

    public static final String MODID = "fairer_death_penalty";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FairerDeathPenalty(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        NeoForge.EVENT_BUS.register(this);
        modEventBus.addListener(this::addCreative);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    // 任意生物死亡时会被调用
    @SubscribeEvent
    public void onPlayerDeath(LivingDeathEvent event) {
        // 不是服务端玩家不处理
        if (!(event.getEntity() instanceof ServerPlayer player))
            return;
        // 仅在开启“死亡不掉落”规则时生效
        if (!player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY))
            return;

        int roll = player.getRandom().nextInt(100) + 1;
        // 45% 经验减半
        if (roll <= 45) {
            int level = player.experienceLevel;
            int newLevel = Math.max(0, level / 2);
            player.setExperienceLevels(newLevel);
            broadcast(player, player.getGameProfile().getName() + "突然感到一阵空虚...经验减少了！");
            return;
        }
        // 45% 随机选取一件拥有耐久的装备,耐久减半
        if (roll <= 90) {
            reduceOneDurableRemainingHalf(player);
            broadcast(player, player.getGameProfile().getName() + "听到了什么东西碎裂的声音...");
            return;
        }
        // 幸运事件前的背包检查
        if (player.getInventory().getFreeSlot() == -1) {
            broadcast(player, player.getGameProfile().getName() + "的背包满了，真是贪心的人呢...");
            return;
        }
        // 2%：8个绿宝石
        if (roll <= 92) {
            give(player, new ItemStack(Items.EMERALD, 8));
            broadcast(player, player.getGameProfile().getName() + "背包里多出了绿油油的东西...");
            return;
        }
        // 2%：8个金苹果
        if (roll <= 94) {
            give(player, new ItemStack(Items.GOLDEN_APPLE, 8));
            broadcast(player, player.getGameProfile().getName() + "背包里多出了金灿灿的东西...");
            return;
        }
        // 2%：1个猫蛋
        if (roll <= 96) {
            give(player, new ItemStack(Items.CAT_SPAWN_EGG, 1));
            broadcast(player, player.getGameProfile().getName() + "姐，我不想...");
            return;
        }
        // 2%：1个狐狸蛋
        if (roll <= 98) {
            give(player, new ItemStack(Items.FOX_SPAWN_EGG, 1));
            broadcast(player, player.getGameProfile().getName() + "补给全保底，" + player.getGameProfile().getName() + "副本零掉落...");
            return;
        }
        // 99-100：2%：1个海龟壳
        give(player, new ItemStack(Items.TURTLE_HELMET, 1));
        broadcast(player, player.getGameProfile().getName() + "大人要加油啊！");
    }

    // 广播全服
    private static void broadcast(ServerPlayer player, String msg) {
        player.server.getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
    }

    // 发放物品
    private static void give(ServerPlayer player, ItemStack stack) {
        player.getInventory().placeItemBackInInventory(stack);
    }

    // 随机选取一件拥有耐久的装备，耐久减半，最低为1
    private static void reduceOneDurableRemainingHalf(ServerPlayer player) {
        java.util.List<ItemStack> candidates = new java.util.ArrayList<>();
        // 主手副手
        if (isDamageable(player.getMainHandItem())) candidates.add(player.getMainHandItem());
        if (isDamageable(player.getOffhandItem())) candidates.add(player.getOffhandItem());
        // 护甲
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = player.getItemBySlot(slot);
            if (isDamageable(s)) candidates.add(s);
        }
        // 物品背包
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            ItemStack s = player.getInventory().items.get(i);
            if (isDamageable(s)) candidates.add(s);
        }
        if (candidates.isEmpty()) return;
        ItemStack target = candidates.get(player.getRandom().nextInt(candidates.size()));
        halveRemainingDurability(target);
    }

    // 判断是否为可耐久物品
    private static boolean isDamageable(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.isDamageableItem();
    }

    // 耐久减半计算
    private static void halveRemainingDurability(ItemStack stack) {
        if (!isDamageable(stack)) return;
        int max = stack.getMaxDamage();
        int currentDamage = stack.getDamageValue();
        int remaining = Math.max(0, max - currentDamage);
        int newRemaining = Math.max(1, remaining / 2);
        int newDamage = Math.max(0, max - newRemaining);
        stack.setDamageValue(newDamage);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("HELLO FROM COMMON SETUP");
        if (Config.LOG_DIRT_BLOCK.getAsBoolean()) {
            LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));
        }
        LOGGER.info("{}{}", Config.MAGIC_NUMBER_INTRODUCTION.get(), Config.MAGIC_NUMBER.getAsInt());
        Config.ITEM_STRINGS.get().forEach((item) -> LOGGER.info("ITEM >> {}", item));
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {

    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("HELLO from server starting");
    }
}
