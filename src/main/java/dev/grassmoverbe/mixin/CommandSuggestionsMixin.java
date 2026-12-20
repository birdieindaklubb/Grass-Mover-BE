package dev.grassmoverbe.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import dev.grassmoverbe.OffsetVersionRange;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CommandSuggestions.class)
abstract class CommandSuggestionsMixin {
    @Shadow @Final private EditBox input;

    @Unique private static final Map<String, Integer> grassMoverBE$releaseOrder = Arrays.stream(OffsetVersionRange.values())
        .collect(Collectors.toUnmodifiableMap(OffsetVersionRange::commandName, OffsetVersionRange::ordinal));

    @ModifyReturnValue(method = "sortSuggestions", at = @At("RETURN"))
    private List<Suggestion> grassMoverBE$sortVersionRanges(List<Suggestion> original, Suggestions suggestions) {
        String text = input.getValue();
        int start = suggestions.getRange().getStart();
        if (start > text.length() || !text.substring(0, start).stripTrailing().equals("/offset versionrange")) {
            return original;
        }

        var sorted = new ArrayList<>(original);
        sorted.sort(Comparator.comparingInt(suggestion -> grassMoverBE$releaseOrder.getOrDefault(suggestion.getText(), Integer.MAX_VALUE)));
        return sorted;
    }
}
