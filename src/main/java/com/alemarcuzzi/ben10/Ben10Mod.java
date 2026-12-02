package com.alemarcuzzi.ben10;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.Minecraft;
import net.minecraft.client.util.InputMappings;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.eventbus.api.EventPriority;
import org.lwjgl.glfw.GLFW;

import java.util.function.Supplier;
import java.util.UUID;
import java.util.Optional;
import net.minecraftforge.fml.network.NetworkDirection;

@Mod(Ben10Mod.MODID)
public class Ben10Mod {
    public static final String MODID = "ben10";
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MODID, "main"), () -> PROTOCOL,
            PROTOCOL::equals, PROTOCOL::equals);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final RegistryObject<Item> OMNITRIX = ITEMS.register("omnitrix",
            () -> new OmnitrixItem(new Item.Properties().stacksTo(1).tab(ItemGroup.TAB_TOOLS)));
    public static final RegistryObject<Item> HEATBLAST_FIGURE = ITEMS.register("heatblast_figure", () -> new Item(new Item.Properties().tab(ItemGroup.TAB_DECORATIONS)));
    public static final RegistryObject<Item> FOUR_ARMS_FIGURE = ITEMS.register("four_arms_figure", () -> new Item(new Item.Properties().tab(ItemGroup.TAB_DECORATIONS)));
    public static final RegistryObject<Item> DIAMONDHEAD_FIGURE = ITEMS.register("diamondhead_figure", () -> new Item(new Item.Properties().tab(ItemGroup.TAB_DECORATIONS)));
    public static final RegistryObject<Item> XLR8_FIGURE = ITEMS.register("xlr8_figure", () -> new Item(new Item.Properties().tab(ItemGroup.TAB_DECORATIONS)));
    public static final RegistryObject<Item> WILDMUTT_FIGURE = ITEMS.register("wildmutt_figure", () -> new Item(new Item.Properties().tab(ItemGroup.TAB_DECORATIONS)));
    public static final RegistryObject<Item> GREY_MATTER_FIGURE = ITEMS.register("grey_matter_figure", () -> new Item(new Item.Properties().tab(ItemGroup.TAB_DECORATIONS)));
    public static final RegistryObject<Item> STINKFLY_FIGURE = ITEMS.register("stinkfly_figure", () -> new Item(new Item.Properties().tab(ItemGroup.TAB_DECORATIONS)));
    public static final RegistryObject<Item> RIPJAWS_FIGURE = ITEMS.register("ripjaws_figure", () -> new Item(new Item.Properties().tab(ItemGroup.TAB_DECORATIONS)));
    public static final RegistryObject<Item> UPGRADE_FIGURE = ITEMS.register("upgrade_figure", () -> new Item(new Item.Properties().tab(ItemGroup.TAB_DECORATIONS)));
    public static final RegistryObject<Item> GHOSTFREAK_FIGURE = ITEMS.register("ghostfreak_figure", () -> new Item(new Item.Properties().tab(ItemGroup.TAB_DECORATIONS)));
    public Ben10Mod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> ClientHooks::register);
        CHANNEL.registerMessage(0, MorphSyncPacket.class, MorphSyncPacket::encode, MorphSyncPacket::decode, MorphSyncPacket::handle);
        CHANNEL.registerMessage(1, TransformPacket.class, TransformPacket::encode, TransformPacket::decode, TransformPacket::handle);
        MinecraftForge.EVENT_BUS.register(new ServerEvents());
    }

    // Continuity order: Original Series, Alien Force, Ultimate Alien, Omniverse, then Reboot.
    public static final String[] ALIENS = {
        // Original Series — classic 22 transformations
        "Heatblast", "Four Arms", "Diamondhead", "XLR8", "Wildmutt", "Grey Matter", "Stinkfly", "Ripjaws", "Upgrade", "Ghostfreak",
        "Cannonbolt", "Wildvine", "Blitzwolfer", "Snare-oh", "Frankenstrike", "Upchuck", "Ditto", "Eye Guy", "Way Big", "Spitter", "Buzzshock", "Arctiguana",
        // Alien Force
        "Swampfire", "Echo Echo", "Humungousaur", "Jetray", "Chromastone", "Brainstorm", "Spidermonkey", "Big Chill", "Goop", "Alien X", "Murk Upchuck", "Nanomech", "Lodestar", "Rath",
        // Ultimate Alien
        "Water Hazard", "Terraspin", "NRG", "Ampfibian", "Armodrillo", "Fasttrack", "Clockwork", "Chamalien", "Eatle", "Juryrigg", "Shocksquatch",
        // Omniverse
        "Feedback", "Bloxx", "Gravattack", "Crashhopper", "Ball Weevil", "Walkatrout", "Pesky Dust", "Mole-Stache", "The Worst", "Kickin Hawk", "Astrodactyl", "Bullfrag", "Atomix", "Gutrot", "Toepick", "Whampire",
        // Ultimate forms
        "Ultimate Swampfire", "Ultimate Echo Echo", "Ultimate Humungousaur", "Ultimate Spidermonkey",
        "Ultimate Big Chill", "Ultimate Wildmutt", "Ultimate Cannonbolt", "Ultimate Way Big",
        "Ultimate Arctiguana", "Ultimate Rath", "Ultimate Gravattack",
        // Reboot forms
        "Overflow", "Slapback", "Shock Rock", "Gax"
    };
    private static int unlockedAlienCount(PlayerEntity player) {
        int level = player.experienceLevel;
        if (level >= 50) return ALIENS.length; // full collection
        if (level >= 40) return 63;           // Omniverse + Ultimate/reboot later unlocks
        if (level >= 30) return 47;           // Omniverse
        if (level >= 20) return 36;           // Alien Force
        if (level >= 10) return 22;           // remaining classic
        return 10;                            // starter ten
    }

    public static void transformNext(ServerPlayerEntity player) {
        int current = player.getPersistentData().getInt("ben10_form");
        int unlocked = unlockedAlienCount(player);
        if (current + 1 >= unlocked) current = -1;
        setForm(player, current + 1);
        if (unlocked == 10) player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("§ePrototipo: nivel 10 para desbloquear los 22 aliens clásicos."), true);
        else if (unlocked == 22) player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("§aClásico completo: nivel 20 para desbloquear Alien Force."), true);
        else if (unlocked == 36) player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("§bAlien Force: nivel 30 para desbloquear Ultimate Alien."), true);
        else if (unlocked == 47) player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("§dUltimate Alien: nivel 40 para desbloquear Omniverse."), true);
        else if (unlocked == 63) player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("§6Omniverse: nivel 50 para desbloquear Ultimate y Reboot."), true);
    }

    public static void setHuman(ServerPlayerEntity player) {
        clearFormEffects(player);
        player.getPersistentData().putInt("ben10_form", -1);
        CHANNEL.send(PacketDistributor.ALL.noArg(), new MorphSyncPacket(player.getUUID(), -1));
        player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("§7Omnitrix: forma humana"), true);
        player.level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK, SoundCategory.PLAYERS, 0.7F, 0.8F);
    }

    public static void setForm(ServerPlayerEntity player, int form) {
        clearFormEffects(player);
        int safe = Math.floorMod(form, ALIENS.length);
        int unlocked = unlockedAlienCount(player);
        if (safe >= unlocked) {
            player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("§cForma bloqueada. Necesitas más niveles de experiencia."), true);
            return;
        }
        player.getPersistentData().putInt("ben10_form", safe);
        CHANNEL.send(PacketDistributor.ALL.noArg(), new MorphSyncPacket(player.getUUID(), safe));
        switch (safe) {
            case 0: player.addEffect(new EffectInstance(Effects.FIRE_RESISTANCE, 20 * 60, 0)); player.addEffect(new EffectInstance(Effects.DAMAGE_BOOST, 20 * 60, 0)); break;
            case 1: player.addEffect(new EffectInstance(Effects.DAMAGE_BOOST, 20 * 60, 2)); player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 20 * 60, 0)); break;
            case 2: player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 20 * 60, 1)); player.addEffect(new EffectInstance(Effects.DIG_SPEED, 20 * 60, 1)); break;
            case 3: player.addEffect(new EffectInstance(Effects.MOVEMENT_SPEED, 20 * 60, 3)); player.addEffect(new EffectInstance(Effects.JUMP, 20 * 60, 1)); break;
            case 4: player.addEffect(new EffectInstance(Effects.NIGHT_VISION, 20 * 60, 0)); player.addEffect(new EffectInstance(Effects.MOVEMENT_SPEED, 20 * 60, 1)); break;
            case 5: player.addEffect(new EffectInstance(Effects.DIG_SPEED, 20 * 60, 3)); player.addEffect(new EffectInstance(Effects.MOVEMENT_SPEED, 20 * 60, 0)); break;
            case 6: player.addEffect(new EffectInstance(Effects.SLOW_FALLING, 20 * 60, 0)); player.addEffect(new EffectInstance(Effects.JUMP, 20 * 60, 2)); break;
            case 7: player.addEffect(new EffectInstance(Effects.WATER_BREATHING, 20 * 60, 0)); player.addEffect(new EffectInstance(Effects.DOLPHINS_GRACE, 20 * 60, 0)); break;
            case 8: player.addEffect(new EffectInstance(Effects.DIG_SPEED, 20 * 60, 2)); player.addEffect(new EffectInstance(Effects.DAMAGE_BOOST, 20 * 60, 1)); break;
            case 9: player.addEffect(new EffectInstance(Effects.INVISIBILITY, 20 * 60, 0)); player.addEffect(new EffectInstance(Effects.NIGHT_VISION, 20 * 60, 0)); break;
            default:
                // Effects keyed by alien name so later continuity additions do not shift powers.
                switch (ALIENS[safe]) {
                    case "Cannonbolt": player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 1)); player.addEffect(new EffectInstance(Effects.MOVEMENT_SPEED, 1200, 0)); break;
                    case "Wildvine": player.addEffect(new EffectInstance(Effects.SLOW_FALLING, 1200, 0)); player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 0)); break;
                    case "Blitzwolfer": player.addEffect(new EffectInstance(Effects.NIGHT_VISION, 1200, 0)); player.addEffect(new EffectInstance(Effects.MOVEMENT_SPEED, 1200, 1)); break;
                    case "Snare-oh": player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 1)); player.addEffect(new EffectInstance(Effects.JUMP, 1200, 1)); break;
                    case "Frankenstrike": player.addEffect(new EffectInstance(Effects.DAMAGE_BOOST, 1200, 1)); player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 1)); break;
                    case "Upchuck": case "Murk Upchuck": case "Eatle": player.addEffect(new EffectInstance(Effects.DAMAGE_BOOST, 1200, 1)); player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 0)); break;
                    case "Ditto": case "Fasttrack": case "Feedback": player.addEffect(new EffectInstance(Effects.MOVEMENT_SPEED, 1200, 2)); break;
                    case "Eye Guy": player.addEffect(new EffectInstance(Effects.NIGHT_VISION, 1200, 0)); break;
                    case "Way Big": player.addEffect(new EffectInstance(Effects.DAMAGE_BOOST, 1200, 2)); player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 1)); break;
                    case "Spitter": case "NRG": case "Atomix": case "Gutrot": player.addEffect(new EffectInstance(Effects.FIRE_RESISTANCE, 1200, 0)); break;
                    case "Buzzshock": case "Crashhopper": player.addEffect(new EffectInstance(Effects.MOVEMENT_SPEED, 1200, 1)); player.addEffect(new EffectInstance(Effects.JUMP, 1200, 2)); break;
                    case "Arctiguana": case "Chromastone": case "Lodestar": case "Bloxx": case "The Worst": case "Toepick": player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 1)); break;
                    case "Swampfire": player.addEffect(new EffectInstance(Effects.FIRE_RESISTANCE, 1200, 0)); player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 0)); break;
                    case "Echo Echo": case "Brainstorm": player.addEffect(new EffectInstance(Effects.JUMP, 1200, 1)); player.addEffect(new EffectInstance(Effects.DIG_SPEED, 1200, 1)); break;
                    case "Humungousaur": case "Shocksquatch": case "Ultimate Humungousaur": player.addEffect(new EffectInstance(Effects.DAMAGE_BOOST, 1200, 2)); player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 1)); break;
                    case "Jetray": case "Astrodactyl": case "Ultimate Big Chill": player.addEffect(new EffectInstance(Effects.SLOW_FALLING, 1200, 0)); player.addEffect(new EffectInstance(Effects.MOVEMENT_SPEED, 1200, 1)); break;
                    case "Spidermonkey": case "Kickin Hawk": case "Ultimate Spidermonkey": player.addEffect(new EffectInstance(Effects.JUMP, 1200, 2)); player.addEffect(new EffectInstance(Effects.MOVEMENT_SPEED, 1200, 1)); break;
                    case "Big Chill": case "Pesky Dust": case "Whampire": player.addEffect(new EffectInstance(Effects.INVISIBILITY, 1200, 0)); player.addEffect(new EffectInstance(Effects.SLOW_FALLING, 1200, 0)); break;
                    case "Goop": case "Walkatrout": case "Water Hazard": case "Ampfibian": case "Overflow": player.addEffect(new EffectInstance(Effects.WATER_BREATHING, 1200, 0)); player.addEffect(new EffectInstance(Effects.DOLPHINS_GRACE, 1200, 0)); break;
                    case "Armodrillo": case "Juryrigg": case "Mole-Stache": player.addEffect(new EffectInstance(Effects.DIG_SPEED, 1200, 2)); break;
                    case "Terraspin": case "Gravattack": case "Ultimate Gravattack": player.addEffect(new EffectInstance(Effects.SLOW_FALLING, 1200, 0)); player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 1)); break;
                    case "Chamalien": case "Ultimate Wildmutt": player.addEffect(new EffectInstance(Effects.INVISIBILITY, 1200, 0)); break;
                    case "Clockwork": player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 1)); player.addEffect(new EffectInstance(Effects.NIGHT_VISION, 1200, 0)); break;
                    case "Alien X": player.addEffect(new EffectInstance(Effects.DAMAGE_BOOST, 1200, 3)); player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 2)); break;
                    case "Ultimate Swampfire": player.addEffect(new EffectInstance(Effects.FIRE_RESISTANCE, 1200, 0)); player.addEffect(new EffectInstance(Effects.DAMAGE_BOOST, 1200, 2)); break;
                    case "Ultimate Echo Echo": player.addEffect(new EffectInstance(Effects.JUMP, 1200, 2)); player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 1)); break;
                    case "Ultimate Cannonbolt": player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 2)); break;
                    case "Ultimate Way Big": player.addEffect(new EffectInstance(Effects.DAMAGE_BOOST, 1200, 3)); player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 2)); break;
                    case "Slapback": player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 1)); break;
                    case "Shock Rock": player.addEffect(new EffectInstance(Effects.DAMAGE_BOOST, 1200, 1)); player.addEffect(new EffectInstance(Effects.MOVEMENT_SPEED, 1200, 1)); break;
                    case "Gax": player.addEffect(new EffectInstance(Effects.WATER_BREATHING, 1200, 0)); player.addEffect(new EffectInstance(Effects.DAMAGE_BOOST, 1200, 1)); break;
                    default: player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 1200, 0)); break;
                }
                break;
        }
        String tier = safe < 10 ? "PROTOTIPO" : safe < 22 ? "CLASICO" : safe < 36 ? "ALIEN FORCE" : safe < 47 ? "ULTIMATE ALIEN" : safe < 63 ? "OMNIVERSE" : "ULTIMATE / REBOOT";
        player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("§aOmnitrix " + tier + ": " + ALIENS[safe]), true);
        player.level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundCategory.PLAYERS, 0.6F, 1.3F);
    }

    private static void clearFormEffects(ServerPlayerEntity player) {
        player.removeEffect(Effects.FIRE_RESISTANCE); player.removeEffect(Effects.DAMAGE_BOOST);
        player.removeEffect(Effects.DAMAGE_RESISTANCE); player.removeEffect(Effects.DIG_SPEED);
        player.removeEffect(Effects.MOVEMENT_SPEED); player.removeEffect(Effects.JUMP);
        player.removeEffect(Effects.NIGHT_VISION); player.removeEffect(Effects.SLOW_FALLING);
        player.removeEffect(Effects.WATER_BREATHING); player.removeEffect(Effects.DOLPHINS_GRACE);
        player.removeEffect(Effects.INVISIBILITY);
    }

    public static void useAbility(ServerPlayerEntity player) {
        int form = player.getPersistentData().getInt("ben10_form");
        if (form < 0 || form >= ALIENS.length) {
            player.displayClientMessage(new net.minecraft.util.text.StringTextComponent("§cTransformate primero con el Omnitrix."), true);
            return;
        }
        if (player.getCooldowns().isOnCooldown(OMNITRIX.get())) return;
        player.getCooldowns().addCooldown(OMNITRIX.get(), 50);
        if (form == 9) {
            player.addEffect(new EffectInstance(Effects.INVISIBILITY, 160, 0));
            player.addEffect(new EffectInstance(Effects.MOVEMENT_SPEED, 160, 1));
        } else if (form == 3 || form == 4 || form == 5 || form == 6 || form == 7 || form == 8) {
            switch (form) {
                case 3: player.addEffect(new EffectInstance(Effects.MOVEMENT_SPEED, 160, 5)); player.addEffect(new EffectInstance(Effects.JUMP, 100, 2)); break;
                case 4: player.addEffect(new EffectInstance(Effects.NIGHT_VISION, 240, 0)); player.addEffect(new EffectInstance(Effects.MOVEMENT_SPEED, 160, 2)); break;
                case 5: player.addEffect(new EffectInstance(Effects.DIG_SPEED, 200, 5)); break;
                case 6: player.addEffect(new EffectInstance(Effects.SLOW_FALLING, 200, 0)); player.addEffect(new EffectInstance(Effects.JUMP, 160, 4)); break;
                case 7: player.addEffect(new EffectInstance(Effects.WATER_BREATHING, 300, 0)); player.addEffect(new EffectInstance(Effects.DOLPHINS_GRACE, 200, 1)); break;
                case 8: player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 160, 1)); player.addEffect(new EffectInstance(Effects.DIG_SPEED, 160, 4)); break;
            }
        } else {
            AxisAlignedBB area = player.getBoundingBox().inflate(form == 1 ? 5.0D : 4.0D);
            for (LivingEntity target : player.level.getEntitiesOfClass(LivingEntity.class, area, e -> e != player && e.isAlive())) {
                target.hurt(net.minecraft.util.DamageSource.playerAttack(player), form == 1 ? 12.0F : 7.0F);
                if (form == 0) target.setSecondsOnFire(5);
                if (form == 2) target.addEffect(new EffectInstance(Effects.MOVEMENT_SLOWDOWN, 100, 1));
            }
            if (form == 0) player.addEffect(new EffectInstance(Effects.FIRE_RESISTANCE, 200, 0));
            if (form == 1) player.addEffect(new EffectInstance(Effects.DAMAGE_BOOST, 160, 3));
            if (form == 2) player.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 160, 2));
        }
        player.level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0F, 0.7F + player.getRandom().nextFloat() * 0.5F);
    }

    public static class MorphSyncPacket {
        private final UUID playerId;
        private final int form;
        public MorphSyncPacket(UUID playerId, int form) { this.playerId = playerId; this.form = form; }
        public static void encode(MorphSyncPacket msg, net.minecraft.network.PacketBuffer buf) {
            buf.writeUUID(msg.playerId);
            buf.writeVarInt(msg.form);
        }
        public static MorphSyncPacket decode(net.minecraft.network.PacketBuffer buf) {
            return new MorphSyncPacket(buf.readUUID(), buf.readVarInt());
        }
        public static void handle(MorphSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context context = ctx.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> AlienMorphRenderer.setForm(msg.playerId, msg.form)));
            context.setPacketHandled(true);
        }
    }

    public static class TransformPacket {
        private final int action;
        public TransformPacket(int action) { this.action = action; }
        public static void encode(TransformPacket msg, net.minecraft.network.PacketBuffer buf) { buf.writeVarInt(msg.action); }
        public static TransformPacket decode(net.minecraft.network.PacketBuffer buf) { return new TransformPacket(buf.readVarInt()); }
        public static void handle(TransformPacket msg, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context context = ctx.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null) return;
                if (msg.action == 0) transformNext(player);
                else if (msg.action == 1) setHuman(player);
                else if (msg.action == 2) useAbility(player);
            });
            context.setPacketHandled(true);
        }
    }

    public static class ServerEvents {
        @SubscribeEvent
        public void onPlayerTick(TickEvent.PlayerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || event.player.level.isClientSide) return;
            if (event.player instanceof ServerPlayerEntity && !event.player.getPersistentData().contains("ben10_form"))
                event.player.getPersistentData().putInt("ben10_form", -1);
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class ClientHooks {
        public static void register() {
            FMLJavaModLoadingContext.get().getModEventBus().addListener(ClientHooks::setup);
        }
        private static KeyBinding transformKey;
        private static KeyBinding humanKey;
        private static KeyBinding abilityKey;
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                transformKey = new KeyBinding("key.ben10.transform", InputMappings.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.ben10");
                humanKey = new KeyBinding("key.ben10.human", InputMappings.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.ben10");
                abilityKey = new KeyBinding("key.ben10.ability", InputMappings.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.ben10");
                ClientRegistry.registerKeyBinding(transformKey);
                ClientRegistry.registerKeyBinding(humanKey);
                ClientRegistry.registerKeyBinding(abilityKey);
            });
        }
        @Mod.EventBusSubscriber(modid = MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
        public static class ClientInput {
            @SubscribeEvent
            public static void onKey(net.minecraftforge.client.event.InputEvent.KeyInputEvent event) {
                if (Minecraft.getInstance().player == null || event.getAction() != GLFW.GLFW_PRESS) return;
                if (event.getKey() == GLFW.GLFW_KEY_X) CHANNEL.sendToServer(new TransformPacket(0));
                if (event.getKey() == GLFW.GLFW_KEY_B) CHANNEL.sendToServer(new TransformPacket(1));
                if (event.getKey() == GLFW.GLFW_KEY_G) CHANNEL.sendToServer(new TransformPacket(2));
            }
        }
    }
}
