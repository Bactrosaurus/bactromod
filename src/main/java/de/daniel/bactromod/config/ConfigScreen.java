package de.daniel.bactromod.config;

import de.daniel.bactromod.config.optiontypes.BooleanOption;
import de.daniel.bactromod.config.optiontypes.ConfigCategory;
import de.daniel.bactromod.config.optiontypes.IntegerOption;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class ConfigScreen extends OptionsSubScreen {
    private final Map<ConfigCategory, List<OptionInstance<?>>> categorizedOptions = new EnumMap<>(ConfigCategory.class);

    public ConfigScreen(Screen parentScreen) {
        super(parentScreen, Minecraft.getInstance().options, optionText("title"));
        ConfigData data = Config.get();
        for (Field field : ConfigData.class.getDeclaredFields()) {
            BooleanOption booleanOption = field.getAnnotation(BooleanOption.class);
            if (booleanOption != null) {
                addOption(booleanOption.category(), createBooleanOption(field, data));
                continue;
            }
            IntegerOption integerOption = field.getAnnotation(IntegerOption.class);
            if (integerOption != null) {
                addOption(integerOption.category(), createIntegerOption(field, data, integerOption));
            }
        }
    }

    private void addOption(ConfigCategory category, OptionInstance<?> option) {
        this.categorizedOptions.computeIfAbsent(category, _ -> new ArrayList<>()).add(option);
    }

    @Override
    protected void addOptions() {
        if (this.list == null) return;
        for (ConfigCategory category : ConfigCategory.values()) {
            List<OptionInstance<?>> options = this.categorizedOptions.getOrDefault(category, List.of());
            if (options.isEmpty() && category != ConfigCategory.OVERLAYS_AND_ITEMS) continue;

            this.list.addHeader(optionText(category.key()).withStyle(ChatFormatting.UNDERLINE, ChatFormatting.BOLD));
            if (category == ConfigCategory.OVERLAYS_AND_ITEMS) {
                addOptionsWithButton(options, createItemScalingButton());
            } else {
                this.list.addSmall(options.toArray(OptionInstance<?>[]::new));
            }
        }
    }

    private Button createItemScalingButton() {
        return Button.builder(
                optionText("itemScalingFactors"),
                _ -> this.minecraft.gui.setScreen(new ItemScalingScreen(
                        this,
                        this.options,
                        optionText("title").append(" - ").append(optionText("itemScalingFactors"))
                ))
        ).tooltip(Tooltip.create(optionText("itemScalingFactors.desc"))).build();
    }

    private void addOptionsWithButton(List<OptionInstance<?>> options, Button button) {
        if (this.list == null) return;
        int count = options.size();
        if (count % 2 == 1) {
            this.list.addSmall(options.subList(0, count - 1).toArray(OptionInstance<?>[]::new));
            OptionInstance<?> lastOption = options.get(count - 1);
            this.list.addSmall(lastOption.createButton(this.options), lastOption, button);
        } else {
            this.list.addSmall(options.toArray(OptionInstance<?>[]::new));
            this.list.addSmall(button, null);
        }
    }

    private static OptionInstance<Boolean> createBooleanOption(Field field, ConfigData data) {
        String name = field.getName();
        return OptionInstance.createBoolean(
                optionKey(name),
                OptionInstance.cachedConstantTooltip(optionText(name + ".desc")),
                (Boolean) readField(field, data),
                value -> writeField(field, data, value)
        );
    }

    private static OptionInstance<Integer> createIntegerOption(Field field, ConfigData data, IntegerOption option) {
        String name = field.getName();
        int initialValue = Math.clamp((Integer) readField(field, data), option.min(), option.max());
        return new OptionInstance<>(
                optionKey(name),
                OptionInstance.cachedConstantTooltip(optionText(name + ".desc")),
                Options::genericValueLabel,
                new OptionInstance.IntRange(option.min(), option.max()),
                initialValue,
                value -> writeField(field, data, value)
        );
    }

    private static OptionInstance<Integer> createItemScalingOption(
            String displayDescriptionId,
            List<String> descriptionIds,
            int initialValue,
            ConfigData data,
            Runnable onChanged
    ) {
        return new OptionInstance<>(
                displayDescriptionId,
                OptionInstance.cachedConstantTooltip(Component.translatable(
                        "bactromod.options.itemScalingFactors.itemDesc", Component.translatable(displayDescriptionId))),
                Options::genericValueLabel,
                new OptionInstance.IntRange(1, 100),
                Math.clamp(initialValue, 1, 100),
                value -> {
                    for (String descriptionId : descriptionIds) {
                        if (value == 100) data.itemScalingFactors.remove(descriptionId);
                        else data.itemScalingFactors.put(descriptionId, value);
                    }
                    Config.save();
                    onChanged.run();
                }
        );
    }

    private static Object readField(Field field, ConfigData data) {
        try {
            return field.get(data);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot access config field " + field.getName(), e);
        }
    }

    private static void writeField(Field field, ConfigData data, Object value) {
        try {
            field.set(data, value);
            Config.save();
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot access config field " + field.getName(), e);
        }
    }

    private static MutableComponent optionText(String name) {
        return Component.translatable(optionKey(name));
    }

    private static String optionKey(String name) {
        return "bactromod.options." + name;
    }

    private static final class ItemScalingScreen extends OptionsSubScreen {
        private final List<ScalableItem> allItems = new ArrayList<>();
        private String searchFilter = "";
        private Button resetButton;

        ItemScalingScreen(Screen parentScreen, Options options, Component title) {
            super(parentScreen, options, title);
            loadItems();
        }

        private void loadItems() {
            ConfigData data = Config.get();
            Set<String> seenIds = new HashSet<>();
            Map<String, ItemGroup> groups = new LinkedHashMap<>();

            for (Item item : BuiltInRegistries.ITEM) {
                if (item == Items.AIR) continue;
                String descriptionId = item.getDescriptionId();
                if (!seenIds.add(descriptionId)) continue;
                String registryPath = BuiltInRegistries.ITEM.getKey(item).getPath();
                addToGroup(groups, descriptionId, registryPath);
            }
            data.itemScalingFactors.keySet().forEach(descriptionId -> {
                if (seenIds.add(descriptionId)) addToGroup(groups, descriptionId, descriptionId);
            });

            groups.values().stream()
                    .map(group -> group.toScalableItem(data, this::updateResetButton))
                    .sorted(Comparator.comparing(ScalableItem::localizedName, String.CASE_INSENSITIVE_ORDER))
                    .forEach(allItems::add);
        }

        private static void addToGroup(Map<String, ItemGroup> groups, String descriptionId, String registryPath) {
            String localizedName = Component.translatable(descriptionId).getString();
            groups.computeIfAbsent(localizedName, name -> new ItemGroup(descriptionId, name)).add(descriptionId, registryPath);
        }

        @Override
        protected void addTitle() {
            this.layout.setHeaderHeight(48);
            LinearLayout header = LinearLayout.vertical().spacing(4);
            header.defaultCellSetting().alignHorizontallyCenter();
            header.addChild(new StringWidget(this.title, this.font));

            EditBox searchBox = new EditBox(this.font, 200, 20, optionText("search"));
            searchBox.setHint(optionText("search").setStyle(EditBox.SEARCH_HINT_STYLE));
            searchBox.setValue(this.searchFilter);
            searchBox.setResponder(query -> {
                this.searchFilter = query;
                filterOptions(query);
            });
            header.addChild(searchBox);

            this.layout.addToHeader(header);
        }

        @Override
        protected void addContents() {
            this.list = this.layout.addToContents(new ItemOptionsList(this.minecraft, this.width, this));
            this.addOptions();
        }

        @Override
        protected void addOptions() {
            filterOptions(this.searchFilter);
        }

        @Override
        protected void addFooter() {
            LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
            this.resetButton = footer.addChild(Button.builder(optionText("itemScalingFactors.resetAll"), _ -> this.resetAll()).build());
            footer.addChild(Button.builder(CommonComponents.GUI_DONE, _ -> this.onClose()).build());
            this.updateResetButton();
        }

        private void resetAll() {
            Config.get().itemScalingFactors.clear();
            Config.save();
            this.allItems.clear();
            loadItems();
            double scroll = this.list == null ? 0 : this.list.scrollAmount();
            filterOptions(this.searchFilter);
            if (this.list != null) this.list.setScrollAmount(scroll);
            updateResetButton();
        }

        private void updateResetButton() {
            if (this.resetButton != null) {
                this.resetButton.active = !Config.get().itemScalingFactors.isEmpty();
            }
        }

        private void filterOptions(String query) {
            if (!(this.list instanceof ItemOptionsList itemList)) return;

            itemList.clear();
            String filter = query.trim().toLowerCase(Locale.ROOT);
            itemList.addSmall(this.allItems.stream()
                    .filter(item -> filter.isEmpty() || item.matches(filter))
                    .map(ScalableItem::option)
                    .toArray(OptionInstance<?>[]::new));
            itemList.setScrollAmount(0);
        }
    }

    private static final class ItemGroup {
        private final String displayDescriptionId;
        private final String localizedName;
        private final List<String> descriptionIds = new ArrayList<>();
        private final StringBuilder searchText = new StringBuilder();

        ItemGroup(String displayDescriptionId, String localizedName) {
            this.displayDescriptionId = displayDescriptionId;
            this.localizedName = localizedName;
            this.searchText.append(localizedName.toLowerCase(Locale.ROOT));
        }

        void add(String descriptionId, String registryPath) {
            descriptionIds.add(descriptionId);
            searchText.append('\0').append(registryPath.toLowerCase(Locale.ROOT))
                    .append('\0').append(descriptionId.toLowerCase(Locale.ROOT));
        }

        ScalableItem toScalableItem(ConfigData data, Runnable onChanged) {
            int initialScale = descriptionIds.stream()
                    .map(data.itemScalingFactors::get)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(100);
            OptionInstance<Integer> option = createItemScalingOption(displayDescriptionId, List.copyOf(descriptionIds), initialScale, data, onChanged);
            return new ScalableItem(localizedName, searchText.toString(), option);
        }
    }

    private static final class ItemOptionsList extends OptionsList {
        ItemOptionsList(Minecraft minecraft, int width, OptionsSubScreen screen) {
            super(minecraft, width, screen);
        }

        void clear() {
            this.clearEntries();
        }
    }

    private record ScalableItem(String localizedName, String searchText, OptionInstance<Integer> option) {
        boolean matches(String query) {
            return searchText.contains(query);
        }
    }
}
