package dev.onlynelchilling.redischat.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class LegacyToMiniMessageConverterTest {

    private LegacyToMiniMessageConverter converter;

    @BeforeEach
    void setUp() {
        converter = new LegacyToMiniMessageConverter();
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                    "&aVerde|<green>Verde",
                    "&lBold&aVerde|<bold>Bold<reset><green>Verde",
                    "&lBold&rPlain|<bold>Bold<reset>Plain",
                    "&#ff0000Rosso|<reset><#ff0000>Rosso",
                    "§x§f§f§0§0§0§0Oro|<reset><#ff0000>Oro",
                    "\\&e|&e",
                    "<3 &cCuore|\\<3 <reset><red>Cuore",
                    "Tom & Jerry|Tom & Jerry",
                    "<gradient:#ff0000:#00ff00>Hi</gradient>|<gradient:#ff0000:#00ff00>Hi</gradient>"
            }
    )
    void convertsLegacyAndHexAccordingToSpecificationTable(String input, String expectedMiniMessage) {
        String actual = converter.convert(input);

        assertEquals(expectedMiniMessage, actual);
    }

    @Test
    void roundTripParsingProducesExpectedAdventureComponents() {
        MiniMessage miniMessage = MiniMessage.miniMessage();
        PlainTextComponentSerializer plainSerializer = PlainTextComponentSerializer.plainText();

        Component greenText = miniMessage.deserialize(converter.convert("&aVerde"));
        assertEquals("Verde", plainSerializer.serialize(greenText));
        assertEquals(NamedTextColor.GREEN, greenText.color());

        Component boldThenGreen = miniMessage.deserialize(converter.convert("&lBold&aVerde"));
        assertEquals("BoldVerde", plainSerializer.serialize(boldThenGreen));

        Component hexText = miniMessage.deserialize(converter.convert("&#ff0000Rosso"));
        assertEquals("Rosso", plainSerializer.serialize(hexText));
        assertEquals(TextColor.color(0xff0000), hexText.color());

        Component heartText = miniMessage.deserialize(converter.convert("<3 &cCuore"));
        assertEquals("<3 Cuore", plainSerializer.serialize(heartText));

        Component gradientText = miniMessage.deserialize(converter.convert("<gradient:#ff0000:#00ff00>Hi</gradient>"));
        assertEquals("Hi", plainSerializer.serialize(gradientText));
    }

    @Test
    void reopensActiveDecorationsAfterColorWhenConfiguredOrResetsCleanly() {
        String converted = converter.convert("&lBold&rPlain");
        Component parsed = MiniMessage.miniMessage().deserialize(converted);

        assertEquals("BoldPlain", PlainTextComponentSerializer.plainText().serialize(parsed));
        assertTrue(parsed.hasDecoration(TextDecoration.BOLD)
                || parsed.children().getFirst().hasDecoration(TextDecoration.BOLD));
    }
}
