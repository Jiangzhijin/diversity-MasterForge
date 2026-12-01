package community.masterforge.guide;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;

public record BookDefinition(String title, Identifier background, List<Section> sections, List<Page> pages) {
    public static final Identifier DEFAULT_BACKGROUND = Identifier.fromNamespaceAndPath("masterforge", "textures/gui/book/book.png");

    public record Section(String name, String title, Identifier icon, int firstPage) {}
    public record Page(String id, String type, PageContent content) {}

    public interface PageContent {
        default community.masterforge.tool.Material displayMaterial() { return null; }
        String title();
        String text();
        default Component body() { return Component.translatable(text()); }
        default List<Identifier> items() { return List.of(); }
        default List<Layer> layers() { return List.of(); }
    }

    public record Layer(String title, List<String> rows, java.util.Map<String, Identifier> palette) {}

    private static Consumer<Identifier> opener = unused -> {};
    public static void setClientOpener(Consumer<Identifier> clientOpener) { opener = clientOpener; }
    static void open(Identifier book) { opener.accept(book); }
}
