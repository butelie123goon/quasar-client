package nova;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Holder;
import net.minecraft.world.item.BlockItem;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.protocol.ping.ServerboundPingRequestPacket;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import nova.mixin.ContainerAccessor;

import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.EditBox;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.input.MouseButtonEvent;
import java.util.function.Predicate;
import nova.mixin.MinecraftAccessor;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import org.lwjgl.glfw.GLFW;
import java.util.*;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import java.util.function.BooleanSupplier;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class Nova implements ClientModInitializer {
    public static boolean blur, sky = true;
    static class Mod {
        final String id, name; boolean on, listed = true; KeyMapping key; float value, min, max;
        Mod range(float v, float lo, float hi) { value = v; min = lo; max = hi; return this; }
        Mod(String id, String name, boolean on) { this.id = id; this.name = name; this.on = on; }
    }
    private final List<Mod> mods = new ArrayList<>();
    private Mod totem, crystals, anchors, esp, motion, atmo, fps, hud, aura, dtap, freecam, bright, nofall, mace, lunge;
    private KeyMapping menuKey;
    private boolean anchoring, oldShadows;
    private int delay, oldRender, oldSim, backSlot = -1, ticks;
    private boolean busy;
    private Mod shield, elytra;
    private static Nova instance;
    private Mod invtotem, reach, flight, fastmove, step, spider, velocity, trigger, autoeat, scaffold;
    private int closeIn;
    private boolean eating;
    private Mod hitbox, contour, time, totems, autotool;
    private final boolean[] boxes = { true, false, false, false, false };
    private final String[] boxNames = { "Players", "Hostile Mobs", "Passive Mobs", "Items", "End Crystals" };
    private final List<Vec3> path = new ArrayList<>();
    private Mod sprint, zoom, small, fovm, speed, pink, trail, rings, outline, hitfx, hat, targethud, armorhud, keys;
    private int ticksAlive, wait, targetTime, ping;
    private boolean grounded = true;
    private LivingEntity lastTarget;
    private final List<double[]> jumps = new ArrayList<>();
    private Mod tags, info, optimizer, fastxp, fastuse;
    private final List<Entity> dead = new ArrayList<>();
    private final List<Runnable> restore = new ArrayList<>();
    private final Deque<Runnable> queue = new ArrayDeque<>();
    private final Map<BlockPos, Integer> tables = new HashMap<>();
    private BlockPos obby;
    private ArmorStand cam;

    private Mod mod(String id, String name, boolean on) {
        Mod m = new Mod(id, name, on);
        mods.add(m);
        return m;
    }

    @Override
    public void onInitializeClient() {
        totem = mod("totem", "AutoTotem", true);
        crystals = mod("crystal", "Crystal Macro", true);
        anchors = mod("anchor", "Anchor Macro (quasar+)", true);
        aura = mod("aura", "Kill Aura", false);
        dtap = mod("dtap", "Auto D-Tap", false);
        mace = mod("mace", "Auto Mace", false);
        lunge = mod("lungeswap", "Lunge Swap", false);
        shield = mod("shield", "Shield Breaker", false);
        elytra = mod("elytra", "Elytra Mace", false);
        tags = mod("tags", "Player Nametags", true);
        info = mod("info", "Ping & FPS HUD", true);
        optimizer = mod("optimizer", "Crystal Optimizer", false);
        fastxp = mod("fastxp", "Fast XP", false);
        fastuse = mod("fastuse", "Fast Use", false);
        sprint = mod("sprint", "Auto Sprint", false);
        zoom = mod("zoom", "Zoom", false);
        small = mod("small", "Small Items", false);
        fovm = mod("fovm", "Custom FOV", false);
        speed = mod("speed", "Swap Delay", false);
        pink = mod("pink", "Pink Items", false);
        trail = mod("trail", "Pink Trail", false);
        rings = mod("rings", "Jump Circles", false);
        outline = mod("outline", "Block Outline", false);
        hitfx = mod("hitfx", "Hit Effects", false);
        hat = mod("hat", "China Hat", false);
        targethud = mod("targethud", "Target HUD", false);
        armorhud = mod("armorhud", "Armor HUD", false);
        keys = mod("keys", "Keystrokes", false);
        tags.range(1f, 0.4f, 2.5f);
        small.range(0.6f, 0.2f, 1f);
        fovm.range(110, 30, 150);
        speed.range(3, 1, 8);
        instance = this;
        nofall = mod("nofall", "Anti Fall", false);
        freecam = mod("freecam", "Freecam", false);
        bright = mod("bright", "Fullbright", false);
        esp = mod("esp", "Storage ESP", true);
        atmo = mod("atmo", "Sky Atmosphere", true);
        motion = mod("blur", "Motion Blur", false);
        fps = mod("fps", "FPS Boost", false);
        hud = mod("hud", "HUD", true);

        glow = mod("glow", "Glow Shader", false);
        respawn = mod("respawn", "Auto Respawn", false);
        coords = mod("coords", "Coordinates", false);
        cross = mod("cross", "Pink Crosshair", false);
        pesp = mod("pesp", "Player ESP", false);
        hitbox = mod("hitbox", "Pink Hitboxes", false);
        contour = mod("contour", "Pink Contour", false);
        time = mod("time", "Time Changer", false);
        totems = mod("totems", "Totem Counter", false);
        autotool = mod("autotool", "Auto Tool", false);
        time.range(6000, 0, 24000);
        invtotem = mod("openinvtotem", "Open Inventory Totem", false);
        reach = mod("reach", "Reach", false);
        flight = mod("flight", "Flight", false);
        fastmove = mod("fastmove", "Speed", false);
        step = mod("step", "Step", false);
        spider = mod("spider", "Spider", false);
        velocity = mod("velocity", "Anti Knockback", false);
        trigger = mod("trigger", "Trigger Bot", false);
        autoeat = mod("autoeat", "Auto Eat", false);
        scaffold = mod("scaffold", "Scaffold", false);
        reach.range(4, 4, 10);
        fastmove.range(1.4f, 1, 3);
        step.range(1, 1, 3);
        flight.range(1, 1, 10);
        esp.range(16, 16, 256);
        glow.range(2, 1, 3);
        aura.range(3, 1, 3);
        crystals.range(2, 1, 6);
        freecam.range(0.6f, 0.2f, 2);
        zoom.range(0.3f, 0.1f, 0.8f);
        trail.range(2, 1, 8);
        rings.range(1, 0.5f, 3);
        hat.range(0.65f, 0.3f, 1.5f);
        atmo.range(1, 0.3f, 1.5f);
        info.range(0.65f, 0.4f, 1.5f);
        cross.range(5, 2, 12);
        ResourceManagerHelper.registerBuiltinResourcePack(Identifier.fromNamespaceAndPath("nova", "pink"),
            FabricLoader.getInstance().getModContainer("nova").orElseThrow(),
            Component.literal("Quasar Pink Items"), ResourcePackActivationType.NORMAL);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.screen instanceof TitleScreen) mc.setScreen(new NovaTitle());
        });
        anchors.range(2, 0, 6);
        Mod plusTotem = mod("autoinvtotem", "Auto Inventory Totem (quasar+)", false);
        plusTotem.range(2, 0, 10);
        mod("sus", "Sus Chunk Finder (quasar+)", false).range(6, 2, 16);
        mod("bettersus", "Better Sus Chunk (quasar+)", false).range(6, 2, 16);
        mod("scanner", "Chunk Scanner (quasar+)", false).range(6, 2, 16);
        mod("primechunk", "Chunk Finder (quasar+)", false).range(6, 2, 16);
        mod("blockent", "Block Entity Debug (quasar+)", false).range(4, 2, 16);
        mod("light", "Light Debug (quasar+)", false).range(4, 2, 16);
        mod("geode", "Amethyst Finder (quasar+)", false).range(4, 2, 16);
        config(false); // after every module exists
        blur = motion.on;
        sky = atmo.on;
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            config(true);
            if (!restore.isEmpty()) { restore.forEach(Runnable::run); restore.clear(); mc.options.save(); }
        });
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, old -> (g, d) -> {
            if (!cross.on) { old.render(g, d); return; }
            int n = (int) cross.value, x = g.guiWidth() / 2, y = g.guiHeight() / 2;
            g.fill(x - n - 2, y - 1, x - 2, y + 1, 0xFFFF4FC3);
            g.fill(x + 2, y - 1, x + n + 2, y + 1, 0xFFFF4FC3);
            g.fill(x - 1, y - n - 2, x + 1, y - 2, 0xFFC060FF);
            g.fill(x - 1, y + 2, x + 1, y + n + 2, 0xFFC060FF);
        });

        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("nova", "main"));
        for (Mod m : mods)
            m.key = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.nova." + m.id, m == lunge ? GLFW.GLFW_KEY_G : GLFW.GLFW_KEY_UNKNOWN, category));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.nova.menu", GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
                if (!world.isClientSide()) return InteractionResult.PASS;
                if (optimizer.on && entity instanceof EndCrystal) dead.add(entity);
                if (hitfx.on) for (int i = 0; i < 24; i++)
                    Minecraft.getInstance().level.addParticle(dust(i), entity.getRandomX(0.8), entity.getRandomY(), entity.getRandomZ(0.8), 0, 0.1, 0);
                return onAttack(Minecraft.getInstance(), entity) ? InteractionResult.FAIL : InteractionResult.PASS;
            });
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (screen instanceof AbstractContainerScreen<?> inv)
                ScreenEvents.afterRender(screen).register((sc, g, mx, my, d) -> {
                    if (!pink.on) return;
                    var at = (ContainerAccessor) inv;
                    for (var slot : inv.getMenu().slots)
                        pinkSlot(g, at.nova$left() + slot.x, at.nova$top() + slot.y);
                });
            if (screen instanceof PauseScreen)
                Screens.getButtons(screen).add(Button.builder(Component.literal("Quasar Client"),
                    b -> mc.setScreen(new Menu(screen))).bounds(6, h - 26, 100, 20).build());
        });
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (mc.player != null && mc.gameMode != null && totem.on) autoTotem(mc, false);
        });
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nova", "hud"), (g, d) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.gameMode == null) return;
            if (totem.on) autoTotem(mc, false); // every frame
            if (mc.options.hideGui) return;
            if (esp.on && tracers) drawTracers(mc, g, d.getGameTimeDeltaPartialTick(false));
            hud(g);
            extraHud(mc, g);
            if (info.on) infoHud(mc, g);
            if (tags.on) nametags(mc, g, d.getGameTimeDeltaPartialTick(false));
        });
    }

    private void toggle(Minecraft mc, Mod m) {
        if (m == lunge) { lungeSwap(mc); return; }
        m.on = !m.on;
        if (m == motion) blur = m.on;
        if (m == atmo) sky = m.on;
        if (m == fps) toggleFps(mc);
        if (m == bright && !m.on) mc.player.removeEffect(MobEffects.NIGHT_VISION);
        if (m == freecam) toggleCam(mc);
        if (!m.on) {
            if (m == reach) { attr(mc, Attributes.ENTITY_INTERACTION_RANGE, 3); attr(mc, Attributes.BLOCK_INTERACTION_RANGE, 4.5); }
            if (m == fastmove) attr(mc, Attributes.MOVEMENT_SPEED, 0.1);
            if (m == step) attr(mc, Attributes.STEP_HEIGHT, 0.6);
            if (m == flight) mc.player.getAbilities().setFlyingSpeed(0.05f);
            if (m == flight && !mc.player.isCreative() && !mc.player.isSpectator())
                mc.player.getAbilities().flying = mc.player.getAbilities().mayfly = false;
        }
        config(true);
    }

    private void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        while (menuKey.consumeClick()) mc.setScreen(new Menu(null));
        for (Mod m : mods) while (m.key.consumeClick()) toggle(mc, m);

        dead.forEach(Entity::discard);
        dead.clear();
        var using = mc.player.getMainHandItem();
        if (mc.options.keyUse.isDown() && (fastuse.on || fastxp.on && (using.is(Items.EXPERIENCE_BOTTLE)
                || mc.player.getOffhandItem().is(Items.EXPERIENCE_BOTTLE))))
            ((MinecraftAccessor) (Object) mc).nova$setRightClickDelay(0);
        if (respawn.on && mc.screen instanceof DeathScreen) mc.player.respawn();
        if (ticksAlive++ % 20 == 0) mc.player.connection.send(new ServerboundPingRequestPacket(System.currentTimeMillis()));
        if (sprint.on && mc.options.keyUp.isDown()) mc.player.setSprinting(true);
        visuals(mc);
        Plus.tick(mc);
        if (closeIn > 0 && --closeIn == 0 && mc.screen instanceof InventoryScreen) mc.player.closeContainer();
        hacks(mc);
        if (fps.on && restore.isEmpty()) toggleFps(mc); // re-apply after a restart
        if (time.on) mc.level.setTimeFromServer(mc.level.getGameTime(), (long) time.value, false);
        if (autotool.on && mc.screen == null && mc.options.keyAttack.isDown()
                && mc.hitResult instanceof BlockHitResult mine && mine.getType() == HitResult.Type.BLOCK) {
            BlockState state = mc.level.getBlockState(mine.getBlockPos());
            var inv = mc.player.getInventory();
            int best = inv.getSelectedSlot();
            for (int i = 0; i < 9; i++)
                if (inv.getItem(i).getDestroySpeed(state) > inv.getItem(best).getDestroySpeed(state)) best = i;
            inv.setSelectedSlot(best);
        }
        if (bright.on) mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false, false));
        if (atmo.on && !fps.on)
            for (int i = 0; i < 2; i++)
                mc.level.addParticle(ParticleTypes.END_ROD, mc.player.getX() + Math.random() * 24 - 12,
                    mc.player.getY() + Math.random() * 8, mc.player.getZ() + Math.random() * 24 - 12, 0, 0.01, 0);
        if (esp.on) storageEsp(mc);
        if (atmo.on && !fps.on) aurora(mc);
        if (freecam.on) {
            if (cam == null || cam.level() != mc.level || !mc.player.isAlive()) toggle(mc, freecam);
            else moveCam(mc);
            return;
        }
        if (nofall.on && mc.player.fallDistance > 2.5 && !mc.player.getMainHandItem().is(Items.MACE))
            mc.player.connection.send(new ServerboundMovePlayerPacket.StatusOnly(true, mc.player.horizontalCollision));

        boolean use = mc.screen == null && mc.options.keyUse.isDown();
        if (!use) anchoring = false;
        if (delay > 0) { delay--; return; }
        if (mc.screen != null) { finish(mc); return; }
        if (!queue.isEmpty()) {
            if (wait > 0) { wait--; return; }
            wait = (int) speed.value - 1;
            busy = true;
            queue.poll().run();
            busy = false;
            if (queue.isEmpty()) finish(mc);
            return;
        }
        var held = mc.player.getMainHandItem();
        if (mace.on && mc.player.fallDistance > 2) {
            LivingEntity t = nearest(mc);
            int slot = find(mc, Items.MACE, 9);
            if (t != null && slot >= 0) {
                begin(mc);
                mc.player.getInventory().setSelectedSlot(slot);
                attack(mc, t);
                queue.add(() -> {});
                return;
            }
        }
        if (elytra.on && mc.options.keyAttack.isDown()) {
            LivingEntity near = nearest(mc);
            if (near != null && elytraStrike(mc, near)) return;
        }
        if (aura.on && mc.player.getAttackStrengthScale(0.5f) >= 1) {
            LivingEntity t = nearest(mc);
            if (t != null) attack(mc, t);
        }
        if (!use) return;
        
        if (crystals.on && held.is(Items.END_CRYSTAL)) { crystal(mc); delay = (int) crystals.value; }
        
    }

    private void attack(Minecraft mc, Entity target) {
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND);
    }

    private LivingEntity nearest(Minecraft mc) {
        LivingEntity best = null;
        double dist = aura.value * aura.value; // 3 blocks, squared
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player || !(e instanceof LivingEntity l) || e instanceof ArmorStand || !l.isAlive() || e.isSpectator()) continue;
            double d = e.getBoundingBox().distanceToSqr(mc.player.getEyePosition());
            if (d < dist) { dist = d; best = l; }
        }
        return best;
    }

    private BlockHitResult top(BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
    }




    private void toggleCam(Minecraft mc) {
        if (freecam.on) {
            cam = new ArmorStand(mc.level, mc.player.getX(), mc.player.getY(), mc.player.getZ());
            moveCam(mc);
            mc.setCameraEntity(cam);
        } else {
            mc.setCameraEntity(mc.player);
            cam = null;
        }
    }

    private void moveCam(Minecraft mc) {
        var o = mc.options;
        float yaw = mc.player.getYRot();
        Vec3 f = Vec3.directionFromRotation(0, yaw), r = Vec3.directionFromRotation(0, yaw + 90);
        cam.setOldPosAndRot();
        Vec3 move = f.scale(axis(o.keyUp, o.keyDown)).add(r.scale(axis(o.keyRight, o.keyLeft)))
            .add(0, axis(o.keyJump, o.keyShift), 0).scale(freecam.value);
        cam.setPos(cam.position().add(move));
        cam.setYRot(yaw);
        cam.setXRot(mc.player.getXRot());
        cam.yHeadRot = cam.yHeadRotO = yaw;
    }

    private int axis(KeyMapping plus, KeyMapping minus) {
        return (plus.isDown() ? 1 : 0) - (minus.isDown() ? 1 : 0);
    }

    private int find(Minecraft mc, Item item, int size) {
        for (int i = 0; i < size; i++)
            if (mc.player.getInventory().getItem(i).is(item)) return i;
        return -1;
    }

    private boolean select(Minecraft mc, Item item) {
        int slot = find(mc, item, 9);
        if (slot >= 0) mc.player.getInventory().setSelectedSlot(slot);
        return slot >= 0;
    }

    private void use(Minecraft mc, BlockHitResult hit) {
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
        mc.player.swing(InteractionHand.MAIN_HAND);
        delay = 2;
    }

    // Works with any container open; fills the offhand first, then keeps a hotbar spare
    private void autoTotem(Minecraft mc, boolean popped) {
        boolean offhand = !popped && mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
        if (offhand && find(mc, Items.TOTEM_OF_UNDYING, 9) >= 0) return;
        if (!mc.player.containerMenu.getCarried().isEmpty()) return;
        int target = 40;
        if (offhand) {
            target = -1;
            for (int i = 0; i < 9; i++)
                if (mc.player.getInventory().getItem(i).isEmpty()) { target = i; break; }
            if (target < 0) return;
        }
        if (invtotem.on && target == 40 && mc.screen == null && find(mc, Items.TOTEM_OF_UNDYING, 36) >= 0) {
            mc.setScreen(new InventoryScreen(mc.player));
            closeIn = 3;
        }
        var menu = mc.player.containerMenu;
        for (var slot : menu.slots) {
            int i = slot.getContainerSlot();
            if (slot.container != mc.player.getInventory() || i >= 36 || (offhand && i < 9)) continue;
            if (!slot.getItem().is(Items.TOTEM_OF_UNDYING)) continue;
            mc.gameMode.handleInventoryMouseClick(menu.containerId, slot.index, target, ClickType.SWAP, mc.player);
            return;
        }
    }


    private void crystal(Minecraft mc) {
        if (mc.hitResult instanceof EntityHitResult e && e.getEntity() instanceof EndCrystal) {
            mc.gameMode.attack(mc.player, e.getEntity());
            mc.player.swing(InteractionHand.MAIN_HAND);
            delay = 2;
        } else if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockState s = mc.level.getBlockState(hit.getBlockPos());
            if ((s.is(Blocks.OBSIDIAN) || s.is(Blocks.BEDROCK))
                    && mc.level.isEmptyBlock(hit.getBlockPos().above())
                    && select(mc, Items.END_CRYSTAL)) use(mc, hit);
        }
    }



    private <T> void boost(OptionInstance<T> option, T value) {
        T old = option.get();
        restore.add(() -> option.set(old));
        option.set(value);
    }

    private void toggleFps(Minecraft mc) {
        if (!fps.on) {
            restore.forEach(Runnable::run);
            restore.clear();
            return;
        }
        var o = mc.options;
        boost(o.renderDistance(), 4);
        boost(o.simulationDistance(), 5);
        boost(o.entityShadows(), false);
        boost(o.entityDistanceScaling(), 0.5);
        boost(o.biomeBlendRadius(), 0);
        boost(o.ambientOcclusion(), false);
        boost(o.enableVsync(), false);
        boost(o.framerateLimit(), 260);
        var particles = o.particles();
        boost(particles, particles.get().getDeclaringClass().getEnumConstants()[2]);
        var clouds = o.cloudStatus();
        boost(clouds, clouds.get().getDeclaringClass().getEnumConstants()[0]);
    }


    private void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || !hud.on) return;
        int y = 6;
        for (Mod m : mods) {
            if (!m.on || m == hud || !m.listed) continue;
            g.fill(4, y - 1, 10 + mc.font.width(m.name), y + 9, 0x90000000);
            g.fill(4, y - 1, 6, y + 9, 0xFFB060FF);
            g.drawString(mc.font, m.name, 8, y, 0xFFD0A0FF);
            y += 10;
        }
    }

    private void begin(Minecraft mc) {
        queue.clear();
        backSlot = mc.player.getInventory().getSelectedSlot();
    }

    private void finish(Minecraft mc) {
        queue.clear();
        if (backSlot >= 0) mc.player.getInventory().setSelectedSlot(backSlot);
        backSlot = -1;
    }

    private int hotbar(Minecraft mc, Predicate<ItemStack> test) {
        for (int i = 0; i < 9; i++)
            if (test.test(mc.player.getInventory().getItem(i))) return i;
        return -1;
    }

    // returns true to cancel the normal hit and run a combo instead
    private boolean onAttack(Minecraft mc, Entity entity) {
        if (busy || !queue.isEmpty() || mc.player == null || !(entity instanceof LivingEntity target)) return false;
        int maceSlot = find(mc, Items.MACE, 9);
        int axe = hotbar(mc, st -> st.is(ItemTags.AXES));
        Predicate<ItemStack> plate = st -> st.is(ItemTags.CHEST_ARMOR) && !st.is(Items.ELYTRA);
        if (elytraStrike(mc, target)) return true;
        if (shield.on && target.isBlocking() && axe >= 0) {
            begin(mc);
            queue.add(() -> mc.player.getInventory().setSelectedSlot(axe));
            queue.add(() -> attack(mc, target));
            if (maceSlot >= 0) {
                queue.add(() -> {});
                queue.add(() -> mc.player.getInventory().setSelectedSlot(maceSlot));
                queue.add(() -> attack(mc, target));
            }
            queue.add(() -> {});
            queue.add(() -> {});
            return true;
        }
        if (dtap.on && mc.player.getMainHandItem().is(ItemTags.SWORDS)) startDtap(mc, target);
        return false;
    }

    // swaps to chestplate and mace and hits in the same tick
    private boolean elytraStrike(Minecraft mc, LivingEntity target) {
        int maceSlot = find(mc, Items.MACE, 9);
        Predicate<ItemStack> plate = st -> st.is(ItemTags.CHEST_ARMOR) && !st.is(Items.ELYTRA);
        if (!elytra.on || maceSlot < 0 || !mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA) || !has(mc, plate))
            return false;
        begin(mc);
        boolean was = busy;
        busy = true;
        swapChest(mc, plate);
        mc.player.getInventory().setSelectedSlot(maceSlot);
        attack(mc, target);
        busy = was;
        wait = 0;
        queue.add(() -> {});
        queue.add(() -> {});
        queue.add(() -> swapChest(mc, st -> st.is(Items.ELYTRA)));
        return true;
    }

    public static boolean onUse() {
        return instance != null && instance.anchorUse(Minecraft.getInstance());
    }

    private boolean anchorUse(Minecraft mc) {
        return anchors.on && cam == null && queue.isEmpty() && Plus.anchorUse(mc);
    }

    static boolean isOn(String id) {
        if (instance == null) return false;
        for (Mod m : instance.mods) if (m.id.equals(id)) return m.on;
        return false;
    }

    static float value(String id) {
        for (Mod m : instance.mods) if (m.id.equals(id)) return m.value;
        return 0;
    }

    public static boolean contourOn() {
        return instance != null && instance.contour.on;
    }

    private int totems(Minecraft mc) {
        var inv = mc.player.getInventory();
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++)
            if (inv.getItem(i).is(Items.TOTEM_OF_UNDYING)) n += inv.getItem(i).getCount();
        return n;
    }

    private void attr(Minecraft mc, Holder<Attribute> type, double value) {
        var a = mc.player.getAttribute(type);
        if (a != null) a.setBaseValue(value);
    }

    private void hacks(Minecraft mc) {
        var me = mc.player;
        if (reach.on) {
            attr(mc, Attributes.ENTITY_INTERACTION_RANGE, reach.value);
            attr(mc, Attributes.BLOCK_INTERACTION_RANGE, reach.value);
        }
        if (fastmove.on) attr(mc, Attributes.MOVEMENT_SPEED, 0.1 * fastmove.value);
        if (step.on) attr(mc, Attributes.STEP_HEIGHT, step.value);
        if (cam != null) return;
        if (flight.on) {
            me.getAbilities().flying = me.getAbilities().mayfly = true;
            me.getAbilities().setFlyingSpeed(0.05f * flight.value);
        }
        Vec3 v = me.getDeltaMovement();
        if (spider.on && me.horizontalCollision) me.setDeltaMovement(v.x, 0.3, v.z);
        if (velocity.on && me.hurtTime >= 8) me.setDeltaMovement(0, Math.min(v.y, 0), 0);
        if (mc.screen != null) return;
        if (trigger.on && mc.hitResult instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity target
                && target.isAlive() && me.getAttackStrengthScale(0.5f) >= 1) attack(mc, target);
        if (autoeat.on) {
            int slot = hotbar(mc, st -> st.has(DataComponents.FOOD));
            if (slot >= 0 && me.getFoodData().getFoodLevel() <= 16) {
                me.getInventory().setSelectedSlot(slot);
                mc.options.keyUse.setDown(eating = true);
            } else if (eating) mc.options.keyUse.setDown(eating = false);
        }
        BlockPos under = me.blockPosition().below();
        if (scaffold.on && mc.level.getBlockState(under).canBeReplaced()) {
            int slot = hotbar(mc, st -> st.getItem() instanceof BlockItem);
            if (slot >= 0) {
                int old = me.getInventory().getSelectedSlot();
                me.getInventory().setSelectedSlot(slot);
                use(mc, new BlockHitResult(Vec3.atCenterOf(under), Direction.UP, under, false));
                me.getInventory().setSelectedSlot(old);
            }
        }
    }

    private boolean wantsBox(Entity e) {
        if (e instanceof Player) return boxes[0];
        if (e instanceof Enemy) return boxes[1];
        if (e instanceof Mob) return boxes[2];
        if (e instanceof ItemEntity) return boxes[3];
        return e instanceof EndCrystal && boxes[4];
    }

    private boolean has(Minecraft mc, Predicate<ItemStack> test) {
        for (int i = 0; i < 36; i++)
            if (test.test(mc.player.getInventory().getItem(i))) return true;
        return false;
    }

    // inventory menu slot 6 is the chest armor slot
    private void swapChest(Minecraft mc, Predicate<ItemStack> test) {
        if (mc.player.containerMenu != mc.player.inventoryMenu) return;
        for (int i = 0; i < 36; i++) {
            if (!test.test(mc.player.getInventory().getItem(i))) continue;
            if (i < 9) click(mc, 6, i);
            else { click(mc, i, 8); click(mc, 6, 8); click(mc, i, 8); }
            return;
        }
    }

    private void click(Minecraft mc, int slot, int button) {
        mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, slot, button, ClickType.SWAP, mc.player);
    }

    private void startDtap(Minecraft mc, LivingEntity target) {
        if (find(mc, Items.OBSIDIAN, 9) < 0 || find(mc, Items.END_CRYSTAL, 9) < 0) return;
        BlockPos best = null;
        double bestDist = 4.5;
        for (Direction dir : Direction.Plane.HORIZONTAL)
            for (int n = 1; n <= 2; n++) {
                BlockPos p = target.blockPosition().relative(dir, n);
                double d = mc.player.getEyePosition().distanceTo(Vec3.atCenterOf(p));
                if (d >= bestDist || !mc.level.getBlockState(p).canBeReplaced()
                        || mc.level.getBlockState(p.below()).canBeReplaced() || !mc.level.isEmptyBlock(p.above())) continue;
                best = p;
                bestDist = d;
            }
        if (best == null) return;
        obby = best;
        begin(mc);
        queue.add(() -> {}); // let the sword hit go through first
        queue.add(() -> { if (select(mc, Items.OBSIDIAN)) use(mc, top(obby.below())); });
        for (int n = 0; n < 2; n++) {
            queue.add(() -> { if (select(mc, Items.END_CRYSTAL)) use(mc, top(obby)); });
            queue.add(() -> breakCrystal(mc, 10));
        }
    }

    // the crystal shows up only after the server answers, so wait for it
    private void breakCrystal(Minecraft mc, int tries) {
        var found = mc.level.getEntitiesOfClass(EndCrystal.class, new AABB(obby.above()));
        if (!found.isEmpty()) attack(mc, found.get(0));
        else if (tries > 0) queue.addFirst(() -> breakCrystal(mc, tries - 1));
    }

    private void lungeSwap(Minecraft mc) {
        if (!queue.isEmpty() || cam != null) return;
        int slot = hotbar(mc, st -> st.has(DataComponents.PIERCING_WEAPON));
        if (slot < 0) return;
        begin(mc);
        mc.player.getInventory().setSelectedSlot(slot);
        mc.player.connection.send(new ServerboundSetCarriedItemPacket(slot));
        busy = true;
        ((MinecraftAccessor) (Object) mc).nova$startAttack();
        busy = false;
        queue.add(() -> {});
        queue.add(() -> {});
    }

    private boolean tracers;
    private Mod glow, respawn, coords, cross, pesp;
    private Object espWorld;

    private int colorOf(Object be) {
        if (be instanceof ShulkerBoxBlockEntity box)
            return box.getColor() == null ? 0xFF976797 : 0xFF000000 | box.getColor().getTextureDiffuseColor();
        if (be instanceof EnderChestBlockEntity) return 0xFF8A2BE2;
        if (be instanceof ChestBlockEntity) return 0xFFFFAA00;
        if (be instanceof BarrelBlockEntity) return 0xFFA0622D;
        if (be instanceof AbstractFurnaceBlockEntity) return 0xFF9E9E9E;
        if (be instanceof EnchantingTableBlockEntity) return 0xFF00E5FF;
        return 0;
    }

    private boolean inRange(Minecraft mc, BlockPos pos) {
        double dx = pos.getX() - mc.player.getX(), dz = pos.getZ() - mc.player.getZ(), r = esp.value * 16;
        return dx * dx + dz * dz <= r * r;
    }

    // remembers what was seen, so far storage stays marked after its chunk unloads
    private void storageEsp(Minecraft mc) {
        if (espWorld != mc.level) { tables.clear(); espWorld = mc.level; }
        if (ticks++ % 20 == 0) {
            int cx = mc.player.chunkPosition().x, cz = mc.player.chunkPosition().z;
            int r = Math.min(32, (int) esp.value);
            for (int x = cx - r; x <= cx + r; x++) for (int z = cz - r; z <= cz + r; z++) {
                var chunk = mc.level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                int chunkX = x, chunkZ = z;
                tables.keySet().removeIf(pos -> pos.getX() >> 4 == chunkX && pos.getZ() >> 4 == chunkZ);
                for (var be : chunk.getBlockEntities().values()) {
                    int color = colorOf(be);
                    if (color != 0) tables.put(be.getBlockPos(), color);
                }
                var sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    var sec = sections[i];
                    if (sec.hasOnlyAir() || !sec.maybeHas(st -> st.is(Blocks.CRAFTING_TABLE))) continue;
                    int baseY = chunk.getSectionYFromSectionIndex(i) << 4;
                    for (int n = 0; n < 4096; n++)
                        if (sec.getBlockState(n & 15, n >> 8, n >> 4 & 15).is(Blocks.CRAFTING_TABLE))
                            tables.put(new BlockPos((x << 4) + (n & 15), baseY + (n >> 8), (z << 4) + (n >> 4 & 15)), 0xFF7CFF4F);
                }
            }
        }
        try (var ignored = mc.collectPerTickGizmos()) {
            tables.forEach((pos, color) -> {
                if (inRange(mc, pos)) Gizmos.cuboid(pos, GizmoStyle.stroke(color)).setAlwaysOnTop();
            });
        }
    }

    // drawn on the HUD every frame, so the lines stay smooth
    private void drawTracers(Minecraft mc, GuiGraphics g, float partial) {
        var view = mc.getCameraEntity();
        Vec3 eye = view.getEyePosition(partial), look = view.getViewVector(partial);
        float midX = g.guiWidth() / 2f, midY = g.guiHeight() / 2f;
        int drawn = 0;
        for (var entry : tables.entrySet()) {
            if (!inRange(mc, entry.getKey()) || drawn++ >= 300) continue;
            Vec3 at = Vec3.atCenterOf(entry.getKey());
            Vec3 screen = mc.gameRenderer.projectPointToScreen(at);
            float dx = (float) screen.x * midX, dy = (float) -screen.y * midY;
            float length = (float) Math.sqrt(dx * dx + dy * dy);
            if (at.subtract(eye).dot(look) <= 0) { // behind you: point the other way
                dx = -dx;
                dy = -dy;
                length = g.guiWidth();
            }
            g.pose().pushMatrix();
            g.pose().translate(midX, midY);
            g.pose().rotate((float) Math.atan2(dy, dx));
            g.fill(0, 0, (int) Math.min(length, g.guiWidth()), 1, entry.getValue());
            g.pose().popMatrix();
        }
    }



    // overworld and end: aurora + spiral galaxy. nether: drifting plasma embers
    private void aurora(Minecraft mc) {
        double t = System.currentTimeMillis() / 2600.0, d = atmo.value;
        Vec3 c = mc.player.position();
        var rnd = new Random(7);
        try (var ignored = mc.collectPerTickGizmos()) {
            if (mc.level.dimension() == Level.NETHER) {
                for (int i = 0; i < 700 * d; i++) {
                    double a = rnd.nextDouble() * Math.PI * 2 + t * (0.1 + rnd.nextDouble() * 0.2);
                    double r = 5 + rnd.nextDouble() * 30;
                    double y = (rnd.nextDouble() * 30 + t * 2) % 30 - 8;
                    Vec3 v = c.add(Math.cos(a) * r, y, Math.sin(a) * r);
                    int color = i % 3 == 0 ? 0xFF4FC3 : i % 3 == 1 ? 0xA855F7 : 0xFFB8F0;
                    Gizmos.line(v, v.add(0, 0.12 + (i % 5) * 0.08, 0), 0xC0000000 | color, 3f);
                }
                return;
            }
            for (int band = 0; band < 2; band++)
                for (int i = 0; i < 200 * d; i++) {
                    double a = i * Math.PI * 2 / (200 * d);
                    double radius = 85 + band * 20 + 10 * Math.sin(a * 2 + t + band * 2);
                    double h = 5 + 2.5 * Math.sin(a * 5 + t * 1.5 + band);
                    Vec3 low = c.add(Math.cos(a) * radius, 35 + band * 12 + 6 * Math.sin(a * 3 - t + band), Math.sin(a) * radius);
                    float hue = (float) (0.82 + 0.1 * Math.sin(a + t * 0.5 + band));
                    int rgb = java.awt.Color.HSBtoRGB(hue, 0.7f, 1f) & 0xFFFFFF;
                    for (int l = 0; l < 3; l++)
                        Gizmos.line(low.add(0, h * l, 0), low.add(0, h * (l + 1), 0), (0x48 >> l) << 24 | rgb, 9f);
                }
            for (int i = 0; i < 1600 * d; i++) {
                double reach = Math.pow(rnd.nextDouble(), 1.6);
                double a = (i % 4) * Math.PI / 2 + reach * 6 + t * 0.12 + rnd.nextGaussian() * 0.22;
                Vec3 star = c.add(Math.cos(a) * reach * 95, 90 + rnd.nextGaussian() * 2.5, Math.sin(a) * reach * 95);
                int color = reach < 0.12 ? 0xFFE6FA : reach < 0.45 ? 0xFF6FD0 : i % 6 == 0 ? 0xFFFFFF : 0x9D5CFF;
                int shine = (int) (165 + 90 * Math.sin(t * 5 + i));
                Gizmos.line(star, star.add(0.4, 0, 0.4), shine << 24 | color, reach < 0.12 ? 7f : i % 23 == 0 ? 5f : 2.5f);
            }
            for (int i = 0; i < 350 * d; i++) {
                double a = rnd.nextDouble() * Math.PI * 2, up = rnd.nextDouble() * 1.3, r = 120;
                Vec3 star = c.add(Math.cos(a) * Math.cos(up) * r, Math.sin(up) * r, Math.sin(a) * Math.cos(up) * r);
                Gizmos.line(star, star.add(0.4, 0, 0), i % 4 == 0 ? 0xFFFF9BE0 : 0xC0E6D0FF, 2f);
            }
        }
    }

    private void infoHud(Minecraft mc, GuiGraphics g) {
        String text = mc.getFps() + " FPS | " + ping + " ms";
        int half = mc.font.width(text) / 2 + 3;
        g.pose().pushMatrix();
        g.pose().translate(g.guiWidth() / 2f, 1);
        g.pose().scale(info.value, info.value);
        g.fill(-half, 0, half, 11, 0x80200A3A);
        g.fill(-half, 11, half, 12, 0xFFFF5FD2);
        g.drawCenteredString(mc.font, text, 0, 2, 0xFFE4C4FF);
        g.pose().popMatrix();
    }

    private void nametags(Minecraft mc, GuiGraphics g, float partial) {
        var view = mc.getCameraEntity();
        for (Player pl : mc.level.players()) {
            if (pl == mc.player || pl.isInvisible() || pl.distanceTo(mc.player) > 64) continue;
            Vec3 at = pl.getPosition(partial).add(0, pl.getBbHeight() + 0.6, 0);
            if (at.subtract(view.getEyePosition(partial)).dot(view.getViewVector(partial)) <= 0) continue;
            Vec3 screen = mc.gameRenderer.projectPointToScreen(at);
            int x = (int) ((screen.x + 1) / 2 * g.guiWidth()), y = (int) ((1 - screen.y) / 2 * g.guiHeight());
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            g.pose().scale(tags.value, tags.value);
            x = 0;
            y = 0;
            String name = pl.getName().getString() + "  " + (int) Math.ceil(pl.getHealth()) + " HP";
            int half = mc.font.width(name) / 2 + 3;
            g.fill(x - half, y - 11, x + half, y, 0xB0200A3A);
            g.drawCenteredString(mc.font, name, x, y - 9, 0xFFFFFFFF);
            ItemStack[] items = { pl.getMainHandItem(), pl.getItemBySlot(EquipmentSlot.HEAD),
                pl.getItemBySlot(EquipmentSlot.CHEST), pl.getItemBySlot(EquipmentSlot.LEGS),
                pl.getItemBySlot(EquipmentSlot.FEET), pl.getOffhandItem() };
            for (int i = 0; i < items.length; i++) {
                ItemStack item = items[i];
                if (item.isEmpty()) continue;
                int ix = x - 54 + i * 18, iy = y - 31;
                g.renderItem(item, ix, iy);
                g.renderItemDecorations(mc.font, item, ix, iy);
                if (item.isDamageableItem()) {
                    int left = 100 - item.getDamageValue() * 100 / item.getMaxDamage();
                    g.drawCenteredString(mc.font, String.valueOf(left), ix + 8, iy - 9,
                            left > 50 ? 0xFF7CFF7C : left > 20 ? 0xFFFFD060 : 0xFFFF5050);
                }
            }
            g.pose().popMatrix();
        }
    }

    public static void onPong(long sent) {
        if (instance != null) instance.ping = (int) (System.currentTimeMillis() - sent);
    }

    public static int glowLevel() {
        return instance != null && instance.glow.on ? (int) instance.glow.value : 0;
    }

    public static float handScale() {
        return instance != null && instance.small.on ? instance.small.value : 1;
    }

    public static float fov(float base) {
        if (instance == null) return base;
        float out = base;
        if (instance.fovm.on) out = base * instance.fovm.value / Minecraft.getInstance().options.fov().get();
        if (instance.zoom.on) out *= instance.zoom.value;
        return Math.min(out, 170);
    }

    private DustParticleOptions dust(int i) {
        return new DustParticleOptions(i % 2 == 0 ? 0xFF4FC3 : 0xA855F7, 1f);
    }

    private void ring(Vec3 c, double r, int color) {
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI / 16, b = (i + 1) * Math.PI / 16;
            Gizmos.line(c.add(Math.cos(a) * r, 0, Math.sin(a) * r), c.add(Math.cos(b) * r, 0, Math.sin(b) * r), color, 3f);
        }
    }

    private void visuals(Minecraft mc) {
        var me = mc.player;
        path.add(me.position());
        while (path.size() > (trail.on ? (int) trail.value * 12 : 0)) path.remove(0);
        if (grounded && !me.onGround() && me.getDeltaMovement().y > 0)
            jumps.add(new double[] { me.getX(), me.getY() + 0.05, me.getZ(), 0 });
        grounded = me.onGround();
        jumps.removeIf(j -> ++j[3] > 14);
        if (mc.hitResult instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity l) {
            lastTarget = l;
            targetTime = 40;
        }
        if (targetTime > 0) targetTime--;
        try (var ignored = mc.collectPerTickGizmos()) {
            if (rings.on) for (var j : jumps) ring(new Vec3(j[0], j[1], j[2]), (0.3 + j[3] * 0.12) * rings.value, 0xFFFF5FD2);
            if (hat.on && !mc.options.getCameraType().isFirstPerson()) {
                Vec3 tip = me.position().add(0, me.getBbHeight() + 0.2 + hat.value * 0.4, 0), base = tip.add(0, -hat.value * 0.45, 0);
                double spin = System.currentTimeMillis() / 900.0;
                for (int i = 0; i < 72; i++) {
                    double a = i * Math.PI / 36;
                    Vec3 rim = base.add(Math.cos(a) * hat.value, 0, Math.sin(a) * hat.value);
                    int rgb = java.awt.Color.HSBtoRGB((float) (0.84 + 0.09 * Math.sin(a * 2 + spin)), 0.65f, 1f) & 0xFFFFFF;
                    Gizmos.line(tip, rim, 0x90000000 | rgb, 4f);
                }
                ring(base, hat.value, 0xFFFFD6F5);
                ring(base.add(0, -0.03, 0), hat.value * 1.04, 0xFFC060FF);
            }
            for (int i = 1; i < path.size(); i++) {
                if (path.get(i).distanceToSqr(path.get(i - 1)) > 16) continue;
                int alpha = 255 * i / path.size();
                for (double up = 0.1; up < 0.8; up += 0.3)
                    Gizmos.line(path.get(i - 1).add(0, up, 0), path.get(i).add(0, up, 0),
                            alpha << 24 | (up < 0.3 ? 0x8B3DFF : up < 0.6 ? 0xD94FE0 : 0xFF4FC3), 5f);
            }
            if (hitbox.on)
                for (Entity other : mc.level.entitiesForRendering())
                    if (other != me && wantsBox(other))
                        Gizmos.cuboid(other.getBoundingBox(), GizmoStyle.stroke(0xFFFF4FC3));
            if (pesp.on)
                for (Player other : mc.level.players())
                    if (other != me) Gizmos.cuboid(other.getBoundingBox(), GizmoStyle.stroke(0xFFFF5FD2)).setAlwaysOnTop();
            if (outline.on && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK)
                Gizmos.cuboid(hit.getBlockPos(), GizmoStyle.stroke(0xFFFF5FD2));
        }
    }

    private void pinkSlot(GuiGraphics g, int x, int y) {
        long now = System.currentTimeMillis();
        int a = (int) (70 + 45 * Math.sin(now / 350.0 + x * 0.08));
        g.fillGradient(x, y, x + 16, y + 16, a << 24 | 0xFF4FC3, a << 24 | 0x8B3DFF);
        g.fill(x - 1, y - 1, x + 17, y, 0xFFFF8FE0);
        g.fill(x - 1, y + 16, x + 17, y + 17, 0xFFA855F7);
        g.fill(x - 1, y, x, y + 16, 0xFFD96BEF);
        g.fill(x + 16, y, x + 17, y + 16, 0xFFD96BEF);
        int k = (int) ((now / 60 + x) % 40);
        if (k < 14) g.fill(x + k, y + 14 - k, x + k + 2, y + 16 - k, 0xFFFFFFFF);
    }

    private void box(GuiGraphics g, int x, int y, int w, int h, boolean lit) {
        g.fill(x, y, x + w, y + h, lit ? 0xD0C0399F : 0x90200A3A);
        g.fill(x, y + h - 1, x + w, y + h, 0xFFFF5FD2);
    }

    private void extraHud(Minecraft mc, GuiGraphics g) {
        int w = g.guiWidth(), h = g.guiHeight();
        if (totems.on) {
            int x = w / 2 - 8, y = h - 58;
            g.renderItem(new ItemStack(Items.TOTEM_OF_UNDYING), x - 40, y);
            g.drawString(mc.font, "x" + totems(mc), x - 22, y + 4, 0xFFFF7FD8);
        }
        if (coords.on) {
            var at = mc.player.blockPosition();
            g.drawString(mc.font, "XYZ " + at.getX() + " " + at.getY() + " " + at.getZ(), 4, h - 96, 0xFFFFB8EC);
        }
        if (pink.on)
            for (int i = 0; i < 9; i++) pinkSlot(g, w / 2 - 88 + i * 20, h - 19);
        if (keys.on) {
            var o = mc.options;
            KeyMapping[] k = { o.keyUp, o.keyLeft, o.keyDown, o.keyRight, o.keyJump };
            String[] label = { "W", "A", "S", "D", "SPACE" };
            int[][] at = { { 22, 0 }, { 2, 18 }, { 22, 18 }, { 42, 18 }, { 2, 36 } };
            for (int i = 0; i < 5; i++) {
                int x = at[i][0], y = h - 80 + at[i][1], wide = i == 4 ? 58 : 18;
                box(g, x, y, wide, 16, k[i].isDown());
                g.drawCenteredString(mc.font, label[i], x + wide / 2, y + 4, 0xFFFFD6F5);
            }
        }
        if (armorhud.on) {
            EquipmentSlot[] slots = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
            for (int i = 0; i < 4; i++) {
                ItemStack item = mc.player.getItemBySlot(slots[i]);
                int x = w / 2 + 98 + i * 19;
                box(g, x, h - 20, 18, 19, false);
                g.renderItem(item, x + 1, h - 19);
                g.renderItemDecorations(mc.font, item, x + 1, h - 19);
            }
        }
        if (targethud.on && targetTime > 0 && lastTarget != null) {
            int x = w / 2 + 12, y = h / 2 + 12;
            box(g, x, y, 110, 30, false);
            g.drawString(mc.font, lastTarget.getName().getString(), x + 5, y + 5, 0xFFFFD6F5);
            float hp = Math.min(1, lastTarget.getHealth() / lastTarget.getMaxHealth());
            g.fill(x + 5, y + 18, x + 105, y + 24, 0xFF3A1650);
            g.fillGradient(x + 5, y + 18, x + 5 + (int) (100 * hp), y + 24, 0xFFFF5FD2, 0xFFA855F7);
        }
    }

    // right-click settings are saved in config/nova.properties
    private void config(boolean save) {
        var file = FabricLoader.getInstance().getConfigDir().resolve("nova.properties");
        var props = new Properties();
        try {
            if (Files.exists(file))
                try (var in = Files.newInputStream(file)) { props.load(in); }
            if (save) props.setProperty("tracers", String.valueOf(tracers));
            else tracers = Boolean.parseBoolean(props.getProperty("tracers"));
            Plus.config(props, save);
            for (int i = 0; i < boxes.length; i++) {
                if (save) props.setProperty("box" + i, String.valueOf(boxes[i]));
                else boxes[i] = Boolean.parseBoolean(props.getProperty("box" + i, String.valueOf(boxes[i])));
            }
            for (Mod m : mods) {
                if (m != lunge && m != freecam) {
                    if (save) props.setProperty(m.id + ".on", String.valueOf(m.on));
                    else m.on = Boolean.parseBoolean(props.getProperty(m.id + ".on", String.valueOf(m.on)));
                }
                if (save) props.setProperty(m.id + ".list", String.valueOf(m.listed));
                else m.listed = !"false".equals(props.getProperty(m.id + ".list"));
                if (m.max == 0) continue;
                if (save) props.setProperty(m.id, String.valueOf(m.value));
                else m.value = Float.parseFloat(props.getProperty(m.id, String.valueOf(m.value)));
            }
            if (save)
                try (var out = Files.newOutputStream(file)) { props.store(out, "Nova"); }
        } catch (Exception e) {
            System.out.println("Quasar config: " + e);
        }
    }

    public static void onTotemPop() {
        Minecraft mc = Minecraft.getInstance();
        if (instance != null && instance.totem.on && mc.player != null) instance.autoTotem(mc, true);
    }

    private void sound(net.minecraft.sounds.SoundEvent event, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch));
    }

    private class Menu extends Screen {
        private final Screen parent;
        private final long opened = System.currentTimeMillis();
        private final float[] hover = new float[128], lit = new float[128];
        private int scroll;
        private Mod editing;

        Menu(Screen parent) {
            super(Component.literal("Quasar Client"));
            this.parent = parent;
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f);
        }

        private int tileX(int i) { return width / 2 - 102 + i % 3 * 104; }
        private int tileY(int i) { return height / 2 - 40 + (i / 3 - scroll) * 23; }
        private EditBox search;
        private String query = "";

        @Override
        protected void init() {
            search = new EditBox(font, width / 2 - 80, height / 2 - 62, 160, 16, Component.literal("Search"));
            search.setHint(Component.literal("Search modules..."));
            search.setValue(query);
            search.setResponder(text -> { query = text; scroll = 0; });
            addRenderableWidget(search);
            setInitialFocus(search);
        }

        private boolean visible(int i) { return i / 3 >= scroll && i / 3 < scroll + 6; }
        private int popX() { return width / 2 + 372 <= width ? width / 2 + 216 : width / 2 - 75; }
        private int popY() { return height / 2 - 47; }
        private int popH() {
            if (editing != null && Plus.OPTIONS.containsKey(editing.id)) return 78 + Plus.OPTIONS.get(editing.id).size() * 16;
            return editing == hitbox ? 160 : 94;
        }
        private boolean binding;

        private boolean whole(Mod m) { return Plus.whole(m.id) || m.max > 10 || m == speed || m == crystals || m == trail || m == glow; }

        private void row(GuiGraphics g, int y, String text, boolean lit) {
            g.fill(popX() + 6, y, popX() + 144, y + 14, lit ? 0xF0A0338A : 0xF02A1648);
            g.drawCenteredString(font, text, popX() + 75, y + 3, 0xFFFFFFFF);
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            if (!binding || editing == null) return super.keyPressed(event);
            editing.key.setKey(event.key() == 256 ? InputConstants.UNKNOWN : InputConstants.getKey(event));
            KeyMapping.resetMapping();
            minecraft.options.save();
            binding = false;
            return true;
        }

        private void set(float v) {
            float step = whole(editing) ? 1 : 0.05f;
            editing.value = Math.max(editing.min, Math.min(editing.max, Math.round(v / step) * step));
        }

        @Override
        public boolean mouseScrolled(double mx, double my, double sx, double sy) {
            if (editing != null && editing.max > 0) set(editing.value + (float) sy * (whole(editing) ? 1 : 0.05f));
            else scroll = Math.max(0, Math.min((shown().size() + 3) / 3 - 6, scroll - (int) Math.signum(sy)));
            return true;
        }

        @Override
        public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
            if (editing == null || editing.max == 0) return super.mouseDragged(event, dx, dy);
            double px = event.x() - popX(), py = event.y() - popY();
            if (py > 18 && py <= 46) set(editing.min + (float) ((px - 10) / 130) * (editing.max - editing.min));
            return true;
        }

        @Override
        public void removed() { config(true); }

        private final String[] cats = { "All", "Combat", "Movement", "Player", "Visuals", "HUD", "Base" };
        private String category = "All";

        private String categoryOf(Mod m) {
            String id = " " + m.id + " ";
            if (" totem crystal anchor aura dtap mace lungeswap shield elytra optimizer speed autoinvtotem openinvtotem reach trigger ".contains(id)) return "Combat";
            if (" nofall sprint flight fastmove step spider velocity scaffold ".contains(id)) return "Movement";
            if (" freecam fastxp fastuse respawn autotool autoeat ".contains(id)) return "Player";
            if (" hud tags info targethud armorhud keys coords totems ".contains(id)) return "HUD";
            if (" sus bettersus scanner primechunk blockent light geode ".contains(id)) return "Base";
            return "Visuals";
        }

        private List<Mod> shown() {
            return mods.stream().filter(m -> category.equals("All") || !query.isEmpty() || categoryOf(m).equals(category))
                .filter(m -> m.name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();
        }
        private boolean over(int i, double mx, double my) {
            return visible(i) && mx >= tileX(i) && mx < tileX(i) + 100 && my >= tileY(i) && my < tileY(i) + 20;
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float delta) {
            float open = ease((System.currentTimeMillis() - opened) / 350f);
            int top = height / 2 - 108 - (int) ((1 - open) * 40);
            g.fill(width / 2 - 212, top, width / 2 + 212, top + 216, 0xD00B0818);
            g.fillGradient(width / 2 - 212, top, width / 2 + 212, top + 40, 0xB06A1BD1, 0x00000000);
            float hue = System.currentTimeMillis() % 5000 / 5000f;
            int accent = 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.55f, 1f);
            g.fill(width / 2 - 212, top, width / 2 + 212, top + 2, accent);
            g.drawCenteredString(font, "✦ Q U A S A R  C L I E N T ✦", width / 2, top + 10, accent);
            g.drawCenteredString(font, "Made by @sebiiinbb", width / 2, top + 24, 0xFFD8C8FF);
            var list = shown();
            for (int i = 0; i <= list.size(); i++) {
                Mod m = i < list.size() ? list.get(i) : null;
                int k = m == null ? mods.size() : mods.indexOf(m);
                float in = ease((System.currentTimeMillis() - opened - i * 18) / 300f);
                if (in <= 0 || !visible(i)) continue;
                hover[k] += ((over(i, mx, my) ? 1 : 0) - hover[k]) * 0.2f;
                lit[k] += ((m != null && m.on ? 1 : 0) - lit[k]) * 0.15f;
                int x = tileX(i) - (int) ((1 - in) * 30), y = tileY(i) - (int) (hover[k] * 2);
                g.fill(x, y, x + 100, y + 20, 0xFF1A1430);
                g.fill(x, y, x + (int) (100 * lit[k]), y + 20, 0xFF4B1F8F);
                g.fill(x, y, x + 100, y + 20, (int) (hover[k] * 50) << 24 | 0xFFFFFF);
                g.fill(x, y + 18, x + (int) (100 * Math.max(hover[k], lit[k])), y + 20, accent);
                String name = m == null ? "Change Keys" : m == lunge ? "Lunge Swap [G]" : m.name;
                fitted(g, name, x + 50, y + 6, 96, m != null && m.on ? 0xFFFFFFFF : 0xFFB8AED0);
            }
            for (int k = 0; k < cats.length; k++) {
                int x = width / 2 - 206, y = height / 2 - 40 + k * 20;
                boolean active = category.equals(cats[k]);
                g.fill(x, y, x + 96, y + 18, active ? 0xFF6A2AAE : 0xFF120C24);
                g.fill(x, y, x + 3, y + 18, active ? 0xFFFF5FD2 : 0xFF4B1F8F);
                g.drawString(font, cats[k], x + 10, y + 5, active ? 0xFFFFFFFF : 0xFFB8AED0);
            }
            super.render(g, mx, my, delta); // search box
            g.drawCenteredString(font, "Right-click: settings  |  Scroll: more", width / 2, height / 2 + 99, 0xFF9C86C8);
            if (editing != null) {
                int x = popX(), y = popY();
                g.fill(x, y, x + 150, y + popH(), 0xF8180A2E);
                g.fill(x, y, x + 150, y + 2, 0xFFFF5FD2);
                String title = editing.name;
                if (editing.max > 0) {
                    title += ": " + String.format(Locale.ROOT, whole(editing) ? "%.0f" : "%.2f", editing.value);
                    g.fill(x + 10, y + 28, x + 140, y + 34, 0xFF3A1650);
                    int fill = (int) (130 * (editing.value - editing.min) / (editing.max - editing.min));
                    g.fillGradient(x + 10, y + 28, x + 10 + fill, y + 34, 0xFFFF5FD2, 0xFFA855F7);
                    g.fill(x + 8 + fill, y + 25, x + 12 + fill, y + 37, 0xFFFFFFFF);
                } else g.drawCenteredString(font, "No slider for this one", x + 75, y + 27, 0xFF9C86C8);
                fitted(g, title, x + 75, y + 9, 144, 0xFFFFD6F5);
                row(g, y + 44, "Show in HUD list: " + (editing.listed ? "ON" : "OFF"), editing.listed);
                row(g, y + 60, binding ? "Press a key (Esc = none)" : "Key: " + editing.key.getTranslatedKeyMessage().getString(), binding);
                if (editing == hitbox)
                    for (int i = 0; i < boxes.length; i++)
                        row(g, y + 76 + i * 16, boxNames[i] + ": " + (boxes[i] ? "ON" : "OFF"), boxes[i]);
                if (Plus.OPTIONS.containsKey(editing.id)) {
                    int r = 0;
                    for (var o : Plus.OPTIONS.get(editing.id).entrySet())
                        row(g, y + 76 + r++ * 16, o.getKey() + ": " + (o.getValue() ? "ON" : "OFF"), o.getValue());
                }
                if (editing == esp) row(g, y + 76, "Tracers: " + (tracers ? "ON" : "OFF"), tracers);
            }
        }

        private void fitted(GuiGraphics g, String text, int x, int y, int max, int color) {
            float scale = Math.min(1f, (float) max / font.width(text));
            g.pose().pushMatrix();
            g.pose().translate(x, y + 4 - 4 * scale);
            g.pose().scale(scale, scale);
            g.drawCenteredString(font, text, 0, 0, color);
            g.pose().popMatrix();
        }

        private float ease(float t) {
            float k = 1 - Math.max(0, Math.min(1, t));
            return 1 - k * k * k;
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
            if (editing != null) {
                double px = event.x() - popX(), py = event.y() - popY();
                if (px < 0 || px > 150 || py < 0 || py > popH()) editing = null;
                else if (py > 18 && py <= 40 && editing.max > 0) set(editing.min + (float) ((px - 10) / 130) * (editing.max - editing.min));
                else if (py >= 44 && py < 58) editing.listed = !editing.listed;
                else if (py >= 60 && py < 74) binding = true;
                else if (py >= 76 && Plus.OPTIONS.containsKey(editing.id)) {
                    int i = (int) (py - 76) / 16, r = 0;
                    for (var o : Plus.OPTIONS.get(editing.id).entrySet())
                        if (r++ == i) o.setValue(!o.getValue());
                }
                else if (py >= 76 && editing == esp) tracers = !tracers;
                else if (py >= 76 && editing == hitbox) {
                    int i = (int) (py - 76) / 16;
                    if (i < boxes.length) boxes[i] = !boxes[i];
                }
                return true;
            }
            for (int k = 0; k < cats.length; k++) {
                double px = event.x() - (width / 2 - 206), py = event.y() - (height / 2 - 40 + k * 20);
                if (px < 0 || px >= 96 || py < 0 || py >= 18) continue;
                category = cats[k];
                scroll = 0;
                sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.2f);
                return true;
            }
            var list = shown();
            for (int i = 0; i <= list.size(); i++) {
                if (!over(i, event.x(), event.y())) continue;
                if (i == list.size()) {
                    sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f);
                    minecraft.setScreen(new KeyBindsScreen(this, minecraft.options));
                } else {
                    Mod m = list.get(i);
                    if (event.button() == 1) {
                        editing = m;
                        binding = false;
                        return true;
                    }
                    Nova.this.toggle(minecraft, m);
                    sound(SoundEvents.NOTE_BLOCK_PLING.value(), m.on ? 1.6f : 0.8f);
                }
                return true;
            }
            return super.mouseClicked(event, doubled);
        }

        @Override
        public void onClose() { minecraft.setScreen(parent); }
    }
}
