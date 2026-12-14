package dev.grassmoverbe;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

public final class OffsetSession {
    private static volatile OffsetSession active;

    final ClientLevel level;
    private final IntegratedServer server;
    final Edits edits;

    OffsetSession(ClientLevel level, IntegratedServer server, Edits edits) {
        this.level = level;
        this.server = server;
        this.edits = edits;
    }

    static void setActive(OffsetSession session) {
        active = session;
    }

    static OffsetSession current() {
        return active;
    }

    public static OffsetSession forModel() {
        OffsetSession session = active;
        if (session != null && session.server != null && session.server.isSameThread()) {
            return null;
        }
        return session;
    }

    public static OffsetSession forShape(BlockGetter world) {
        OffsetSession session = active;
        if (session == null || world == session.level) {
            return session;
        }
        if (world instanceof ServerLevel serverLevel
            && serverLevel.getServer() == session.server
            && serverLevel.dimension().equals(session.level.dimension())) {
            return session;
        }
        return null;
    }

    public OffsetSteps steps(FoliageProfile profile, BlockState state, BlockPos pos) {
        if (edits.preview) {
            return BedrockOffsets.at(pos);
        }
        OffsetSteps middle = profile.hasGrassMeshDrop() ? OffsetSteps.GRASS_MIDDLE : OffsetSteps.MIDDLE;
        return edits.steps.getOrDefault(profile.anchor(state, pos), middle);
    }

    static final class Edits {
        volatile Map<BlockPos, OffsetSteps> steps = new ConcurrentHashMap<>();
        volatile boolean preview;

        void replace(Map<BlockPos, OffsetSteps> imported) {
            steps = new ConcurrentHashMap<>(imported);
        }
    }
}
