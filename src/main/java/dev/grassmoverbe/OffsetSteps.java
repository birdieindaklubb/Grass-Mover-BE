package dev.grassmoverbe;

import net.minecraft.core.Direction;

public record OffsetSteps(int x, int y, int z, int drop) {
    public static final int COUNT = 16;
    public static final int AUTO_DROP = -1;
    public static final OffsetSteps MIDDLE = new OffsetSteps(7, 7, 7, AUTO_DROP);
    public static final OffsetSteps GRASS_MIDDLE = MIDDLE.withDrop(1);

    public OffsetSteps {
        if (!valid(x) || !valid(y) || !valid(z) || drop < AUTO_DROP || drop > 3) {
            throw new IllegalArgumentException("Expected offset indices 0–15 and a grass drop from 0–3.");
        }
    }

    public OffsetSteps move(Direction direction) {
        int step = direction.getAxisDirection().getStep();
        return switch (direction.getAxis()) {
            case X -> new OffsetSteps(wrap(x + step), y, z, drop);
            case Y -> new OffsetSteps(x, wrap(y + step), z, drop);
            case Z -> new OffsetSteps(x, y, wrap(z + step), drop);
        };
    }

    public OffsetSteps moveDrop(Direction face, int currentDrop) {
        return withDrop(Math.floorMod(currentDrop - face.getStepY(), 4));
    }

    public OffsetSteps withDrop(int drop) {
        return new OffsetSteps(x, y, z, drop);
    }

    private static boolean valid(int value) {
        return value >= 0 && value < COUNT;
    }

    private static int wrap(int value) {
        return Math.floorMod(value, COUNT);
    }
}
