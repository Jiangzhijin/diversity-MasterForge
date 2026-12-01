package community.masterforge.guide;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import community.masterforge.tool.Material;
import community.masterforge.MasterForge;
import community.masterforge.tool.ToolModifiers;
import community.masterforge.tool.ToolType;
import community.masterforge.tool.ToolPartItem.Kind;
import community.masterforge.tool.ProjectileMaterials;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

public final class BookLoader {
    private static final Map<String, Codec<? extends BookDefinition.PageContent>> PAGE_TYPES = new LinkedHashMap<>();

    private record SectionRef(String name, String title, Identifier icon, String data) {
        static final Codec<SectionRef> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Codec.STRING.fieldOf("name").forGetter(SectionRef::name),
            Codec.STRING.fieldOf("title").forGetter(SectionRef::title),
            Identifier.CODEC.fieldOf("icon").forGetter(SectionRef::icon),
            Codec.STRING.fieldOf("data").forGetter(SectionRef::data)
        ).apply(fields, SectionRef::new));
    }

    private record PageRef(String name, String type, String data) {
        static final Codec<PageRef> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Codec.STRING.fieldOf("name").forGetter(PageRef::name),
            Codec.STRING.fieldOf("type").forGetter(PageRef::type),
            Codec.STRING.fieldOf("data").forGetter(PageRef::data)
        ).apply(fields, PageRef::new));
    }

    private record Text(String title, String text, List<Identifier> items) implements BookDefinition.PageContent {
        static final Codec<Text> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Codec.STRING.fieldOf("title").forGetter(Text::title),
            Codec.STRING.fieldOf("text").forGetter(Text::text),
            Identifier.CODEC.listOf(0, 8).optionalFieldOf("items", List.of()).forGetter(Text::items)
        ).apply(fields, Text::new));
    }

    private record Structure(String title, String text, List<BookDefinition.Layer> layers) implements BookDefinition.PageContent {
        private static final Codec<BookDefinition.Layer> LAYER = RecordCodecBuilder.create(fields -> fields.group(
            Codec.STRING.fieldOf("title").forGetter(BookDefinition.Layer::title),
            Codec.STRING.listOf(1, 5).fieldOf("rows").forGetter(BookDefinition.Layer::rows),
            Codec.unboundedMap(Codec.STRING, Identifier.CODEC).fieldOf("palette").forGetter(BookDefinition.Layer::palette)
        ).apply(fields, BookDefinition.Layer::new));

        static final Codec<Structure> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Codec.STRING.fieldOf("title").forGetter(Structure::title),
            Codec.STRING.fieldOf("text").forGetter(Structure::text),
            LAYER.listOf(1, 16).fieldOf("layers").forGetter(Structure::layers)
        ).apply(fields, Structure::new));
    }

    private record MaterialPage(Material material, String text) implements BookDefinition.PageContent {
        static final Codec<MaterialPage> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Material.CODEC.fieldOf("material").forGetter(MaterialPage::material),
            Codec.STRING.fieldOf("text").forGetter(MaterialPage::text)
        ).apply(fields, MaterialPage::new));

        @Override public String title() { return "material.masterforge." + material.id; }
        @Override public Material displayMaterial() { return material; }
        @Override public Component body() {
            var harvest = material.harvestMaterial;
            String tier = harvest == net.minecraft.world.item.ToolMaterial.NETHERITE ? "netherite"
                : harvest == net.minecraft.world.item.ToolMaterial.DIAMOND ? "diamond"
                : harvest == net.minecraft.world.item.ToolMaterial.IRON ? "iron"
                : harvest == net.minecraft.world.item.ToolMaterial.STONE ? "stone" : "wood";
            var body = Component.translatable("book.masterforge.material_head",
                    material.headDurability, format(material.speed), format(material.attack),
                    Component.translatable("material.masterforge." + (tier.equals("diamond") || tier.equals("netherite") ? "tier_" + tier : tier)))
                .append("\n").append(Component.translatable("book.masterforge.material_handle",
                    format(material.handleMultiplier), material.handleDurability, material.extraDurability));
            if(material.structural()) body.append("\n\n").append(ProjectileMaterials.stats(Kind.BOW_LIMB, material));
            return body;
        }
        @Override public List<Identifier> items() {
            return material.ingredients().limit(8).map(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem())).toList();
        }

        private static String format(float value) { return String.format(java.util.Locale.ROOT, "%.2f", value); }
    }

    private record ToolPage(ToolType tool, String text) implements BookDefinition.PageContent {
        private static final Codec<ToolType> TOOL = Codec.stringResolver(type -> type.id,
            id -> java.util.Arrays.stream(ToolType.values()).filter(type -> type.id.equals(id)).findFirst().orElse(null));
        static final Codec<ToolPage> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            TOOL.fieldOf("tool").forGetter(ToolPage::tool),
            Codec.STRING.fieldOf("text").forGetter(ToolPage::text)
        ).apply(fields, ToolPage::new));

        @Override public String title() { return "item.masterforge." + tool.id; }

        @Override public Component body() {
            String station = tool.requiresForge() ? "block.masterforge.tool_forge" : "block.masterforge.tool_station";
            return BookDefinition.PageContent.super.body().copy().append("\n\n")
                .append(Component.translatable("book.masterforge.tool_assembly", Component.translatable(station), tool.parts.size()));
        }

        @Override public List<Identifier> items() {
            return tool.parts.stream().map(kind -> MasterForge.part(kind.defaultMaterial(Material.WOOD), kind))
                .map(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem())).toList();
        }
    }

    private record RangedPartPage(Kind part, Material material, String text) implements BookDefinition.PageContent {
        static final Codec<RangedPartPage> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Kind.CODEC.fieldOf("part").forGetter(RangedPartPage::part),
            Material.CODEC.fieldOf("material").forGetter(RangedPartPage::material),
            Codec.STRING.optionalFieldOf("text", "").forGetter(RangedPartPage::text)
        ).apply(fields, RangedPartPage::new));

        @Override public String title() { return MasterForge.part(material, part).getItem().getDescriptionId(); }

        @Override public Component body() {
            var stats = ProjectileMaterials.stats(part, material).copy();
            if(!text.isEmpty()) stats.append("\n\n").append(BookDefinition.PageContent.super.body());
            return stats;
        }

        @Override public List<Identifier> items() {
            return List.of(BuiltInRegistries.ITEM.getKey(MasterForge.part(material, part).getItem()));
        }
    }

    private record UpgradePage(ToolModifiers.Upgrade upgrade, String text) implements BookDefinition.PageContent {
        static final Codec<UpgradePage> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            net.minecraft.util.StringRepresentable.fromEnum(ToolModifiers.Upgrade::values)
                .fieldOf("upgrade").forGetter(UpgradePage::upgrade),
            Codec.STRING.fieldOf("text").forGetter(UpgradePage::text)
        ).apply(fields, UpgradePage::new));

        @Override public String title() { return "modifier.masterforge." + upgrade.id; }
        @Override public Component body() {
            var maximum = upgrade.maximum();
            return Component.translatable("book.masterforge.upgrade_stats", upgrade.perLevel, maximum, upgrade.slots(maximum))
                .append("\n\n").append(BookDefinition.PageContent.super.body());
        }
        @Override public List<Identifier> items() {
            return java.util.stream.Stream.of(upgrade.ingredient, upgrade.block, upgrade.catalyst)
                .filter(java.util.Objects::nonNull).map(item -> BuiltInRegistries.ITEM.getKey(item.get())).toList();
        }
    }

    static {
        registerPageType("text", Text.CODEC);
        registerPageType("material_catalog", Text.CODEC);
        registerPageType("structure", Structure.CODEC);
        registerPageType("material", MaterialPage.CODEC);
        registerPageType("upgrade", UpgradePage.CODEC);
        registerPageType("tool", ToolPage.CODEC);
        registerPageType("ranged_part", RangedPartPage.CODEC);
    }

    private BookLoader() {}

    public static void registerPageType(String name, Codec<? extends BookDefinition.PageContent> codec) {
        if(PAGE_TYPES.putIfAbsent(name, codec) != null) throw new IllegalArgumentException("Duplicate book page type " + name);
    }

    public static BookDefinition load(ResourceManager resources, Identifier book, String language) throws IOException {
        String prefix = "books/" + book.getPath() + "/";
        JsonElement appearance = read(resources, book.withPath(prefix + "appearance.json"));
        String title = Codec.STRING.fieldOf("title").codec().parse(JsonOps.INSTANCE, appearance).getOrThrow();
        Identifier background = Identifier.CODEC.optionalFieldOf("background", BookDefinition.DEFAULT_BACKGROUND)
            .codec().parse(JsonOps.INSTANCE, appearance).getOrThrow();
        var sections = new ArrayList<BookDefinition.Section>();
        var pages = new ArrayList<BookDefinition.Page>();
        var sectionNames = new HashSet<String>();
        var references = SectionRef.CODEC.listOf(1, 64).parse(JsonOps.INSTANCE,
            read(resources, book.withPath(prefix + "index.json"))).getOrThrow();
        for(var section : references) {
            if(!sectionNames.add(section.name())) throw new IllegalArgumentException("Duplicate section " + section.name());
            sections.add(new BookDefinition.Section(section.name(), section.title(), section.icon(), pages.size()));
            var sectionPages = PageRef.CODEC.listOf(1, 64).parse(JsonOps.INSTANCE,
                read(resources, book.withPath(prefix + safePath(section.data())))).getOrThrow();
            var pageNames = new HashSet<String>();
            for(var page : sectionPages) {
                if(!pageNames.add(page.name())) throw new IllegalArgumentException("Duplicate page " + page.name());
                var codec = PAGE_TYPES.get(page.type());
                if(codec == null) throw new IllegalArgumentException("Unknown book page type " + page.type());
                String relative = safePath(page.data());
                Identifier content = book.withPath(prefix + language + "/" + relative);
                if(resources.getResource(content).isEmpty()) content = book.withPath(prefix + "en_us/" + relative);
                if(resources.getResource(content).isEmpty()) content = book.withPath(prefix + relative);
                pages.add(new BookDefinition.Page(page.name(), page.type(), codec.parse(JsonOps.INSTANCE, read(resources, content)).getOrThrow()));
            }
        }
        return new BookDefinition(title, background, List.copyOf(sections), List.copyOf(pages));
    }

    private static String safePath(String path) {
        if(!path.endsWith(".json") || path.startsWith("/") || List.of(path.split("/")).contains("..")) {
            throw new IllegalArgumentException("Invalid book resource path " + path);
        }
        return path;
    }

    private static JsonElement read(ResourceManager resources, Identifier path) throws IOException {
        try(var reader = resources.openAsReader(path)) {
            return JsonParser.parseReader(reader);
        }
    }
}
