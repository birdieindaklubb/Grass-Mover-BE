package dev.grassmoverbe;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;

public final class GrassMoverBEClient implements ClientModInitializer {
    private static final String MOD_ID = "grassmoverbe";
    private static final String MESSAGE = "message." + MOD_ID + ".";
    private static final Direction[] DIRECTIONS = {
        null, Direction.EAST, Direction.UP, Direction.SOUTH, Direction.WEST, Direction.DOWN, Direction.NORTH
    };

    private static final Map<ResourceKey<Level>, OffsetSession.Edits> DIMENSIONS = new HashMap<>();
    private static ClientPacketListener connection;
    private static int directionIndex;
    private static OffsetFiles files;

    private KeyMapping direction;
    private KeyMapping reset;
    private KeyMapping export;
    private KeyMapping importKey;
    private KeyMapping reload;
    private KeyMapping preview;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(ResourceLocation.fromNamespaceAndPath(MOD_ID, "controls"));
        direction = bind(category, "direction", GLFW.GLFW_KEY_G);
        reset = bind(category, "reset", GLFW.GLFW_KEY_L);
        export = bind(category, "export", GLFW.GLFW_KEY_O);
        importKey = bind(category, "import", GLFW.GLFW_KEY_I);
        reload = bind(category, "reload", GLFW.GLFW_KEY_P);
        preview = bind(category, "preview", GLFW.GLFW_KEY_B);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        registerVersionCommand();
    }

    private static void registerVersionCommand() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            var versionRange = ClientCommandManager.literal("versionrange").executes(context -> {
                context.getSource().sendFeedback(Component.translatable(MESSAGE + "versionrange_current",
                    OffsetSession.versionRange().commandName()));
                return 1;
            });
            for (OffsetVersionRange range : OffsetVersionRange.values()) {
                versionRange.then(ClientCommandManager.literal(range.commandName()).executes(context -> {
                    Minecraft client = context.getSource().getClient();
                    if (OffsetSession.setVersionRange(range) && client.level != null) {
                        client.levelRenderer.allChanged();
                    }
                    context.getSource().sendFeedback(Component.translatable(MESSAGE + "versionrange_set",
                        range.commandName()));
                    return 1;
                }));
            }
            dispatcher.register(ClientCommandManager.literal("offset").then(versionRange));
        });
    }

    private void tick(Minecraft client) {
        OffsetSession current = currentSession(client);
        if (current == null || client.player == null) {
            return;
        }
        while (direction.consumeClick()) {
            directionIndex = (directionIndex + 1) % DIRECTIONS.length;
            Direction lock = DIRECTIONS[directionIndex];
            Component label = lock == null ? Component.translatable(MESSAGE + "face")
                : Component.literal((lock.getAxisDirection() == Direction.AxisDirection.POSITIVE ? "+" : "−")
                    + lock.getAxis().name());
            show(client, "direction", label);
        }
        while (preview.consumeClick()) {
            current.edits.preview = !current.edits.preview;
            client.levelRenderer.allChanged();
            showPreview(client, current);
        }
        while (reset.consumeClick()) {
            int count = current.edits.steps.size();
            current.edits.replace(Map.of());
            client.levelRenderer.allChanged();
            show(client, "reset", count);
        }
        while (reload.consumeClick()) {
            reloadFiles(client, true);
        }
        while (export.consumeClick()) {
            export(client, current);
        }
        while (importKey.consumeClick()) {
            importEdits(client, current);
        }
    }

    public static boolean handlePress(Minecraft client) {
        BlockHitResult hit = target(client);
        if (hit == null) {
            return false;
        }

        OffsetSession current = currentSession(client);
        BlockPos pos = hit.getBlockPos();
        BlockState state = current.level.getBlockState(pos);
        FoliageProfile profile = FoliageProfile.forState(state);
        if (current.edits.preview) {
            showPreview(client, current);
            return true;
        }

        Direction lock = DIRECTIONS[directionIndex];
        Direction move = lock == null ? hit.getDirection() : lock;
        OffsetVersionRange range = OffsetSession.versionRange();
        OffsetGrid grid = profile.grid(range);
        OffsetSteps steps = current.steps(profile, state, pos, grid, range);
        boolean hasVerticalOffset = grid.hasVerticalOffset();
        if (grid.hasGrassMeshDrop() && client.hasShiftDown()) {
            if (move.getAxis().isVertical()) {
                steps = steps.moveDrop(move, grid.grassDrop(pos, steps));
                show(client, "drop", steps.drop());
            } else {
                steps = steps.withDrop(OffsetSteps.AUTO_DROP);
                show(client, "drop_auto", grid.grassDrop(pos, steps));
            }
        } else if (move.getAxis().isVertical() && !hasVerticalOffset) {
            show(client, "fixed_y");
            return true;
        } else {
            steps = grid.move(steps, move);
            Object y = hasVerticalOffset ? steps.y() : "—";
            show(client, "position", steps.x(), y, steps.z());
        }

        BlockPos anchor = profile.anchor(state, pos);
        current.edits.steps.put(anchor, steps);
        int top = anchor.getY() + (profile == FoliageProfile.DOUBLE_PLANT ? 1 : 0);
        client.levelRenderer.setBlocksDirty(anchor.getX(), anchor.getY(), anchor.getZ(), anchor.getX(), top, anchor.getZ());
        return true;
    }

    public static boolean hasEditTarget(Minecraft client) {
        return target(client) != null;
    }

    private static BlockHitResult target(Minecraft client) {
        if (client.level == null || client.player == null || client.gameMode == null || client.gameMode.isDestroying()
            || client.player.isSpectator() || !client.player.getMainHandItem().isEmpty()
            || !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        return FoliageProfile.forState(client.level.getBlockState(hit.getBlockPos())).editable() ? hit : null;
    }

    private static OffsetSession currentSession(Minecraft client) {
        ClientPacketListener listener = client.getConnection();
        OffsetSession session = OffsetSession.current();
        if (listener != connection || client.level == null) {
            connection = listener;
            DIMENSIONS.clear();
            session = null;
            OffsetSession.setActive(null);
        }
        if (client.level != null && (session == null || session.level != client.level)) {
            OffsetSession.Edits edits = DIMENSIONS.computeIfAbsent(client.level.dimension(), dimension -> new OffsetSession.Edits());
            session = new OffsetSession(client.level, client.getSingleplayerServer(), edits);
            OffsetSession.setActive(session);
            client.levelRenderer.allChanged();
        }
        if (files == null) {
            files = OffsetFiles.defaults(client.gameDirectory.toPath());
            reloadFiles(client, false);
        }
        return session;
    }

    private static void reloadFiles(Minecraft client, boolean reportSuccess) {
        try {
            files = OffsetFiles.load(client.gameDirectory.toPath());
            if (reportSuccess) {
                show(client, "reload");
            }
        } catch (IOException | IllegalArgumentException failure) {
            if (client.player != null) {
                show(client, "failed", failure.getMessage());
            }
        }
    }

    private static void export(Minecraft client, OffsetSession current) {
        try {
            Path file = files.export(scope(client, current), current.edits.steps);
            client.player.displayClientMessage(Component.translatable(MESSAGE + "export", current.edits.steps.size(),
                Component.literal(file.toString()).withStyle(style -> style.withClickEvent(new ClickEvent.OpenFile(file)))), false);
        } catch (IOException | IllegalArgumentException failure) {
            show(client, "failed", failure.getMessage());
        }
    }

    private static void importEdits(Minecraft client, OffsetSession current) {
        try {
            Path file = files.importSource(scope(client, current));
            Map<BlockPos, OffsetSteps> imported = OffsetFiles.read(file);
            current.edits.replace(imported);
            client.levelRenderer.allChanged();
            client.player.displayClientMessage(Component.translatable(MESSAGE + "import", imported.size(), file.getFileName().toString()), false);
        } catch (IOException | IllegalArgumentException failure) {
            show(client, "failed", failure.getMessage());
        }
    }

    private static String scope(Minecraft client, OffsetSession current) {
        IntegratedServer server = client.getSingleplayerServer();
        String identity;
        if (server != null) {
            identity = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().toString();
        } else if (client.getCurrentServer() != null) {
            identity = client.getCurrentServer().ip;
        } else {
            identity = "multiplayer";
        }
        String dimension = current.level.dimension().location().toString();
        return safeName(dimension) + "-" + Integer.toUnsignedString(identity.hashCode(), 16);
    }

    private static String safeName(String name) {
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private static KeyMapping bind(KeyMapping.Category category, String key, int defaultKey) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping("key." + MOD_ID + "." + key,
            InputConstants.Type.KEYSYM, defaultKey, category));
    }

    private static void show(Minecraft client, String key, Object... args) {
        client.player.displayClientMessage(Component.translatable(MESSAGE + key, args), true);
    }

    private static void showPreview(Minecraft client, OffsetSession current) {
        if (current.edits.preview) {
            show(client, "preview_on", Component.keybind("key." + MOD_ID + ".preview"));
        } else {
            show(client, "preview_off");
        }
    }
}
