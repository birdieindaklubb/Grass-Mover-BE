package dev.grassmoverbe;

public enum OffsetVersionRange {
    PE_TO_1_0("0.14.0-1.0", OffsetGrid.LEGACY_LINEAR_GRASS),
    BEDROCK_1_2_TO_1_6("1.2-1.6", OffsetGrid.LEGACY_LINEAR_GRASS),
    BEDROCK_1_7_TO_1_9("1.7-1.9", OffsetGrid.LEGACY_EARLY_GRASS),
    BEDROCK_1_10_TO_1_14("1.10-1.14.60", OffsetGrid.LEGACY_EARLY_GRASS),
    BEDROCK_1_16_TO_1_21_51("1.16-1.21.51", OffsetGrid.LEGACY_GRASS),
    BEDROCK_1_21_60_TO_1_21_62("1.21.60-1.21.62", OffsetGrid.LEGACY_GRASS),
    BEDROCK_1_21_70_TO_1_21_73("1.21.70-1.21.73", OffsetGrid.LEGACY_GRASS),
    BEDROCK_1_21_80_TO_1_21_114("1.21.80-1.21.114", OffsetGrid.MODERN_GRASS),
    CURRENT("26.30-current", OffsetGrid.MODERN_GRASS);

    private final String commandName;
    private final OffsetGrid shortGrassGrid;

    OffsetVersionRange(String commandName, OffsetGrid shortGrassGrid) {
        this.commandName = commandName;
        this.shortGrassGrid = shortGrassGrid;
    }

    public String commandName() {
        return commandName;
    }

    public boolean isModern() {
        return compareTo(BEDROCK_1_21_80_TO_1_21_114) >= 0;
    }

    boolean wrapsModernX() {
        return this == BEDROCK_1_21_80_TO_1_21_114;
    }

    boolean usesDoublePlantY() {
        return this != PE_TO_1_0;
    }

    OffsetGrid shortGrassGrid() {
        return shortGrassGrid;
    }

    public boolean usesLegacyArtwork() {
        return compareTo(BEDROCK_1_10_TO_1_14) < 0;
    }

    public boolean usesNarrowCrosses() {
        return compareTo(BEDROCK_1_21_70_TO_1_21_73) < 0;
    }

    public boolean usesLegacyCrossFaces() {
        return compareTo(BEDROCK_1_21_60_TO_1_21_62) < 0;
    }
}
