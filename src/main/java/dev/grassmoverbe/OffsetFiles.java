package dev.grassmoverbe;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;

record OffsetFiles(Path gameDirectory, Path exportDirectory, Path importFile) {
    // Keep existing export and configuration paths accessible after the rename.
    private static final String DEFAULT_EXPORT_DIRECTORY = "manual-foliage-offsets";
    private static final String CONFIG_FILE = "config/manual-foliage-offsets.properties";
    private static final DateTimeFormatter FILE_TIME =
        DateTimeFormatter.ofPattern("uuuuMMdd-HHmmss-SSSSSSSSS", Locale.ROOT).withZone(ZoneOffset.UTC);

    private static final Comparator<BlockPos> POSITION_ORDER = Comparator.<BlockPos>comparingInt(BlockPos::getX)
        .thenComparingInt(BlockPos::getY).thenComparingInt(BlockPos::getZ);

    static OffsetFiles defaults(Path gameDirectory) {
        return new OffsetFiles(gameDirectory, gameDirectory.resolve(DEFAULT_EXPORT_DIRECTORY), null);
    }

    static OffsetFiles load(Path gameDirectory) throws IOException {
        Path config = gameDirectory.resolve(CONFIG_FILE);
        if (Files.notExists(config)) {
            return defaults(gameDirectory);
        }

        Properties values = new Properties();
        try (BufferedReader reader = Files.newBufferedReader(config)) {
            values.load(reader);
        }
        String export = values.getProperty("exportDirectory", "").trim();
        String input = values.getProperty("importFile", "").trim();
        Path outputDirectory = gameDirectory.resolve(export.isEmpty() ? DEFAULT_EXPORT_DIRECTORY : export).normalize();
        Path inputFile = input.isEmpty() ? null : gameDirectory.resolve(input).normalize();
        return new OffsetFiles(gameDirectory, outputDirectory, inputFile);
    }

    Path export(String scope, Map<BlockPos, OffsetSteps> edits) throws IOException {
        StringBuilder text = new StringBuilder();
        edits.entrySet().stream().sorted(Map.Entry.comparingByKey(POSITION_ORDER)).forEach(entry -> {
            BlockPos pos = entry.getKey();
            OffsetSteps steps = entry.getValue();
            text.append(String.format(Locale.ROOT, "%12d%12d%12d%12d%12d%12d",
                pos.getX(), pos.getY(), pos.getZ(), steps.x(), steps.y(), steps.z()));
            if (steps.drop() != OffsetSteps.AUTO_DROP) {
                text.append(String.format(Locale.ROOT, "%12d", steps.drop()));
            }
            text.append('\n');
        });

        Path directory = Files.createDirectories(exportDirectory.resolve(scope));
        Path output = Files.createTempFile(directory, "offsets-" + FILE_TIME.format(Instant.now()) + "-", ".txt");
        try {
            return Files.writeString(output, text);
        } catch (IOException failure) {
            try {
                Files.deleteIfExists(output);
            } catch (IOException cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw failure;
        }
    }

    Path importSource(String scope) throws IOException {
        if (importFile != null) {
            return importFile;
        }
        Path directory = exportDirectory.resolve(scope);
        if (Files.isDirectory(directory)) {
            try (Stream<Path> files = Files.list(directory)) {
                Path latest = files.filter(Files::isRegularFile).filter(OffsetFiles::isExport)
                    .max(Comparator.comparing(path -> path.getFileName().toString())).orElse(null);
                if (latest != null) {
                    return latest;
                }
            }
        }
        Path legacy = gameDirectory.resolve("offsets.txt");
        if (Files.isRegularFile(legacy)) {
            return legacy;
        }
        throw new IOException("No export found for this world and dimension.");
    }

    static Map<BlockPos, OffsetSteps> read(Path file) throws IOException {
        Map<BlockPos, OffsetSteps> result = new HashMap<>();
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            int row = 0;
            String line;
            while ((line = reader.readLine()) != null) {
                row++;
                if (line.isBlank()) {
                    continue;
                }
                String[] fields = line.strip().split("\\s+");
                try {
                    if (fields.length != 6 && fields.length != 7) {
                        throw new IllegalArgumentException("Expected 6 or 7 integers.");
                    }
                    BlockPos pos = new BlockPos(Integer.parseInt(fields[0]), Integer.parseInt(fields[1]),
                        Integer.parseInt(fields[2]));
                    int drop = fields.length == 7 ? Integer.parseInt(fields[6]) : OffsetSteps.AUTO_DROP;
                    OffsetSteps steps = new OffsetSteps(Integer.parseInt(fields[3]), Integer.parseInt(fields[4]),
                        Integer.parseInt(fields[5]), drop);
                    result.put(pos, steps);
                } catch (IllegalArgumentException failure) {
                    throw new IOException(file.getFileName() + " line " + row + ". " + failure.getMessage(), failure);
                }
            }
        }
        return result;
    }

    private static boolean isExport(Path path) {
        String filename = path.getFileName().toString();
        return filename.startsWith("offsets-") && filename.endsWith(".txt");
    }
}
