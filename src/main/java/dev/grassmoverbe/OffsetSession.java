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
    private static volatile OffsetVersionRange versionRange = OffsetVersionRange.CURRENT;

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

    public static OffsetVersionRange versionRange() {
        return versionRange;
    }

    static boolean setVersionRange(OffsetVersionRange range) {
        if (range == versionRange) {
            return false;
        }
        versionRange = range;
        return true;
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

    public OffsetSteps steps(FoliageProfile profile, BlockState state, BlockPos pos, OffsetGrid grid, OffsetVersionRange range) {
        BlockPos anchor = profile.anchor(state, pos);
        if (edits.preview) {
            return grid.sample(anchor, range);
        }
        return edits.steps.getOrDefault(anchor, grid.middle());
    }

    static final class Edits {
        volatile Map<BlockPos, OffsetSteps> steps = new ConcurrentHashMap<>();
        volatile boolean preview;

        void replace(Map<BlockPos, OffsetSteps> imported) {
            steps = new ConcurrentHashMap<>(imported);
        }
    }
}
