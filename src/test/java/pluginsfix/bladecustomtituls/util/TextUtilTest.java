package pluginsfix.bladecustomtituls.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;
import pluginsfix.bladecustomtituls.service.MessageService;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TextUtilTest {

    @Test
    void parseItemDisablesItalic() {
        Component component = TextUtil.parseItem("&#FF7000Титул");
        assertThat(component.decoration(TextDecoration.ITALIC)).isEqualTo(TextDecoration.State.FALSE);
    }

    @Test
    void parseEmptyReturnsEmptyComponent() {
        assertThat(TextUtil.parse("")).isEqualTo(Component.empty());
        assertThat(TextUtil.parse(null)).isEqualTo(Component.empty());
    }

    @Test
    void applyPlaceholdersReplacesAllKeys() {
        String result = MessageService.applyPlaceholders(
                "Игрок %player% получил %title%",
                Map.of("%player%", "Steve", "%title%", "Сигма")
        );
        assertThat(result).isEqualTo("Игрок Steve получил Сигма");
    }
}
