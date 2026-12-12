package com.github.shinjoy991.mob_spawn_editor.client.screen;

import com.github.shinjoy991.mob_spawn_editor.network.DeleteRulePacket;
import com.github.shinjoy991.mob_spawn_editor.network.AccessPacket;
import com.github.shinjoy991.mob_spawn_editor.network.ManageAccessPacket;
import com.github.shinjoy991.mob_spawn_editor.network.MswNetwork;
import com.github.shinjoy991.mob_spawn_editor.network.PagePacket;
import com.github.shinjoy991.mob_spawn_editor.network.RequestPagePacket;
import com.github.shinjoy991.mob_spawn_editor.network.RequestRulesPacket;
import com.github.shinjoy991.mob_spawn_editor.network.RequestAccessPacket;
import com.github.shinjoy991.mob_spawn_editor.network.RulesPacket;
import com.github.shinjoy991.mob_spawn_editor.network.SetRulePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class MswScreen extends Screen {
    private static final MobCategory[] CATEGORIES = Arrays.stream(MobCategory.values()).filter(category -> category != MobCategory.MISC).toArray(MobCategory[]::new);
    private static final String ALL = "all";
    private static final int RESET = -1;
    private static final int ROW_H = 22;
    private static final int BIOME_ROW_H = 12;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFF999999;
    private static final int CYAN = 0xFF55FFFF;
    private static final int AMBER = 0xFFFFCC55;
    private static final int RED = 0xFFFF5555;
    private static final int GREEN = 0xFF55DD77;
    private static final int LIGHT_BLUE = 0xFF88CCFF;
    private static final String NO_RULE = "No such rule";

    private enum ActiveTab { MOB, BATCH }
    private enum View { WEIGHTS, MODS, RULES, ACCESS, HELP }

    private record Row(PagePacket.MobData data, String name, EntityType<?> type, String namespace) {}

    private record ListEntry(Row row, String category, int height) {}

    private record Edit(String category, String biome, String mob, int weight) {}

    private record ModEntry(String mod, int mobs, int current, int preview, int fixed, int baseVar, int owned) {}

    private int categoryIndex;
    private int page;
    private int listScroll;
    private int biomeScroll;
    private boolean percentMode;
    private boolean confirmClose;
    private boolean clearAfterPage;
    private boolean failed;
    private boolean weightSort;
    private ActiveTab activeTab = ActiveTab.MOB;
    private View view = View.WEIGHTS;
    private boolean previewActive;
    private boolean batchPending;
    private boolean batchRemovePending;
    private boolean removeMode;
    private boolean rulesPending;
    private boolean ruleDeletePending;
    private boolean scopeAllBiomes;
    private boolean batchModExplicit;
    private boolean ascending = true;
    private int awaiting;
    private long searchChangedAt;
    private long resetConfirmUntil;
    private long deleteConfirmUntil;
    private long lastRuleClickAt;
    private int lastRuleClickIndex = -1;
    private String biomeQuery = "";
    private String mobQuery = "";
    private String selectedBiomeId;
    private String selectedMobId;
    private String statusMessage;
    private String lastError = "";
    private String batchMod;
    private String batchBiomeScope;
    private int statusColor = GRAY;
    private int selectedRuleIndex = -1;
    private int ruleScroll;
    private int accessScroll;
    private int faqScroll;
    private int modsScroll;
    private String modQuery = "";
    private boolean suppressFactorRequest;
    private AccessPacket accessData;
    private PagePacket pageData;
    private List<RulesPacket.RuleData> rulesData;
    private List<Row> rows = List.of();
    private List<Row> allRows = List.of();
    private List<ListEntry> listEntries = List.of();
    private final Map<String, Edit> pending = new LinkedHashMap<>();
    private final Deque<Map<String, Edit>> undo = new ArrayDeque<>();
    private final Deque<Map<String, Edit>> redo = new ArrayDeque<>();
    private final Map<String, LivingEntity> previews = new HashMap<>();
    private final Set<String> previewFailed = new HashSet<>();
    private final Set<String> multiSelected = new HashSet<>();
    private Map<String, Edit> dragStart;
    private Button categoryButton;
    private Button viewButton;
    private Button modeButton;
    private Button undoButton;
    private Button redoButton;
    private Button saveButton;
    private Button discardButton;
    private Button prevButton;
    private Button nextButton;
    private Button resetButton;
    private Button banHereButton;
    private Button banAllButton;
    private Button resetBiomeButton;
    private Button sortFieldButton;
    private Button sortDirectionButton;
    private Button mobTabButton;
    private Button batchTabButton;
    private Button deleteRuleButton;
    private Button refreshRulesButton;
    private Button openConfigButton;
    private Button detailsButton;
    private Button levelDownButton;
    private Button levelUpButton;
    private Button addEditorButton;
    private Button modButton;
    private Button scopeButton;
    private Button previewButton;
    private Button applyRuleButton;
    private Button removeRuleButton;
    private Button selectModButton;
    private Button clearSelectionButton;
    private Button applySelectedButton;
    private WeightSlider slider;
    private EditBox box;
    private EditBox factorBox;
    private EditBox biomeSearchBox;
    private EditBox mobSearchBox;
    private EditBox editorNameBox;
    private EditBox modSearchBox;
    private EditBox targetBox;
    private EditBox faqSearchBox;
    private boolean tooltipsReady;
    private int leftW;
    private int rightW;
    private int cx0;
    private int cx1;
    private int rx0;
    private int previewH;
    private int detailY;
    private String lastClickedRow;
    private int listTop;
    private int listBottom;

    public MswScreen() {
        super(Component.literal("Mob Spawn Editor"));
    }

    @Override
    protected void init() {
        tooltipsReady = false;
        leftW = Mth.clamp(width / 5, 100, 130);
        rightW = Mth.clamp(width / 4, 130, 160);
        cx0 = 4 + leftW + 4;
        rx0 = width - 4 - rightW;
        cx1 = rx0 - 4;
        previewH = Math.max(36, Math.min(110, height - 178));
        detailY = 48 + previewH + 4;
        listTop = 97;
        listBottom = height - 18;
        int x = 0;
        viewButton = addRenderableWidget(Button.builder(viewLabel(), button -> cycleView()).bounds(x, 6, 80, 20).build());
        x += 83;
        categoryButton = addRenderableWidget(Button.builder(categoryLabel(), button -> changeCategory()).bounds(x, 6, 80, 20).build());
        x += 83;
        modeButton = addRenderableWidget(Button.builder(modeLabel(), button -> toggleMode()).bounds(x, 6, 70, 20).build());
        x += 73;
        undoButton = addRenderableWidget(Button.builder(Component.literal("<"), button -> undo()).bounds(x, 6, 20, 20).build());
        x += 23;
        redoButton = addRenderableWidget(Button.builder(Component.literal(">"), button -> redo()).bounds(x, 6, 20, 20).build());
        x += 23;
        saveButton = addRenderableWidget(Button.builder(Component.literal("Save"), button -> save()).bounds(x, 6, 52, 20).build());
        x += 55;
        discardButton = addRenderableWidget(Button.builder(Component.literal("Discard"), button -> discard()).bounds(x, 6, 48, 20).build());
        x += 51;
        addRenderableWidget(Button.builder(Component.literal("Close"), button -> onClose()).bounds(x, 6, 36, 20).build());
        biomeSearchBox = addRenderableWidget(new EditBox(font, 6, 34, leftW - 12, 16, Component.empty()));
        biomeSearchBox.setMaxLength(64);
        biomeSearchBox.setHint(Component.literal("Search biome"));
        biomeSearchBox.setValue(biomeQuery);
        biomeSearchBox.setResponder(value -> {
            biomeQuery = value;
            searchChangedAt = System.currentTimeMillis();
        });
        prevButton = addRenderableWidget(Button.builder(Component.literal("<"), button -> changePage(-1)).bounds(6, 54, 20, 18).build());
        nextButton = addRenderableWidget(Button.builder(Component.literal(">"), button -> changePage(1)).bounds(4 + leftW - 22, 54, 20, 18).build());
        int bx0 = cx0 + 6;
        int bx1 = cx1 - 6;
        int directionX = bx1 - 44;
        int sortX = directionX - 62;
        mobSearchBox = addRenderableWidget(new EditBox(font, bx0, 77, Math.max(24, sortX - bx0 - 4), 16, Component.empty()));
        mobSearchBox.setMaxLength(64);
        mobSearchBox.setHint(Component.literal("Search mob"));
        mobSearchBox.setValue(mobQuery);
        mobSearchBox.setResponder(value -> {
            mobQuery = value;
            searchChangedAt = System.currentTimeMillis();
            rebuildRows();
            syncDetail();
        });
        sortFieldButton = addRenderableWidget(Button.builder(sortFieldLabel(), button -> cycleSortField()).bounds(sortX, 77, 58, 16).build());
        sortDirectionButton = addRenderableWidget(Button.builder(sortDirectionLabel(), button -> cycleSortDirection()).bounds(directionX, 77, 44, 16).build());
        modSearchBox = addRenderableWidget(new EditBox(font, bx0, 77, Math.max(24, bx1 - bx0), 16, Component.empty()));
        modSearchBox.setMaxLength(64);
        modSearchBox.setHint(Component.literal("Search mod"));
        modSearchBox.setValue(modQuery);
        modSearchBox.setResponder(value -> {
            modQuery = value;
            modsScroll = 0;
        });
        FaqText.setQuery("");
        faqSearchBox = addRenderableWidget(new EditBox(font, 83, 6, 200, 20, Component.empty()));
        faqSearchBox.setMaxLength(48);
        faqSearchBox.setHint(Component.literal("Search the FAQ"));
        faqSearchBox.setResponder(value -> {
            FaqText.setQuery(value);
            faqScroll = 0;
        });
        resetBiomeButton = addRenderableWidget(Button.builder(Component.literal("Reset biome"), button -> resetBiome()).bounds(bx1 - 70, 32, 70, 14).build());
        slider = addRenderableWidget(new WeightSlider(rx0 + 4, detailY + 54, rightW - 8, 16));
        box = addRenderableWidget(new EditBox(font, rx0 + 4, detailY + 74, 56, 16, Component.empty()));
        box.setMaxLength(8);
        box.setFilter(value -> value.matches(percentMode ? "[0-9]*(\\.[0-9]?)?" : "[0-9]*"));
        resetButton = addRenderableWidget(Button.builder(Component.literal("Reset"), button -> resetSelected()).bounds(rx0 + 64, detailY + 74, 44, 16).build());
        banHereButton = addRenderableWidget(Button.builder(Component.literal("Ban here"), button -> banHere()).bounds(rx0 + 4, detailY + 104, (rightW - 10) / 2, 14).build());
        banAllButton = addRenderableWidget(Button.builder(Component.literal("Ban all"), button -> banAll()).bounds(rx0 + 6 + (rightW - 10) / 2, detailY + 104, (rightW - 10) / 2, 14).build());
        int tabWidth = (rightW - 10) / 2;
        mobTabButton = addRenderableWidget(Button.builder(Component.literal("Mob"), button -> setActiveTab(ActiveTab.MOB)).bounds(rx0 + 4, 32, tabWidth, 14).build());
        batchTabButton = addRenderableWidget(Button.builder(Component.literal("Batch"), button -> setActiveTab(ActiveTab.BATCH)).bounds(rx0 + 6 + tabWidth, 32, tabWidth, 14).build());
        modButton = addRenderableWidget(Button.builder(Component.literal("Mod"), button -> cycleBatchMod()).bounds(rx0 + 4, 50, rightW - 8, 16).build());
        targetBox = addRenderableWidget(new EditBox(font, rx0 + 48, 50, rightW - 52, 16, Component.empty()));
        targetBox.setMaxLength(5);
        targetBox.setHint(Component.literal("percent"));
        targetBox.setFilter(value -> value.matches("[0-9]*(\\.[0-9]?)?"));
        factorBox = addRenderableWidget(new EditBox(font, rx0 + 48, 69, rightW - 52, 16, Component.empty()));
        factorBox.setMaxLength(7);
        factorBox.setValue("1.0");
        factorBox.setFilter(value -> value.matches("[0-9]*(\\.[0-9]{0,3})?"));
        factorBox.setResponder(value -> {
            if (previewActive && !removeMode && !suppressFactorRequest) requestPage();
        });
        scopeButton = addRenderableWidget(Button.builder(Component.literal("Scope: This biome"), button -> toggleBatchScope()).bounds(rx0 + 4, 88, rightW - 8, 16).build());
        previewButton = addRenderableWidget(Button.builder(Component.literal("Preview"), button -> togglePreview()).bounds(rx0 + 4, 107, rightW - 8, 16).build());
        applyRuleButton = addRenderableWidget(Button.builder(Component.literal("Apply"), button -> applyBatchRule()).bounds(rx0 + 4, 126, (rightW - 10) / 2, 16).build());
        removeRuleButton = addRenderableWidget(Button.builder(Component.literal("Remove"), button -> removeBatchRule()).bounds(rx0 + 6 + (rightW - 10) / 2, 126, (rightW - 10) / 2, 16).build());
        selectModButton = addRenderableWidget(Button.builder(Component.literal("Select mod"), button -> selectBatchMod()).bounds(rx0 + 4, 190, (rightW - 10) / 2, 16).build());
        clearSelectionButton = addRenderableWidget(Button.builder(Component.literal("Clear"), button -> clearMultiSelection()).bounds(rx0 + 6 + (rightW - 10) / 2, 190, (rightW - 10) / 2, 16).build());
        applySelectedButton = addRenderableWidget(Button.builder(Component.literal("Apply x to selected"), button -> stageBatchSelection()).bounds(rx0 + 4, 209, rightW - 8, 16).build());
        int viewWidth = width - 4 - cx0;
        deleteRuleButton = addRenderableWidget(Button.builder(Component.literal("Delete"), button -> deleteSelectedRule()).bounds(cx0 + 4, height - 38, 60, 16).build());
        refreshRulesButton = addRenderableWidget(Button.builder(Component.literal("Refresh"), button -> requestRules()).bounds(cx0 + 67, height - 38, 60, 16).build());
        openConfigButton = addRenderableWidget(Button.builder(Component.literal("Open folder"), button -> openConfigFolder()).bounds(cx0 + 130, height - 38, 80, 16).build());
        detailsButton = addRenderableWidget(Button.builder(Component.literal("Details"), button -> openRuleDetails()).bounds(cx0 + 213, height - 38, 60, 16).build());
        int levelX = cx0 + 8 + font.width("Required permission level:") + 8;
        levelDownButton = addRenderableWidget(Button.builder(Component.literal("-"), button -> setAccessLevel(-1)).bounds(levelX, 42, 20, 16).build());
        levelUpButton = addRenderableWidget(Button.builder(Component.literal("+"), button -> setAccessLevel(1)).bounds(levelX + 38, 42, 20, 16).build());
        editorNameBox = addRenderableWidget(new EditBox(font, cx0 + 4, height - 46, Math.max(50, Math.min(180, viewWidth - 150)), 18, Component.empty()));
        editorNameBox.setMaxLength(40);
        editorNameBox.setHint(Component.literal("Player name"));
        addEditorButton = addRenderableWidget(Button.builder(Component.literal("Add editor"), button -> addEditor()).bounds(cx0 + 8 + editorNameBox.getWidth(), height - 46, 80, 18).build());
        if (pageData == null) requestPage();
        syncBatchControls();
        syncDetail();
        syncViewControls();
    }

    private Component categoryLabel() {
        return Component.literal(categoryString().toUpperCase(Locale.ROOT));
    }

    private Component viewLabel() {
        return Component.literal("View: " + view.name().charAt(0) + view.name().substring(1).toLowerCase(Locale.ROOT));
    }

    private void cycleView() {
        view = View.values()[(view.ordinal() + 1) % View.values().length];
        viewButton.setMessage(viewLabel());
        if (previewActive) {
            previewActive = false;
            removeMode = false;
            requestPage();
        }
        if (view == View.MODS) {
            modsScroll = 0;
            if (categoryIndex == 0) {
                categoryIndex = 1;
                page = 0;
                searchChangedAt = 0;
                clearMultiSelection();
                categoryButton.setMessage(categoryLabel());
                resetView();
                requestPage();
            }
        }
        if (view == View.RULES) requestRules();
        if (view == View.ACCESS) {
            accessData = null;
            accessScroll = 0;
            MswNetwork.CHANNEL.sendToServer(new RequestAccessPacket());
        }
        syncViewControls();
        syncBatchControls();
        syncDetail();
    }

    private void syncViewControls() {
        if (viewButton == null) return;
        boolean weights = view == View.WEIGHTS;
        boolean biomeView = weights || view == View.MODS;
        categoryButton.visible = biomeView;
        modeButton.visible = weights;
        undoButton.visible = weights;
        redoButton.visible = weights;
        saveButton.visible = weights;
        discardButton.visible = weights;
        biomeSearchBox.visible = biomeView;
        biomeSearchBox.active = biomeView;
        prevButton.visible = biomeView;
        nextButton.visible = biomeView;
        modSearchBox.visible = view == View.MODS;
        modSearchBox.active = view == View.MODS;
        faqSearchBox.visible = view == View.HELP;
        faqSearchBox.active = view == View.HELP;
        resetBiomeButton.visible = weights;
        mobSearchBox.visible = weights;
        sortFieldButton.visible = weights;
        sortDirectionButton.visible = weights;
        deleteRuleButton.visible = view == View.RULES;
        refreshRulesButton.visible = view == View.RULES;
        openConfigButton.visible = view == View.RULES;
        levelDownButton.visible = view == View.ACCESS;
        levelUpButton.visible = view == View.ACCESS;
        editorNameBox.visible = view == View.ACCESS;
        addEditorButton.visible = view == View.ACCESS;
        boolean canManage = accessData != null && accessData.canManage;
        levelDownButton.active = view == View.ACCESS && canManage && accessData.requiredLevel > 1;
        levelUpButton.active = view == View.ACCESS && canManage && accessData.requiredLevel < 4;
        editorNameBox.active = view == View.ACCESS && canManage;
        addEditorButton.active = view == View.ACCESS && canManage;
        deleteRuleButton.active = view == View.RULES && selectedRule() != null && !rulesPending && !ruleDeletePending;
        refreshRulesButton.active = view == View.RULES && !rulesPending && !ruleDeletePending;
        detailsButton.visible = view == View.RULES;
        detailsButton.active = view == View.RULES && selectedRule() != null && !rulesPending && !ruleDeletePending;
    }

    private Component modeLabel() {
        return Component.literal(percentMode ? "Mode: Percent" : "Mode: Weight");
    }

    private Component sortFieldLabel() {
        return Component.literal(weightSort ? "Weight" : "Name");
    }

    private Component sortDirectionLabel() {
        return Component.literal(ascending ? "Asc" : "Desc");
    }

    private String categoryString() {
        return categoryIndex == 0 ? ALL : CATEGORIES[categoryIndex - 1].getName().toLowerCase(Locale.ROOT);
    }

    private void requestPage() {
        MswNetwork.CHANNEL.sendToServer(new RequestPagePacket(categoryString(), page, biomeQuery, mobQuery, previewActive ? scopeString() : "", previewActive ? "@" + selectedBatchMod() : "", previewActive ? (removeMode ? -1.0 : batchFactor()) : 0.0));
    }

    private String scopeString() {
        if (scopeAllBiomes) return "*";
        if (previewActive && batchBiomeScope != null) return batchBiomeScope;
        return selectedBiomeId != null ? selectedBiomeId : batchBiomeScope == null ? "*" : batchBiomeScope;
    }

    private boolean hasBatchScope() {
        return scopeAllBiomes || selectedBiomeId != null || batchBiomeScope != null;
    }

    private double batchFactor() {
        try {
            return Mth.clamp(Double.parseDouble(factorBox.getValue()), 0.0, 1000.0);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private List<String> batchNamespaces() {
        if (pageData == null) return List.of();
        return pageData.biomes.stream().flatMap(biome -> biome.mobs().stream()).map(mob -> namespace(mob.mob())).distinct().sorted().toList();
    }

    private String selectedBatchMod() {
        List<String> namespaces = batchNamespaces();
        if (namespaces.isEmpty()) return batchMod == null ? "" : batchMod;
        Row selected = selectedRow();
        if (!batchModExplicit && selected != null && namespaces.contains(selected.namespace())) {
            batchMod = selected.namespace();
        } else if (batchMod == null || !namespaces.contains(batchMod)) {
            batchMod = selected != null && namespaces.contains(selected.namespace()) ? selected.namespace() : namespaces.get(0);
        }
        return batchMod;
    }

    private void syncBatchControls() {
        if (mobTabButton == null || targetBox == null || modSearchBox == null) return;
        boolean available = !batchNamespaces().isEmpty();
        selectedBatchMod();
        boolean mobTab = view == View.WEIGHTS && activeTab == ActiveTab.MOB;
        boolean batchTab = view == View.WEIGHTS && activeTab == ActiveTab.BATCH;
        boolean modsView = view == View.MODS;
        boolean batchControls = batchTab || modsView;
        boolean modOk = !modsView || selectedModEntry() != null;
        mobTabButton.active = !mobTab;
        batchTabButton.active = !batchTab;
        mobTabButton.visible = view == View.WEIGHTS;
        batchTabButton.visible = view == View.WEIGHTS;
        modButton.visible = batchTab;
        modButton.active = batchTab && available;
        modButton.setMessage(Component.literal(clip(batchMod == null ? "Mod" : batchMod, rightW - 14)));
        factorBox.visible = batchControls;
        factorBox.active = batchControls;
        targetBox.visible = modsView;
        targetBox.active = modsView;
        scopeButton.visible = batchControls;
        scopeButton.active = batchControls && hasBatchScope();
        scopeButton.setMessage(Component.literal(scopeAllBiomes ? "Scope: All biomes" : "Scope: This biome"));
        previewButton.visible = batchControls;
        previewButton.active = batchControls && (previewActive || available && modOk && (selectedBiomeId != null || batchBiomeScope != null));
        previewButton.setMessage(Component.literal(previewActive ? "Cancel preview" : "Preview"));
        applyRuleButton.visible = batchControls;
        applyRuleButton.active = batchControls && available && modOk && hasBatchScope() && !batchPending && awaiting == 0;
        removeRuleButton.visible = batchControls;
        removeRuleButton.active = batchControls && available && modOk && hasBatchScope() && !batchPending && awaiting == 0;
        selectModButton.visible = batchTab;
        selectModButton.active = batchTab && available;
        clearSelectionButton.visible = batchTab;
        clearSelectionButton.active = batchTab && !multiSelected.isEmpty();
        applySelectedButton.visible = batchTab;
        applySelectedButton.active = batchTab && !previewActive && !multiSelected.isEmpty();
        clearSelectionButton.setMessage(Component.literal(multiSelected.isEmpty() ? "Clear" : "Clear (" + multiSelected.size() + ")"));
        applySelectedButton.setMessage(Component.literal(multiSelected.isEmpty() ? "Apply x to selected" : "Apply x to " + multiSelected.size() + " selected"));
        boolean mobVisible = mobTab;
        slider.visible = mobVisible && selectedRow() != null;
        slider.active = slider.visible && !previewActive;
        box.visible = mobVisible && selectedRow() != null;
        box.active = box.visible && !previewActive;
        resetButton.visible = mobVisible && selectedRow() != null;
        resetButton.active = resetButton.visible && !previewActive;
        banHereButton.visible = mobVisible && selectedRow() != null;
        banAllButton.visible = banHereButton.visible;
        Row banRow = selectedRow();
        banHereButton.active = banHereButton.visible && !previewActive && banRow != null && working(banRow) > 0;
        banAllButton.active = banAllButton.visible && !previewActive;
        if (banRow != null) banAllButton.setMessage(Component.literal(pending.containsKey(banAllKey(banRow)) ? "Undo" : banAllActive(banRow) ? "Unban all" : "Ban all"));
        mobSearchBox.visible = view == View.WEIGHTS;
        mobSearchBox.active = view == View.WEIGHTS;
        sortFieldButton.visible = view == View.WEIGHTS;
        sortFieldButton.active = view == View.WEIGHTS;
        sortDirectionButton.visible = view == View.WEIGHTS;
        sortDirectionButton.active = view == View.WEIGHTS;
        resetBiomeButton.visible = view == View.WEIGHTS;
        resetBiomeButton.active = view == View.WEIGHTS && !previewActive;
        deleteRuleButton.setMessage(Component.literal(deleteConfirmUntil > System.currentTimeMillis() ? "" : "Delete"));
    }

    private void setActiveTab(ActiveTab tab) {
        if (activeTab == tab) return;
        activeTab = tab;
        syncBatchControls();
        syncDetail();
    }

    private void requestRules() {
        rulesData = null;
        rulesPending = true;
        selectedRuleIndex = -1;
        ruleScroll = 0;
        MswNetwork.CHANNEL.sendToServer(new RequestRulesPacket());
        syncBatchControls();
    }

    private RulesPacket.RuleData selectedRule() {
        return rulesData != null && selectedRuleIndex >= 0 && selectedRuleIndex < rulesData.size() ? rulesData.get(selectedRuleIndex) : null;
    }

    private void deleteSelectedRule() {
        RulesPacket.RuleData rule = selectedRule();
        if (rule == null || rulesPending || ruleDeletePending) return;
        long now = System.currentTimeMillis();
        if (deleteConfirmUntil == 0 || now >= deleteConfirmUntil) {
            deleteConfirmUntil = now + 4000;
            syncBatchControls();
            return;
        }
        deleteConfirmUntil = 0;
        MswNetwork.CHANNEL.sendToServer(new DeleteRulePacket(rule.scope(), rule.category(), rule.mob()));
        ruleDeletePending = true;
        setStatus("Deleting rule...", GRAY);
        syncBatchControls();
    }

    private void cycleBatchMod() {
        List<String> namespaces = batchNamespaces();
        if (namespaces.isEmpty()) return;
        int index = namespaces.indexOf(selectedBatchMod());
        batchMod = namespaces.get((index + 1) % namespaces.size());
        batchModExplicit = true;
        if (previewActive) requestPage();
        syncBatchControls();
    }

    private void toggleBatchScope() {
        scopeAllBiomes = !scopeAllBiomes;
        if (previewActive) requestPage();
        syncBatchControls();
    }

    private void togglePreview() {
        if (previewActive) {
            previewActive = false;
            removeMode = false;
        } else if (selectedBiomeId != null && !batchNamespaces().isEmpty()) {
            previewActive = true;
            removeMode = false;
            batchModExplicit = true;
            if (!scopeAllBiomes) batchBiomeScope = selectedBiomeId;
        }
        requestPage();
        syncBatchControls();
    }

    private void applyBatchRule() {
        if (batchPending || awaiting > 0 || !hasBatchScope() || selectedBatchMod().isEmpty()) return;
        String category = categoryIndex == 0 ? "*" : categoryString();
        if (removeMode) {
            MswNetwork.CHANNEL.sendToServer(new DeleteRulePacket(scopeString(), category, "@" + selectedBatchMod()));
            batchRemovePending = true;
            setStatus("Removing batch rule...", GRAY);
        } else {
            MswNetwork.CHANNEL.sendToServer(new SetRulePacket(scopeString(), category, "@" + selectedBatchMod(), true, batchFactor()));
            batchRemovePending = false;
            setStatus("Applying batch rule...", GRAY);
        }
        batchPending = true;
    }

    private void removeBatchRule() {
        if (batchPending || awaiting > 0 || !hasBatchScope() || selectedBatchMod().isEmpty()) return;
        previewActive = true;
        removeMode = true;
        batchModExplicit = true;
        if (!scopeAllBiomes && selectedBiomeId != null) batchBiomeScope = selectedBiomeId;
        requestPage();
        syncBatchControls();
        setStatus("Preview of removal. Press Apply to remove the rule", AMBER);
    }

    private void selectBatchMod() {
        String mod = selectedBatchMod();
        if (mod.isEmpty()) return;
        for (Row row : allRows) if (row.namespace().equals(mod)) multiSelected.add(mobKey(row));
        syncBatchControls();
    }

    private void clearMultiSelection() {
        multiSelected.clear();
        lastClickedRow = null;
        syncBatchControls();
    }

    private void stageBatchSelection() {
        double factor = batchFactor();
        Map<String, Edit> before = snapshot();
        int changes = 0;
        int rounded = 0;
        for (Row row : allRows) {
            if (!multiSelected.contains(mobKey(row))) continue;
            int current = working(row);
            double exact = current * factor;
            int next = factor == 0 || current == 0 ? 0 : (int) Math.max(1, Math.min(Integer.MAX_VALUE, Math.round(exact)));
            if (next != current) {
                edit(row, next);
                changes++;
                if (Math.abs(exact - next) > 1e-9) rounded++;
            }
        }
        commit(before);
        syncDetail();
        setStatus(changes == 0 ? "Nothing to stage" : "Staged " + changes + " changes, " + rounded + " rounded, press Save", changes == 0 ? GRAY : AMBER);
    }

    @Override
    public void tick() {
        if (!com.github.shinjoy991.mob_spawn_editor.client.ClientGate.serverHasMod()) {
            closeNoPermission();
            return;
        }
        super.tick();
        long now = System.currentTimeMillis();
        if (searchChangedAt != 0 && now - searchChangedAt >= 400) {
            searchChangedAt = 0;
            page = 0;
            resetView();
            requestPage();
        }
        updateResetBiomeButton(now);
        if (deleteConfirmUntil != 0 && now >= deleteConfirmUntil) {
            deleteConfirmUntil = 0;
            syncBatchControls();
        }
    }

    private void updateResetBiomeButton(long now) {
        if (resetBiomeButton == null || resetConfirmUntil == 0 || now < resetConfirmUntil) return;
        resetConfirmUntil = 0;
        resetBiomeButton.setMessage(Component.literal("Reset biome"));
    }

    private void resetView() {
        pageData = null;
        rows = List.of();
        allRows = List.of();
        listEntries = List.of();
        selectedBiomeId = null;
        selectedMobId = null;
        listScroll = 0;
        biomeScroll = 0;
        statusMessage = null;
        syncDetail();
    }

    private void changeCategory() {
        categoryIndex = (categoryIndex + 1) % (CATEGORIES.length + 1);
        if (view == View.MODS && categoryIndex == 0) categoryIndex = 1;
        previewActive = false;
        removeMode = false;
        clearMultiSelection();
        page = 0;
        searchChangedAt = 0;
        categoryButton.setMessage(categoryLabel());
        resetView();
        requestPage();
    }

    private void changePage(int delta) {
        if (pageData == null) return;
        if (searchChangedAt != 0) {
            searchChangedAt = 0;
            page = 0;
            resetView();
            requestPage();
            return;
        }
        int next = Mth.clamp(page + delta, 0, pageData.totalPages - 1);
        if (next == page) return;
        page = next;
        clearMultiSelection();
        resetView();
        requestPage();
    }

    private void cycleSortField() {
        weightSort = !weightSort;
        sortFieldButton.setMessage(sortFieldLabel());
        rebuildRows();
        syncDetail();
    }

    private void cycleSortDirection() {
        ascending = !ascending;
        sortDirectionButton.setMessage(sortDirectionLabel());
        rebuildRows();
        syncDetail();
    }

    private void toggleMode() {
        percentMode = !percentMode;
        modeButton.setMessage(modeLabel());
        syncDetail();
    }

    public void receivePage(PagePacket packet) {
        if (!packet.category.equals(categoryString()) || packet.page != page) return;
        pageData = packet;
        boolean found = false;
        for (PagePacket.BiomeData biome : packet.biomes) {
            if (biome.biome().equals(selectedBiomeId)) found = true;
        }
        if (!found) {
            selectedBiomeId = packet.biomes.isEmpty() ? null : packet.biomes.get(0).biome();
            selectedMobId = null;
            clearMultiSelection();
            listScroll = 0;
        }
        biomeScroll = Mth.clamp(biomeScroll, 0, Math.max(0, packet.biomes.size() - biomeRowsVisible()));
        if (clearAfterPage) {
            pending.clear();
            undo.clear();
            redo.clear();
            clearAfterPage = false;
        }
        rebuildRows();
        syncBatchControls();
        syncDetail();
    }

    public void receiveRules(List<RulesPacket.RuleData> rules) {
        rulesData = List.copyOf(rules);
        rulesPending = false;
        selectedRuleIndex = -1;
        ruleScroll = 0;
        syncBatchControls();
    }

    public void receiveAccess(AccessPacket packet) {
        accessData = packet;
        accessScroll = Mth.clamp(accessScroll, 0, Math.max(0, accessListHeight() - accessListViewportHeight()));
        syncViewControls();
    }

    private void setAccessLevel(int delta) {
        if (accessData == null || !accessData.canManage) return;
        int level = Mth.clamp(accessData.requiredLevel + delta, 1, 4);
        if (level != accessData.requiredLevel) MswNetwork.CHANNEL.sendToServer(new ManageAccessPacket(0, "", level));
    }

    private void addEditor() {
        if (accessData == null || !accessData.canManage || editorNameBox.getValue().isBlank()) return;
        MswNetwork.CHANNEL.sendToServer(new ManageAccessPacket(1, editorNameBox.getValue().trim(), 0));
    }

    private int accessListViewportHeight() {
        return Math.max(0, height - 146);
    }

    private int accessListHeight() {
        return accessData == null ? 0 : accessData.editors.size() * 20;
    }

    private int rulesX0() {
        return cx0 + 2;
    }

    private int rulesX1() {
        return width - 8;
    }

    private int rulesTableTop() {
        return 38;
    }

    private int rulesTableBottom() {
        return height - 50;
    }

    private void openRuleDetails() {
        RulesPacket.RuleData rule = selectedRule();
        if (rule == null || rulesPending || ruleDeletePending) return;
        Minecraft.getInstance().setScreen(new RuleDetailScreen(this, rule, rulesScope(rule.scope()), rule.category().equals("*") ? "all categories" : rule.category(), rulesMob(rule.mob()), ruleReach(rule)));
    }

    public void beginRuleChange(String message) {
        ruleDeletePending = true;
        setStatus(message, GRAY);
    }

    private List<String> ruleReach(RulesPacket.RuleData rule) {
        if (pageData == null) return List.of("Open the Weights view to see how far this rule reaches");
        String prefix = rule.scope() + "|" + rule.category() + "|" + rule.mob() + "|";
        int mobs = 0;
        Set<String> biomes = new HashSet<>();
        String example = null;
        for (PagePacket.BiomeData biome : pageData.biomes) {
            for (PagePacket.MobData mob : biome.mobs()) {
                if (!mob.rule().startsWith(prefix)) continue;
                mobs++;
                biomes.add(biome.biome());
                if (example == null) example = mob.mob() + " in " + biomeLabel(biome.biome()) + ": " + mob.base() + " -> " + mob.effective();
            }
        }
        if (mobs == 0) return List.of("Decides no mob on the loaded page (tab " + categoryString().toUpperCase(Locale.ROOT) + ").", "Other pages or categories may still be affected.");
        return List.of("Decides " + mobs + " mob entries in " + biomes.size() + " biomes on the loaded page.", "Example: " + example);
    }

    private void openConfigFolder() {
        if (!Minecraft.getInstance().hasSingleplayerServer()) {
            setStatus("The rules file is on the server, open its config folder there", AMBER);
            return;
        }
        java.io.File folder = net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("mob_spawn_editor").toFile();
        folder.mkdirs();
        net.minecraft.Util.getPlatform().openFile(folder);
    }

    private void closeNoPermission() {
        Minecraft.getInstance().setScreen(null);
        if (Minecraft.getInstance().player != null) Minecraft.getInstance().player.displayClientMessage(Component.literal("Mob Spawn Editor: not available (no permission or server without the mod)"), false);
    }

    public void receiveResult(boolean ok, String message) {
        if ("No permission".equals(message)) {
            closeNoPermission();
            return;
        }
        if (batchPending) {
            batchPending = false;
            boolean noRule = batchRemovePending && NO_RULE.equals(message);
            boolean success = ok || noRule;
            batchRemovePending = false;
            setStatus(noRule ? "No such rule. Tab, scope and mod must match the saved rule" : message, noRule ? AMBER : success ? GREEN : RED);
            if (success) {
                previewActive = false;
                removeMode = false;
            }
            syncBatchControls();
            requestPage();
            return;
        }
        if (ruleDeletePending) {
            ruleDeletePending = false;
            boolean success = ok || NO_RULE.equals(message);
            setStatus(message, success ? GREEN : RED);
            if (success) {
                selectedRuleIndex = -1;
                requestRules();
                requestPage();
            }
            syncBatchControls();
            return;
        }
        if (awaiting <= 0) {
            setStatus(message, ok ? GREEN : RED);
            return;
        }
        awaiting--;
        if (!ok && !NO_RULE.equals(message)) {
            failed = true;
            lastError = message;
        }
        if (awaiting > 0) return;
        if (failed) {
            setStatus(lastError, RED);
        } else {
            clearAfterPage = true;
            setStatus("Saved", GREEN);
        }
        requestPage();
    }

    private void setStatus(String message, int color) {
        statusMessage = message;
        statusColor = color;
    }

    private void rebuildRows() {
        PagePacket.BiomeData biome = currentBiome();
        List<Row> list = new ArrayList<>();
        if (biome != null) {
            for (PagePacket.MobData mob : biome.mobs()) {
                ResourceLocation id = ResourceLocation.tryParse(mob.mob());
                EntityType<?> type = id != null && ForgeRegistries.ENTITY_TYPES.containsKey(id) ? ForgeRegistries.ENTITY_TYPES.getValue(id) : null;
                list.add(new Row(mob, type == null ? mob.mob() : type.getDescription().getString(), type, namespace(mob.mob())));
            }
        }
        Comparator<Row> byName = Comparator.comparing((Row row) -> row.name().toLowerCase(Locale.ROOT)).thenComparing(row -> row.data().mob());
        Comparator<Row> comparator = weightSort
                ? Comparator.comparingInt((Row row) -> row.data().effective()).thenComparing(byName)
                : byName;
        if (!ascending) comparator = comparator.reversed();
        list.sort(comparator);
        allRows = List.copyOf(list);
        String filter = mobQuery.toLowerCase(Locale.ROOT);
        rows = filter.isEmpty() ? allRows : allRows.stream()
                .filter(row -> row.name().toLowerCase(Locale.ROOT).contains(filter) || row.data().mob().toLowerCase(Locale.ROOT).contains(filter))
                .toList();
        if (selectedRow() == null) selectedMobId = null;
        List<ListEntry> entries = new ArrayList<>();
        if (categoryIndex == 0) {
            for (MobCategory category : CATEGORIES) {
                String categoryName = category.getName().toLowerCase(Locale.ROOT);
                List<Row> group = rows.stream().filter(row -> row.data().category().equals(categoryName)).toList();
                if (group.isEmpty()) continue;
                entries.add(new ListEntry(null, categoryName, 14));
                for (Row row : group) entries.add(new ListEntry(row, categoryName, ROW_H));
            }
        } else {
            for (Row row : rows) entries.add(new ListEntry(row, row.data().category(), ROW_H));
        }
        listEntries = List.copyOf(entries);
        listScroll = Mth.clamp(listScroll, 0, Math.max(0, listHeight() - (listBottom - listTop)));
        syncBatchControls();
    }

    private PagePacket.BiomeData currentBiome() {
        if (pageData == null) return null;
        for (PagePacket.BiomeData biome : pageData.biomes) {
            if (biome.biome().equals(selectedBiomeId)) return biome;
        }
        return null;
    }

    private Row selectedRow() {
        for (Row row : rows) {
            if (mobKey(row).equals(selectedMobId)) return row;
        }
        return null;
    }

    private String mobKey(Row row) {
        return row.data().category() + "|" + row.data().mob();
    }

    private int listHeight() {
        return listEntries.stream().mapToInt(ListEntry::height).sum();
    }

    private int biomeRowsVisible() {
        return Math.max(1, (height - 4 - 90) / BIOME_ROW_H);
    }

    private String key(Row row) {
        return row.data().category() + "|" + selectedBiomeId + "|" + row.data().mob();
    }

    private int working(Row row) {
        Edit edit = pending.get(key(row));
        if (edit == null) edit = pending.get(banAllKey(row));
        if (edit == null) return row.data().effective();
        return edit.weight() == RESET ? row.data().base() : edit.weight();
    }

    private String banAllKey(Row row) {
        return row.data().category() + "|*|" + row.data().mob();
    }

    private boolean isPending(Row row) {
        return pending.containsKey(key(row)) || pending.containsKey(banAllKey(row));
    }

    private boolean banAllActive(Row row) {
        String[] parts = row.data().rule().split("\\|", 4);
        return parts.length == 4 && parts[0].equals("*") && parts[2].equals(row.data().mob()) && parts[3].equals("=0");
    }

    private void banHere() {
        Row row = selectedRow();
        if (row == null) return;
        Map<String, Edit> before = snapshot();
        edit(row, 0);
        commit(before);
        syncDetail();
    }

    private void banAll() {
        Row row = selectedRow();
        if (row == null) return;
        Map<String, Edit> before = snapshot();
        String key = banAllKey(row);
        if (pending.containsKey(key)) {
            pending.remove(key);
        } else if (banAllActive(row)) {
            String[] parts = row.data().rule().split("\\|", 4);
            pending.put(key, new Edit(parts[1], "*", row.data().mob(), RESET));
        } else {
            pending.put(key, new Edit(row.data().category(), "*", row.data().mob(), 0));
        }
        commit(before);
        syncDetail();
    }

    private int totalWorking(String category) {
        int sum = 0;
        for (Row row : allRows) if (row.data().category().equals(category)) sum += Math.max(0, working(row));
        return sum;
    }

    private int totalBase(String category) {
        int sum = 0;
        for (Row row : allRows) if (row.data().category().equals(category)) sum += Math.max(0, row.data().base());
        return sum;
    }

    private int totalEffective(String category) {
        int sum = 0;
        for (Row row : allRows) if (row.data().category().equals(category)) sum += Math.max(0, row.data().effective());
        return sum;
    }

    private int totalPreview(String category) {
        int sum = 0;
        for (Row row : allRows) if (row.data().category().equals(category)) sum += Math.max(0, row.data().preview());
        return sum;
    }

    private int roundedPreviewCount() {
        double factor = batchFactor();
        int count = 0;
        for (Row row : allRows) {
            if (!row.namespace().equals(selectedBatchMod())) continue;
            double exact = row.data().base() * factor;
            if ((row.data().preview() != row.data().effective() || Math.abs(exact - Math.rint(exact)) > 1e-9) && Math.abs(exact - row.data().preview()) > 1e-9) count++;
        }
        return count;
    }

    private String selectedGroupCategory() {
        Row selected = selectedRow();
        if (selected != null) return selected.data().category();
        if (categoryIndex != 0) return categoryString();
        for (MobCategory category : CATEGORIES) {
            String name = category.getName().toLowerCase(Locale.ROOT);
            if (allRows.stream().anyMatch(row -> row.data().category().equals(name))) return name;
        }
        return CATEGORIES[0].getName().toLowerCase(Locale.ROOT);
    }

    private String categoryDisplayName(String category) {
        return category.toUpperCase(Locale.ROOT);
    }

    private void edit(Row row, int weight) {
        if (weight == row.data().effective()) pending.remove(key(row));
        else pending.put(key(row), new Edit(row.data().category(), selectedBiomeId, row.data().mob(), weight));
    }

    private Map<String, Edit> snapshot() {
        return new LinkedHashMap<>(pending);
    }

    private void commit(Map<String, Edit> before) {
        if (before.equals(pending)) return;
        undo.push(before);
        if (undo.size() > 100) undo.removeLast();
        redo.clear();
        confirmClose = false;
    }

    private void undo() {
        if (undo.isEmpty()) return;
        redo.push(snapshot());
        restore(undo.pop());
    }

    private void redo() {
        if (redo.isEmpty()) return;
        undo.push(snapshot());
        restore(redo.pop());
    }

    private void restore(Map<String, Edit> state) {
        pending.clear();
        pending.putAll(state);
        syncDetail();
    }

    private void discard() {
        Map<String, Edit> before = snapshot();
        pending.clear();
        commit(before);
        syncDetail();
    }

    private void save() {
        if (pending.isEmpty() || awaiting > 0) return;
        awaiting = pending.size();
        failed = false;
        for (Edit edit : pending.values()) {
            if (edit.weight() == RESET) MswNetwork.CHANNEL.sendToServer(new DeleteRulePacket(edit.biome(), edit.category(), edit.mob()));
            else MswNetwork.CHANNEL.sendToServer(new SetRulePacket(edit.biome(), edit.category(), edit.mob(), false, edit.weight()));
        }
        setStatus("Saving " + awaiting + " changes...", GRAY);
    }

    private void resetSelected() {
        Row row = selectedRow();
        if (row == null) return;
        Map<String, Edit> before = snapshot();
        if (row.data().effective() == row.data().base()) pending.remove(key(row));
        else pending.put(key(row), new Edit(row.data().category(), selectedBiomeId, row.data().mob(), RESET));
        commit(before);
        syncDetail();
    }

    private void resetBiome() {
        long now = System.currentTimeMillis();
        if (resetConfirmUntil == 0 || now >= resetConfirmUntil) {
            resetConfirmUntil = now + 4000;
            resetBiomeButton.setMessage(Component.empty());
            return;
        }
        resetConfirmUntil = 0;
        resetBiomeButton.setMessage(Component.literal("Reset biome"));
        if (currentBiome() == null) return;
        Map<String, Edit> before = snapshot();
        int count = 0;
        for (Row row : allRows) {
            if (row.data().effective() != row.data().base()) {
                pending.put(key(row), new Edit(row.data().category(), selectedBiomeId, row.data().mob(), RESET));
                count++;
            }
        }
        commit(before);
        syncDetail();
        setStatus(count == 0 ? "Nothing to reset" : "Staged reset of " + count + " mobs, press Save", count == 0 ? GRAY : AMBER);
    }

    private int sliderMax(Row row) {
        int others = totalWorking(row.data().category()) - Math.max(0, working(row));
        return Math.max(100, Math.max(Math.max(row.data().base() * 3, row.data().effective()), others * 4));
    }

    private double currentPercent(Row row) {
        int total = totalWorking(row.data().category());
        return total <= 0 ? 0.0 : Math.max(0, working(row)) * 100.0 / total;
    }

    private int weightFromPercent(Row row, double percent) {
        int others = totalWorking(row.data().category()) - Math.max(0, working(row));
        if (others <= 0) return -1;
        double p = Mth.clamp(percent, 0.0, 99.9);
        return (int) Math.max(0, Math.min(1_000_000L, Math.round(p / (100.0 - p) * others)));
    }

    private String boxText(Row row) {
        return percentMode ? String.format(Locale.ROOT, "%.1f", currentPercent(row)) : Integer.toString(working(row));
    }

    private void syncDetail() {
        if (slider == null || box == null || resetButton == null) return;
        Row row = selectedRow();
        boolean has = row != null;
        syncBatchControls();
        slider.visible = has && view == View.WEIGHTS && activeTab == ActiveTab.MOB;
        slider.active = slider.visible && !previewActive;
        box.visible = has && view == View.WEIGHTS && activeTab == ActiveTab.MOB;
        box.active = box.visible && !previewActive;
        resetButton.visible = has && view == View.WEIGHTS && activeTab == ActiveTab.MOB;
        resetButton.active = resetButton.visible && !previewActive;
        if (!has) return;
        box.setValue(boxText(row));
        slider.setState(percentMode ? currentPercent(row) / 100.0 : (double) working(row) / sliderMax(row));
    }

    private void onSlider(double value) {
        Row row = selectedRow();
        if (row == null) return;
        int weight = percentMode ? weightFromPercent(row, value * 100.0) : (int) Math.round(value * sliderMax(row));
        if (weight < 0) return;
        edit(row, weight);
        box.setValue(boxText(row));
    }

    private void commitBox() {
        Row row = selectedRow();
        if (row == null) return;
        double value;
        try {
            value = Double.parseDouble(box.getValue());
        } catch (NumberFormatException e) {
            syncDetail();
            return;
        }
        int weight = percentMode ? weightFromPercent(row, value) : (int) Math.min(1_000_000L, Math.round(value));
        if (weight < 0) {
            setStatus("This mob is alone in the list", RED);
            return;
        }
        Map<String, Edit> before = snapshot();
        edit(row, weight);
        commit(before);
        syncDetail();
    }

    private String typedPreview(Row row) {
        double value;
        try {
            value = Double.parseDouble(box.getValue());
        } catch (NumberFormatException e) {
            return "";
        }
        if (percentMode) {
            int weight = weightFromPercent(row, value);
            return weight < 0 ? "alone in list" : "-> weight " + weight;
        }
        int weight = (int) Math.min(1_000_000L, Math.round(value));
        int others = totalWorking(row.data().category()) - Math.max(0, working(row));
        return "-> " + pct(weight, weight + others) + "% of pool";
    }

    private LivingEntity previewEntity(Row row) {
        String id = row.data().mob();
        LivingEntity cached = previews.get(id);
        if (cached != null) return cached;
        if (row.type() == null || previewFailed.contains(id)) return null;
        try {
            Entity entity = row.type().create(Minecraft.getInstance().level);
            if (entity instanceof LivingEntity living) {
                previews.put(id, living);
                return living;
            }
        } catch (Exception ignored) {
        }
        previewFailed.add(id);
        return null;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (hasControlDown()) {
            if (keyCode == 90) {
                if (hasShiftDown()) redo();
                else undo();
                return true;
            }
            if (keyCode == 89) {
                redo();
                return true;
            }
            if (keyCode == 83) {
                save();
                return true;
            }
        }
        if ((keyCode == 257 || keyCode == 335) && box != null && box.isFocused()) {
            commitBox();
            return true;
        }
        if ((keyCode == 257 || keyCode == 335) && targetBox != null && targetBox.isFocused()) {
            applyTarget();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button != 0) return false;
        if (view == View.ACCESS && accessData != null && accessData.canManage && mouseX >= width - 42 && mouseX < width - 18 && mouseY >= 82 && mouseY < height - 64) {
            int index = (int) ((mouseY - 82 + accessScroll) / 20);
            if (index >= 0 && index < accessData.editors.size()) MswNetwork.CHANNEL.sendToServer(new ManageAccessPacket(2, accessData.editors.get(index).uuid(), 0));
            return true;
        }
        if (view == View.RULES && mouseX >= rulesX0() && mouseX < rulesX1() - 6 && mouseY >= ruleTableBodyTop() && mouseY < ruleTableBodyBottom()) {
            if (rulesData == null) return true;
            int index = (int) ((mouseY - ruleTableBodyTop() + ruleScroll) / 14);
            if (index >= 0 && index < rulesData.size()) {
                selectedRuleIndex = index;
                deleteConfirmUntil = 0;
                syncBatchControls();
                long clickedAt = System.currentTimeMillis();
                if (index == lastRuleClickIndex && clickedAt - lastRuleClickAt < 400) {
                    lastRuleClickIndex = -1;
                    openRuleDetails();
                    return true;
                }
                lastRuleClickIndex = index;
                lastRuleClickAt = clickedAt;
            }
            return true;
        }
        if ((view != View.WEIGHTS && view != View.MODS) || pageData == null) return false;
        if (mouseX >= 6 && mouseX < 4 + leftW && mouseY >= 90) {
            int slot = (int) ((mouseY - 90) / BIOME_ROW_H);
            int index = biomeScroll + slot;
            if (slot < biomeRowsVisible() && index < pageData.biomes.size()) {
                selectedBiomeId = pageData.biomes.get(index).biome();
                selectedMobId = null;
                if (previewActive && !scopeAllBiomes) batchBiomeScope = selectedBiomeId;
                clearMultiSelection();
                listScroll = 0;
                setFocused(null);
                rebuildRows();
                syncDetail();
                if (previewActive) requestPage();
                return true;
            }
        }
        if (view == View.MODS) {
            if (mouseX >= cx0 && mouseX < cx1 && mouseY >= listTop && mouseY < listBottom) {
                List<ModEntry> shown = shownModEntries();
                int index = (int) ((mouseY - listTop + modsScroll) / ROW_H);
                if (index >= 0 && index < shown.size()) {
                    selectMod(shown.get(index));
                    return true;
                }
            }
            return false;
        }
        if (mouseX >= cx0 && mouseX < cx1 && mouseY >= listTop && mouseY < listBottom) {
            int offset = 0;
            for (ListEntry entry : listEntries) {
                int y = listTop + offset - listScroll;
                if (mouseY >= y && mouseY < y + entry.height()) {
                    if (entry.row() == null) return true;
                    String clicked = mobKey(entry.row());
                    List<String> display = listEntries.stream().filter(item -> item.row() != null).map(item -> mobKey(item.row())).toList();
                    if (hasShiftDown() && lastClickedRow != null && display.contains(lastClickedRow)) {
                        int first = display.indexOf(lastClickedRow);
                        int last = display.indexOf(clicked);
                        multiSelected.clear();
                        for (int i = Math.min(first, last); i <= Math.max(first, last); i++) multiSelected.add(display.get(i));
                        lastClickedRow = clicked;
                    } else if (hasControlDown()) {
                        if (!multiSelected.add(clicked)) multiSelected.remove(clicked);
                        lastClickedRow = clicked;
                    } else {
                        multiSelected.clear();
                        lastClickedRow = clicked;
                    }
                    selectedMobId = clicked;
                    setFocused(null);
                    syncDetail();
                    return true;
                }
                offset += entry.height();
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int step = (int) -Math.signum(delta) * 2;
        if (view == View.RULES && mouseX >= rulesX0() && mouseX < rulesX1() && mouseY >= rulesTableTop() && mouseY < rulesTableBottom()) {
            ruleScroll = Mth.clamp(ruleScroll + step * 14, 0, Math.max(0, ruleListHeight() - (ruleTableBodyBottom() - ruleTableBodyTop())));
            return true;
        }
        if (view == View.ACCESS && mouseX >= cx0 && mouseX < width - 4 && mouseY >= 82 && mouseY < height - 64) {
            accessScroll = Mth.clamp(accessScroll + step * 20, 0, Math.max(0, accessListHeight() - accessListViewportHeight()));
            return true;
        }
        if (view == View.HELP && mouseX >= cx0 && mouseX < width - 4 && mouseY >= 34 && mouseY < height - 18) {
            faqScroll = Mth.clamp(faqScroll + step * 10, 0, Math.max(0, faqContentHeight(width - cx0 - 36) - (height - 54)));
            return true;
        }
        if (view == View.MODS) {
            if (pageData != null && mouseX >= cx0 && mouseX < cx1) {
                modsScroll = Mth.clamp(modsScroll + step * ROW_H, 0, Math.max(0, shownModEntries().size() * ROW_H - (listBottom - listTop)));
                return true;
            }
            if (pageData != null && mouseX < 4 + leftW) {
                biomeScroll = Mth.clamp(biomeScroll + step, 0, Math.max(0, pageData.biomes.size() - biomeRowsVisible()));
                return true;
            }
            return super.mouseScrolled(mouseX, mouseY, delta);
        }
        if (view != View.WEIGHTS) return super.mouseScrolled(mouseX, mouseY, delta);
        if (pageData != null && mouseX >= cx0 && mouseX < cx1) {
            listScroll = Mth.clamp(listScroll + step * ROW_H, 0, Math.max(0, listHeight() - (listBottom - listTop)));
            return true;
        }
        if (pageData != null && mouseX < 4 + leftW) {
            biomeScroll = Mth.clamp(biomeScroll + step, 0, Math.max(0, pageData.biomes.size() - biomeRowsVisible()));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        if (!pending.isEmpty() && !confirmClose) {
            confirmClose = true;
            setStatus("Unsaved changes. Save them, or press Close again to discard", AMBER);
            return;
        }
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public void removed() {
        previews.clear();
        previewFailed.clear();
        super.removed();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.fill(0, 0, width, height, 0xF00B0D11);
        if (!tooltipsReady) {
            addTooltips();
            tooltipsReady = true;
        }
        updateResetBiomeButton(System.currentTimeMillis());
        syncBatchControls();
        syncViewControls();
        undoButton.active = !undo.isEmpty();
        redoButton.active = !redo.isEmpty();
        saveButton.active = !pending.isEmpty() && awaiting == 0;
        saveButton.setMessage(Component.literal(pending.isEmpty() ? "Save" : "Save (" + pending.size() + ")"));
        discardButton.active = !pending.isEmpty();
        prevButton.active = pageData != null && page > 0;
        nextButton.active = pageData != null && page + 1 < pageData.totalPages;
        resetBiomeButton.active = !previewActive;
        if (view == View.WEIGHTS) {
            g.fill(4, 30, 4 + leftW, height - 4, 0xCC11151B);
            g.fill(cx0, 30, cx1, height - 4, 0xAA11151B);
            g.fill(rx0, 30, width - 4, height - 4, 0xCC11151B);
            String pageText = pageData == null ? "page " + (page + 1) + "/..." : "page " + (pageData.page + 1) + "/" + pageData.totalPages;
            if (!biomeQuery.isEmpty() || !mobQuery.isEmpty()) pageText += " (filtered)";
            g.drawCenteredString(font, pageText, 4 + leftW / 2, 76, WHITE);
            if (pageData == null) g.drawCenteredString(font, "Loading...", (cx0 + cx1) / 2, height / 2, WHITE);
            else if (pageData.biomes.isEmpty()) g.drawString(font, "No biomes on this page", cx0 + 6, 38, WHITE);
            else {
                renderBiomes(g);
                renderCenter(g, mouseX, mouseY);
            }
            if (activeTab == ActiveTab.BATCH) renderBatchPanel(g);
            else renderDetail(g, mouseX, mouseY);
        } else if (view == View.MODS) {
            renderModsView(g, mouseX, mouseY);
        } else {
            g.fill(4, 30, 4 + leftW, height - 4, 0xCC11151B);
            g.fill(cx0, 30, width - 4, height - 4, 0xAA11151B);
            if (view == View.RULES) renderRulesTable(g, mouseX, mouseY);
            else if (view == View.ACCESS) renderAccess(g);
            else renderHelp(g);
        }
        String hint = percentMode ? "% = share of weight pool, not spawn chance" : "* changed  ~ unsaved  Ctrl+Z undo  Ctrl+Y redo";
        int footerY = height - 14;
        int statusWidth = statusMessage == null ? 0 : font.width(statusMessage) + 12;
        if (statusMessage != null) g.drawString(font, clip(statusMessage, cx1 - cx0 - 12), cx0 + 6, footerY, statusColor);
        if (statusWidth + font.width(hint) + 12 <= cx1 - cx0) g.drawString(font, hint, cx1 - 6 - font.width(hint), footerY, GRAY);
        super.render(g, mouseX, mouseY, partialTick);
        if (view == View.WEIGHTS && resetConfirmUntil != 0) g.drawCenteredString(font, "Confirm?", resetBiomeButton.getX() + resetBiomeButton.getWidth() / 2, resetBiomeButton.getY() + 3, AMBER);
        if (view == View.RULES && deleteConfirmUntil != 0) g.drawCenteredString(font, "Confirm?", deleteRuleButton.getX() + deleteRuleButton.getWidth() / 2, deleteRuleButton.getY() + 3, AMBER);
    }

    private List<ModEntry> modEntries() {
        Map<String, int[]> sums = new TreeMap<>();
        String category = categoryString();
        for (Row row : allRows) {
            if (!row.data().category().equals(category)) continue;
            int[] sum = sums.computeIfAbsent(row.namespace(), k -> new int[6]);
            sum[0]++;
            sum[1] += Math.max(0, row.data().effective());
            sum[2] += Math.max(0, row.data().preview());
            String[] parts = row.data().rule().split("\\|", 4);
            if (parts.length == 4 && parts[2].equals(row.data().mob())) {
                sum[3] += Math.max(0, row.data().effective());
                sum[5]++;
            } else {
                sum[4] += Math.max(0, row.data().base());
            }
        }
        List<ModEntry> entries = new ArrayList<>();
        for (Map.Entry<String, int[]> entry : sums.entrySet()) {
            int[] sum = entry.getValue();
            entries.add(new ModEntry(entry.getKey(), sum[0], sum[1], sum[2], sum[3], sum[4], sum[5]));
        }
        return entries;
    }

    private List<ModEntry> shownModEntries() {
        String filter = modQuery.toLowerCase(Locale.ROOT);
        return modEntries().stream().filter(entry -> filter.isEmpty() || entry.mod().toLowerCase(Locale.ROOT).contains(filter)).toList();
    }

    private ModEntry selectedModEntry() {
        if (batchMod == null) return null;
        for (ModEntry entry : modEntries()) {
            if (entry.mod().equals(batchMod)) return entry;
        }
        return null;
    }

    private int currentModTotal() {
        return modEntries().stream().mapToInt(ModEntry::current).sum();
    }

    private double factorForTarget(ModEntry entry, int total, double targetPercent) {
        int others = total - entry.current();
        if (others <= 0 || entry.baseVar() <= 0) return -1;
        double share = Mth.clamp(targetPercent, 0.0, 99.9) / 100.0;
        double variable = share / (1.0 - share) * others - entry.fixed();
        return Math.min(1000.0, Math.max(0.0, variable) / entry.baseVar());
    }

    private void selectMod(ModEntry entry) {
        batchMod = entry.mod();
        batchModExplicit = true;
        targetBox.setValue(pct(entry.current(), currentModTotal()));
        if (previewActive) requestPage();
        syncBatchControls();
    }

    private void applyTarget() {
        ModEntry entry = selectedModEntry();
        if (entry == null || selectedBiomeId == null || batchPending || awaiting > 0) return;
        double target;
        try {
            target = Double.parseDouble(targetBox.getValue());
        } catch (NumberFormatException e) {
            setStatus("Enter a target percent", RED);
            return;
        }
        double factor = factorForTarget(entry, currentModTotal(), target);
        if (factor < 0) {
            setStatus(entry.baseVar() <= 0 ? "Every mob of this mod has its own rule here" : "This mod has the whole pool here, its share cannot change", AMBER);
            return;
        }
        suppressFactorRequest = true;
        factorBox.setValue(String.format(Locale.ROOT, "%.3f", factor).replaceAll("0+$", "").replaceAll("\\.$", ""));
        suppressFactorRequest = false;
        previewActive = true;
        removeMode = false;
        batchModExplicit = true;
        if (!scopeAllBiomes) batchBiomeScope = selectedBiomeId;
        requestPage();
        syncBatchControls();
        setStatus("Preview of the closest reachable share. Press Apply to save the rule", AMBER);
    }

    private void renderModsView(GuiGraphics g, int mouseX, int mouseY) {
        g.fill(4, 30, 4 + leftW, height - 4, 0xCC11151B);
        g.fill(cx0, 30, cx1, height - 4, 0xAA11151B);
        g.fill(rx0, 30, width - 4, height - 4, 0xCC11151B);
        String pageText = pageData == null ? "page " + (page + 1) + "/..." : "page " + (pageData.page + 1) + "/" + pageData.totalPages;
        if (!biomeQuery.isEmpty()) pageText += " (filtered)";
        g.drawCenteredString(font, pageText, 4 + leftW / 2, 76, WHITE);
        if (pageData == null) {
            g.drawCenteredString(font, "Loading...", (cx0 + cx1) / 2, height / 2, WHITE);
        } else if (pageData.biomes.isEmpty()) {
            g.drawString(font, "No biomes on this page", cx0 + 6, 38, WHITE);
        } else {
            renderBiomes(g);
            renderMods(g, mouseX, mouseY);
        }
        renderModsPanel(g);
    }

    private void renderMods(GuiGraphics g, int mouseX, int mouseY) {
        PagePacket.BiomeData biome = currentBiome();
        if (biome == null) return;
        List<ModEntry> all = modEntries();
        List<ModEntry> shown = shownModEntries();
        int currentTotal = all.stream().mapToInt(ModEntry::current).sum();
        int previewTotal = all.stream().mapToInt(ModEntry::preview).sum();
        int shareTotal = previewActive ? previewTotal : currentTotal;
        int bx0 = cx0 + 6;
        int bx1 = cx1 - 6;
        g.drawString(font, clip(biomeLabel(biome.biome()) + "  " + categoryString().toUpperCase(Locale.ROOT) + " " + currentTotal, bx1 - bx0), bx0, 34, WHITE);
        if (previewActive) g.drawString(font, clip((removeMode ? "Preview removal: " + selectedBatchMod() : "Preview: " + selectedBatchMod() + " x" + factorBox.getValue()) + ", " + (scopeAllBiomes ? "all biomes" : biomeLabel(scopeString())), bx1 - bx0), bx0, 45, AMBER);
        int barTop = 56;
        g.fill(bx0, barTop, bx1, barTop + 8, 0xFF333333);
        int x = bx0;
        int legendX = bx0;
        for (ModEntry entry : all) {
            int value = previewActive ? entry.preview() : entry.current();
            if (value <= 0 || shareTotal <= 0) continue;
            int end = Math.min(bx1, x + Math.max(1, (int) ((long) value * (bx1 - bx0) / shareTotal)));
            g.fill(x, barTop, end, barTop + 8, modColor(entry.mod()));
            x = end;
            String text = clip(entry.mod(), 64) + " " + pct(value, shareTotal) + "%";
            int itemWidth = font.width(text) + 14;
            if (legendX + itemWidth <= bx1) {
                g.fill(legendX, barTop + 13, legendX + 6, barTop + 19, modColor(entry.mod()));
                g.drawString(font, text, legendX + 9, barTop + 10, 0xFFCCCCCC);
                legendX += itemWidth;
            }
        }
        int x0 = cx0 + 2;
        int x1 = cx1 - 8;
        if (shown.isEmpty()) g.drawString(font, "No mod matches", cx0 + 8, listTop + 4, GRAY);
        g.enableScissor(cx0, listTop, cx1, listBottom);
        for (int i = 0; i < shown.size(); i++) {
            int y = listTop + i * ROW_H - modsScroll;
            if (y + ROW_H <= listTop || y >= listBottom) continue;
            ModEntry entry = shown.get(i);
            boolean selected = entry.mod().equals(batchMod);
            boolean hover = mouseX >= x0 && mouseX < x1 && mouseY >= Math.max(y, listTop) && mouseY < Math.min(y + ROW_H, listBottom);
            if (selected) g.fill(x0, y, x1, y + ROW_H - 1, 0x66406080);
            else if (hover) g.fill(x0, y, x1, y + ROW_H - 1, 0x33FFFFFF);
            g.fill(x0 + 4, y + 7, x0 + 12, y + 15, modColor(entry.mod()));
            boolean changed = previewActive && entry.preview() != entry.current();
            String value = previewActive ? pct(entry.current(), currentTotal) + "% -> " + pct(entry.preview(), previewTotal) + "%" : pct(entry.current(), currentTotal) + "%";
            int valueX = x1 - 3 - font.width(value);
            int barW = Mth.clamp((x1 - x0) / 4, 30, 70);
            int barX1 = valueX - 5;
            int barX0 = barX1 - barW;
            int nameX = x0 + 16;
            g.drawString(font, clip(entry.mod(), barX0 - 4 - nameX), nameX, y + 2, changed ? LIGHT_BLUE : WHITE);
            g.drawString(font, clip(entry.mobs() + " mobs" + (entry.owned() > 0 ? ", " + entry.owned() + " own rule" : ""), barX0 - 4 - nameX), nameX, y + 12, GRAY);
            g.fill(barX0, y + 8, barX1, y + 14, 0xFF333333);
            int share = previewActive ? entry.preview() : entry.current();
            int fill = shareTotal <= 0 ? 0 : (int) ((long) share * barW / shareTotal);
            if (fill > 0) g.fill(barX0, y + 8, barX0 + fill, y + 14, modColor(entry.mod()));
            g.drawString(font, value, valueX, y + 7, changed ? LIGHT_BLUE : WHITE);
        }
        g.disableScissor();
        int contentHeight = shown.size() * ROW_H;
        int track = listBottom - listTop;
        if (contentHeight > track) {
            int thumb = Math.max(10, track * track / contentHeight);
            int thumbY = listTop + (track - thumb) * modsScroll / Math.max(1, contentHeight - track);
            g.fill(cx1 - 5, listTop, cx1 - 2, listBottom, 0xFF222222);
            g.fill(cx1 - 5, thumbY, cx1 - 2, thumbY + thumb, 0xFF888888);
        }
    }

    private void renderModsPanel(GuiGraphics g) {
        int x = rx0 + 5;
        int width = rightW - 10;
        g.drawString(font, "Goal %", x, 54, GRAY);
        g.drawString(font, "Factor", x, 72, GRAY);
        ModEntry entry = selectedModEntry();
        if (entry == null) {
            g.drawString(font, clip("Select a mod in the list", width), x, 146, GRAY);
            return;
        }
        String note;
        if (removeMode) note = "Removes the saved rule. Press Apply to confirm.";
        else if (currentModTotal() - entry.current() <= 0) note = "This mod has the whole pool here, its share cannot change.";
        else if (entry.baseVar() <= 0) note = "Every mob of this mod has its own rule here.";
        else if (entry.owned() > 0) note = entry.owned() + " mobs keep their own rule. Type a target percent and press Enter.";
        else note = "Type a target percent and press Enter. The factor multiplies the base weights.";
        g.drawString(font, clip(entry.mod(), width), x, 146, WHITE);
        g.drawString(font, entry.mobs() + " mobs", x, 157, GRAY);
        int noteY = 168;
        for (FormattedCharSequence line : font.split(Component.literal(note), width)) {
            if (noteY > height - 16) break;
            g.drawString(font, line, x, noteY, GRAY);
            noteY += 10;
        }
    }

    private void renderBiomes(GuiGraphics g) {
        int visible = biomeRowsVisible();
        List<PagePacket.BiomeData> biomes = pageData.biomes;
        for (int i = biomeScroll; i < Math.min(biomes.size(), biomeScroll + visible); i++) {
            int y = 90 + (i - biomeScroll) * BIOME_ROW_H;
            String id = biomes.get(i).biome();
            boolean selected = id.equals(selectedBiomeId);
            boolean edited = hasPending(id);
            if (selected) g.fill(6, y - 1, 4 + leftW - 2, y + BIOME_ROW_H - 1, 0xFF35465A);
            String label = id.startsWith("minecraft:") ? id.substring(10) : id;
            String marker = edited ? " ~" : "";
            g.drawString(font, clip(label, leftW - 14 - font.width(marker)) + marker, 9, y + 1, edited ? CYAN : selected ? WHITE : 0xFFBBBBBB);
        }
    }

    private boolean hasPending(String biome) {
        for (Edit edit : pending.values()) {
            if (edit.biome().equals(biome)) return true;
        }
        return false;
    }

    private void renderCenter(GuiGraphics g, int mouseX, int mouseY) {
        PagePacket.BiomeData biome = currentBiome();
        if (biome == null) return;
        String groupCategory = selectedGroupCategory();
        int total = totalWorking(groupCategory);
        int bx0 = cx0 + 6;
        int bx1 = cx1 - 6;
        g.drawString(font, clip(biomeLabel(biome.biome()) + "  " + categoryDisplayName(groupCategory) + " " + total, bx1 - bx0 - resetBiomeButton.getWidth() - 4), bx0, 34, WHITE);
        if (previewActive) g.drawString(font, clip((removeMode ? "Preview removal: " + selectedBatchMod() : "Preview: " + selectedBatchMod() + " x" + factorBox.getValue()) + ", " + (scopeAllBiomes ? "all biomes" : biomeLabel(scopeString())), bx1 - bx0), bx0, 45, AMBER);
        int barTop = 56;
        g.fill(bx0, barTop, bx1, barTop + 8, 0xFF333333);
        Map<String, Integer> groups = new TreeMap<>();
        for (Row row : allRows) if (row.data().category().equals(groupCategory)) groups.merge(row.namespace(), Math.max(0, previewActive ? row.data().preview() : working(row)), Integer::sum);
        int shareTotal = previewActive ? totalPreview(groupCategory) : total;
        int x = bx0;
        int legendX = bx0;
        for (Map.Entry<String, Integer> entry : groups.entrySet()) {
            if (entry.getValue() <= 0 || shareTotal <= 0) continue;
            int end = Math.min(bx1, x + Math.max(1, (int) ((long) entry.getValue() * (bx1 - bx0) / shareTotal)));
            g.fill(x, barTop, end, barTop + 8, modColor(entry.getKey()));
            x = end;
            String text = entry.getKey() + " " + pct(entry.getValue(), shareTotal) + "%";
            int itemWidth = font.width(text) + 14;
            if (legendX + itemWidth <= bx1) {
                g.fill(legendX, barTop + 13, legendX + 6, barTop + 19, modColor(entry.getKey()));
                g.drawString(font, text, legendX + 9, barTop + 10, 0xFFCCCCCC);
                legendX += itemWidth;
            }
        }
        g.enableScissor(cx0, listTop, cx1, listBottom);
        int cursor = 0;
        for (ListEntry entry : listEntries) {
            int y = listTop + cursor - listScroll;
            if (y + entry.height() > listTop && y < listBottom) {
                if (entry.row() == null) {
                    int categoryTotal = totalWorking(entry.category());
                    g.fill(cx0 + 2, y, cx1 - 6, y + entry.height() - 1, 0xFF26313D);
                    g.drawString(font, categoryDisplayName(entry.category()) + "  pool " + categoryTotal, cx0 + 6, y + 3, 0xFFCCCCCC);
                } else {
                    String category = entry.row().data().category();
                    renderRow(g, entry.row(), y, mouseX, mouseY, totalWorking(category), totalBase(category));
                }
            }
            cursor += entry.height();
        }
        g.disableScissor();
        int listHeight = listHeight();
        int track = listBottom - listTop;
        if (listHeight > track) {
            int thumb = Math.max(10, track * track / listHeight);
            int thumbY = listTop + (track - thumb) * listScroll / Math.max(1, listHeight - track);
            g.fill(cx1 - 5, listTop, cx1 - 2, listBottom, 0xFF222222);
            g.fill(cx1 - 5, thumbY, cx1 - 2, thumbY + thumb, 0xFF888888);
        }
    }

    private void renderRow(GuiGraphics g, Row row, int y, int mouseX, int mouseY, int total, int totalBase) {
        int x0 = cx0 + 2;
        int x1 = cx1 - 8;
        boolean hover = mouseX >= x0 && mouseX < x1 && mouseY >= Math.max(y, listTop) && mouseY < Math.min(y + ROW_H, listBottom);
        if (mobKey(row).equals(selectedMobId)) g.fill(x0, y, x1, y + ROW_H - 1, 0x66406080);
        if (multiSelected.contains(mobKey(row))) g.fill(x0, y, x1, y + ROW_H - 1, 0x55FFFFFF);
        else if (hover) g.fill(x0, y, x1, y + ROW_H - 1, 0x33FFFFFF);
        SpawnEggItem egg = row.type() == null ? null : ForgeSpawnEggItem.fromEntityType(row.type());
        if (multiSelected.contains(mobKey(row))) g.drawString(font, "+", x0 + 2, y + 7, WHITE);
        if (egg != null) g.renderItem(new ItemStack(egg), x0 + 9, y + 3);
        int weight = previewActive ? row.data().preview() : working(row);
        int displayedTotal = previewActive ? totalPreview(row.data().category()) : total;
        int currentWeight = row.data().effective();
        int currentTotal = totalEffective(row.data().category());
        boolean unsaved = isPending(row);
        boolean changed = weight != row.data().base();
        String value = previewActive
                ? (percentMode ? pct(currentWeight, currentTotal) + "% -> " + pct(weight, displayedTotal) + "%" : currentWeight + " -> " + weight)
                : percentMode ? pct(weight, total) + "%" : Integer.toString(weight);
        int valueX = x1 - 3 - font.width(value);
        int barW = Mth.clamp((x1 - x0) / 4, 30, 70);
        int barX1 = valueX - 5;
        int barX0 = barX1 - barW;
        String marker = unsaved ? " ~" : changed ? " *" : "";
        int color = previewActive && row.data().preview() != row.data().effective() ? LIGHT_BLUE : unsaved ? CYAN : changed ? AMBER : weight == 0 ? 0xFF777777 : WHITE;
        int nameX = x0 + 22;
        g.drawString(font, clip(row.name(), barX0 - 4 - nameX - font.width(marker)) + marker, nameX, y + 2, color);
        g.drawString(font, clip(row.namespace(), barX0 - 4 - nameX), nameX, y + 12, GRAY);
        g.fill(barX0, y + 8, barX1, y + 14, 0xFF333333);
        int fill = displayedTotal <= 0 ? 0 : (int) ((long) Math.max(0, weight) * barW / displayedTotal);
        if (fill > 0) g.fill(barX0, y + 8, barX0 + fill, y + 14, modColor(row.namespace()));
        if (totalBase > 0) {
            int marker2 = barX0 + (int) ((long) Math.max(0, row.data().base()) * barW / totalBase);
            g.fill(marker2, y + 6, marker2 + 1, y + 16, WHITE);
        }
        g.drawString(font, value, valueX, y + 7, color);
    }

    private void renderDetail(GuiGraphics g, int mouseX, int mouseY) {
        int px0 = rx0 + 4;
        int px1 = width - 8;
        g.fill(px0, 48, px1, 48 + previewH, 0xFF1B1F26);
        Row row = selectedRow();
        if (row == null) {
            g.drawCenteredString(font, "Select a mob", (px0 + px1) / 2, 48 + previewH / 2 - 4, GRAY);
            return;
        }
        LivingEntity entity = previewEntity(row);
        if (entity != null) {
            float size = Math.max(0.3f, Math.max(entity.getBbHeight(), entity.getBbWidth()));
            int scale = Mth.clamp((int) (previewH * 0.7f / size), 4, 90);
            int centerX = (px0 + px1) / 2;
            int feetY = 48 + previewH - 8;
            entity.tickCount++;
            g.enableScissor(px0, 48, px1, 48 + previewH);
            try {
                InventoryScreen.renderEntityInInventoryFollowsMouse(g, centerX, feetY, scale, centerX - mouseX, feetY - previewH / 2 - mouseY, entity);
            } catch (Exception | LinkageError e) {
                previews.remove(row.data().mob());
                previewFailed.add(row.data().mob());
                Minecraft.getInstance().getEntityRenderDispatcher().setRenderShadow(true);
            }
            g.disableScissor();
        } else {
            g.drawCenteredString(font, "No preview", (px0 + px1) / 2, 48 + previewH / 2 - 4, GRAY);
        }
        int total = totalWorking(row.data().category());
        int weight = working(row);
        boolean unsaved = isPending(row);
        g.drawString(font, clip(categoryDisplayName(row.data().category()) + "  " + row.name(), px1 - px0), px0, detailY, WHITE);
        g.drawString(font, clip(row.namespace(), px1 - px0), px0, detailY + 10, GRAY);
        g.drawString(font, "Base " + row.data().base() + " (" + pct(row.data().base(), totalBase(row.data().category())) + "%)", px0, detailY + 20, 0xFFBBBBBB);
        g.drawString(font, "Now " + weight + " (" + pct(weight, total) + "%)" + (unsaved ? " ~" : ""), px0, detailY + 30, unsaved ? CYAN : WHITE);
        g.drawString(font, clip("Rule: " + ruleSummary(row.data().rule()), px1 - px0), px0, detailY + 40, row.data().rule().isEmpty() ? GRAY : AMBER);
        g.drawString(font, typedPreview(row), px0, detailY + 94, 0xFFCCCCCC);
    }

    private void renderBatchPanel(GuiGraphics g) {
        int x = rx0 + 5;
        int width = rightW - 10;
        int chosen = 0;
        for (Row row : allRows) if (row.namespace().equals(selectedBatchMod())) chosen++;
        g.drawString(font, "Factor", x, 72, GRAY);
        int rounded = roundedPreviewCount();
        String info = chosen + " mobs";
        g.drawString(font, info, x, 146, WHITE);
        if (rounded > 0) g.drawString(font, clip(", " + rounded + " rounded", width - font.width(info)), x + font.width(info), 146, AMBER);
        int noteY = 157;
        for (FormattedCharSequence line : font.split(Component.literal(removeMode ? "Removes the saved rule. Press Apply to confirm." : "Factor x BASE weight, replaces this mod's earlier rule."), width)) {
            if (noteY > 177) break;
            g.drawString(font, line, x, noteY, GRAY);
            noteY += 10;
        }
    }

    private void renderRulesTable(GuiGraphics g, int mouseX, int mouseY) {
        int x0 = rulesX0();
        int x1 = rulesX1();
        int tableWidth = Math.max(1, x1 - x0);
        int scopeWidth = tableWidth * 30 / 100;
        int categoryWidth = tableWidth * 18 / 100;
        int mobWidth = tableWidth * 27 / 100;
        int[] starts = {x0, x0 + scopeWidth, x0 + scopeWidth + categoryWidth, x0 + scopeWidth + categoryWidth + mobWidth};
        int[] widths = {scopeWidth, categoryWidth, mobWidth, tableWidth - scopeWidth - categoryWidth - mobWidth};
        g.fill(cx0, 30, width - 4, height - 4, 0xAA11151B);
        int top = rulesTableTop();
        int bottom = rulesTableBottom();
        g.fill(x0, top, x1, bottom, 0xFF1B1F26);
        int headerBottom = top + 18;
        g.fill(x0, top, x1, headerBottom, 0xFF26313D);
        String[] headers = {"Scope", "Category", "Mob", "Rule"};
        for (int i = 0; i < headers.length; i++) {
            g.enableScissor(starts[i], top, starts[i] + widths[i], headerBottom);
            g.drawString(font, clip(headers[i], widths[i] - 6), starts[i] + 3, top + 5, 0xFFCCCCCC);
            g.disableScissor();
        }
        int bodyTop = ruleTableBodyTop();
        int bodyBottom = ruleTableBodyBottom();
        if (rulesData == null) {
            g.drawCenteredString(font, "Loading rules...", (x0 + x1) / 2, (bodyTop + bodyBottom) / 2 - 4, WHITE);
        } else if (rulesData.isEmpty()) {
            g.drawCenteredString(font, "No rules saved", (x0 + x1) / 2, (bodyTop + bodyBottom) / 2 - 4, WHITE);
        } else {
            int visible = Math.max(0, (bodyBottom - bodyTop + 13) / 14);
            int first = ruleScroll / 14;
            for (int i = first; i < Math.min(rulesData.size(), first + visible + 1); i++) {
                int y = bodyTop + i * 14 - ruleScroll;
                if (y + 14 <= bodyTop || y >= bodyBottom) continue;
                boolean selected = i == selectedRuleIndex;
                boolean hover = mouseX >= x0 && mouseX < x1 && mouseY >= y && mouseY < y + 14;
                g.enableScissor(x0, bodyTop, x1, bodyBottom);
                if (selected) g.fill(x0, y, x1, y + 13, 0x66406080);
                else if (hover) g.fill(x0, y, x1, y + 13, 0x33FFFFFF);
                g.disableScissor();
                RulesPacket.RuleData rule = rulesData.get(i);
                String[] values = {rulesScope(rule.scope()), rule.category(), rulesMob(rule.mob()), rulesValue(rule)};
                for (int j = 0; j < values.length; j++) {
                    g.enableScissor(starts[j], Math.max(y, bodyTop), starts[j] + widths[j], Math.min(y + 14, bodyBottom));
                    g.drawString(font, clip(values[j], widths[j] - 6), starts[j] + 3, y + 3, selected ? WHITE : 0xFFBBBBBB);
                    g.disableScissor();
                }
            }
            int contentHeight = ruleListHeight();
            int track = bodyBottom - bodyTop;
            if (contentHeight > track) {
                int thumb = Math.max(10, track * track / contentHeight);
                int thumbY = bodyTop + (track - thumb) * ruleScroll / Math.max(1, contentHeight - track);
                g.fill(x1 - 5, bodyTop, x1 - 2, bodyBottom, 0xFF222222);
                g.fill(x1 - 5, thumbY, x1 - 2, thumbY + thumb, 0xFF888888);
            }
        }
        int footerY = bottom - 11;
        g.drawString(font, rulesData == null ? "Loading rules..." : rulesData.size() + " rules", cx0 + 6, footerY, GRAY);
    }

    private int ruleTableBodyTop() {
        return rulesTableTop() + 18;
    }

    private int ruleTableBodyBottom() {
        return rulesTableBottom() - 14;
    }

    private int ruleListHeight() {
        return rulesData == null ? 0 : rulesData.size() * 14;
    }

    private void renderAccess(GuiGraphics g) {
        int x0 = cx0 + 8;
        int x1 = width - 12;
        g.drawString(font, accessData == null ? "Loading..." : accessData.canManage ? "You can manage access" : accessData.canEdit ? "You can edit" : "No access", x0, 34, accessData == null ? GRAY : accessData.canEdit ? GREEN : RED);
        if (accessData == null) return;
        g.drawString(font, "Required permission level:", x0, 46, WHITE);
        g.drawCenteredString(font, String.valueOf(accessData.requiredLevel), cx0 + 8 + font.width("Required permission level:") + 8 + 29, 46, WHITE);
        g.drawString(font, "Editors", x0, 72, WHITE);
        int top = 82;
        int bottom = height - 64;
        g.enableScissor(x0, top, x1, bottom);
        for (int i = accessScroll / 20; i < accessData.editors.size(); i++) {
            int y = top + i * 20 - accessScroll;
            if (y >= bottom) break;
            if (y + 19 <= top) continue;
            AccessPacket.EditorData editor = accessData.editors.get(i);
            g.fill(x0, y, x1, y + 19, 0x33FFFFFF);
            g.drawString(font, clip(editor.name(), x1 - x0 - 190), x0 + 6, y + 3, WHITE);
            g.drawString(font, shortenedUuid(editor.uuid()), x0 + Math.max(110, (x1 - x0) / 2), y + 3, GRAY);
            g.fill(x1 - 30, y + 1, x1 - 6, y + 18, accessData.canManage ? 0xFF553333 : 0xFF333333);
            g.drawCenteredString(font, "X", x1 - 18, y + 5, accessData.canManage ? WHITE : GRAY);
        }
        g.disableScissor();
        int track = bottom - top;
        if (accessListHeight() > track && track > 0) {
            int thumb = Math.max(10, track * track / accessListHeight());
            int thumbY = top + (track - thumb) * accessScroll / Math.max(1, accessListHeight() - track);
            g.fill(x1 - 4, top, x1 - 2, bottom, 0xFF222222);
            g.fill(x1 - 4, thumbY, x1 - 2, thumbY + thumb, 0xFF888888);
        }
        if (!accessData.canManage) g.drawString(font, "Only permission level 4 or the console can change access", x0, height - 59, GRAY);
    }

    private static String shortenedUuid(String uuid) {
        return uuid.length() <= 18 ? uuid : uuid.substring(0, 8) + "..." + uuid.substring(uuid.length() - 8);
    }

    private int faqContentHeight(int wrapWidth) {
        int total = 0;
        for (String[] entry : FaqText.ENTRIES) total += font.split(Component.literal(entry[0]), wrapWidth).size() * 10 + font.split(Component.literal(entry[1]), wrapWidth).size() * 9 + 10;
        return total;
    }

    private void renderHelp(GuiGraphics g) {
        int x = cx0 + 8;
        int x1 = width - 16;
        int width = x1 - x;
        int top = 36;
        int bottom = height - 18;
        g.enableScissor(cx0, top, x1 - 8, bottom);
        int y = top - faqScroll;
        for (String[] entry : FaqText.ENTRIES) {
            for (FormattedCharSequence line : font.split(Component.literal(entry[0]), width - 12)) {
                g.drawString(font, line, x, y, AMBER);
                y += 10;
            }
            y += 2;
            for (FormattedCharSequence line : font.split(Component.literal(entry[1]), width - 12)) {
                g.drawString(font, line, x, y, GRAY);
                y += 9;
            }
            y += 8;
        }
        g.disableScissor();
        int contentHeight = faqContentHeight(width - 12);
        int track = bottom - top;
        if (contentHeight > track && track > 0) {
            int thumb = Math.max(12, track * track / contentHeight);
            int thumbY = top + (track - thumb) * faqScroll / Math.max(1, contentHeight - track);
            g.fill(x1 - 4, top, x1 - 2, bottom, 0xFF222222);
            g.fill(x1 - 4, thumbY, x1 - 2, thumbY + thumb, 0xFF888888);
        }
    }

    private static String rulesScope(String scope) {
        if (scope.equals("*")) return "all biomes";
        return biomeLabel(scope);
    }

    private static String rulesMob(String mob) {
        if (mob.equals("*")) return "all mobs";
        return mob.startsWith("@") ? "mod " + mob.substring(1) : mob;
    }

    private static String ruleSummary(String rule) {
        if (rule.isEmpty()) return "none (base weight)";
        String[] parts = rule.split("\\|", 4);
        return parts.length < 4 ? rule : parts[3] + " " + rulesScope(parts[0]);
    }

    private static String rulesValue(RulesPacket.RuleData rule) {
        if (!rule.multiplier()) return "=" + (long) rule.value();
        String value = String.format(Locale.ROOT, "%.3f", rule.value()).replaceAll("0+$", "").replaceAll("\\.$", "");
        return "x" + value;
    }

    private static void tip(AbstractWidget widget, String text) {
        if (widget != null) widget.setTooltip(Tooltip.create(Component.literal(text)));
    }

    private void addTooltips() {
        tip(viewButton, "Switch view: Weights, Mods, Rules, Access, Help.");
        tip(categoryButton, "Spawn category. ALL shows every category in groups. Weights only compete inside one category.");
        tip(modeButton, "Weight shows raw numbers. Percent shows each mob's share of its category pool.");
        tip(undoButton, "Undo the last unsaved edit (Ctrl+Z).");
        tip(redoButton, "Redo the edit you undid (Ctrl+Y).");
        tip(saveButton, "Send all unsaved edits to the server (Ctrl+S). Nothing changes in the game before this.");
        tip(discardButton, "Drop all unsaved edits.");
        tip(prevButton, "Previous page of biomes.");
        tip(nextButton, "Next page of biomes.");
        tip(resetBiomeButton, "Stage a reset of every changed mob in this biome. Click twice to confirm, then Save.");
        tip(sortFieldButton, "Sort the mob list by name or by weight.");
        tip(sortDirectionButton, "Switch between ascending and descending order.");
        tip(mobTabButton, "Edit the selected mob.");
        tip(batchTabButton, "Change a whole mod at once, or several selected mobs.");
        tip(slider, "Drag to change the weight. The edit is staged when you let go.");
        tip(box, "Type a weight (or a percent in Percent mode) and press Enter.");
        tip(resetButton, "Remove this biome's own rule for the selected mob.");
        tip(banHereButton, "Set this mob to weight 0 in this biome only.");
        tip(banAllButton, "Set this mob to weight 0 in every biome of its category. A rule for the mob in one biome still wins. Becomes Unban all after saving.");
        tip(modButton, "Choose the mod this factor applies to.");
        tip(scopeButton, "Apply the rule to this biome only, or to all biomes.");
        tip(previewButton, "Show the real result of this factor before anything is saved.");
        tip(applyRuleButton, "Save the rule on the server.");
        tip(removeRuleButton, "Preview deleting this mod's rule, then press Apply to confirm.");
        tip(selectModButton, "Select every mob of this mod in this biome.");
        tip(clearSelectionButton, "Clear the selection.");
        tip(applySelectedButton, "Multiply the selected mobs' weights by the factor. Staged until you press Save.");
        tip(targetBox, "The share of the pool you want for the selected mod, in percent. Press Enter to preview.");
        tip(factorBox, "Multiplier for the base weights. 0.5 halves them.");
        tip(deleteRuleButton, "Delete the selected rule. Click twice to confirm.");
        tip(refreshRulesButton, "Reload the rule list from the server.");
        tip(openConfigButton, "Open the config folder (singleplayer only).");
        tip(detailsButton, "Edit or delete the selected rule.");
        tip(levelDownButton, "Lower the permission level needed to edit.");
        tip(levelUpButton, "Raise the permission level needed to edit.");
        tip(addEditorButton, "Let this player edit without being an operator.");
    }

    private String clip(String text, int maxWidth) {
        if (maxWidth <= 0) return "";
        if (font.width(text) <= maxWidth) return text;
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width("..."))) + "...";
    }

    private static String namespace(String mob) {
        ResourceLocation id = ResourceLocation.tryParse(mob);
        return id == null ? mob : id.getNamespace();
    }

    private static String biomeLabel(String id) {
        return id.startsWith("minecraft:") ? id.substring(10) : id;
    }

    private static String pct(int value, int total) {
        return String.format(Locale.ROOT, "%.1f", total <= 0 ? 0.0 : value * 100.0 / total);
    }

    private static int modColor(String namespace) {
        return 0xFF000000 | Mth.hsvToRgb((namespace.hashCode() & 0x7fffffff) % 360 / 360.0f, 0.62f, 0.92f);
    }

    private class WeightSlider extends AbstractSliderButton {
        WeightSlider(int x, int y, int width, int height) {
            super(x, y, width, height, Component.empty(), 0.0);
        }

        void setState(double newValue) {
            value = Mth.clamp(newValue, 0.0, 1.0);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.empty());
        }

        @Override
        protected void applyValue() {
            onSlider(value);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            dragStart = snapshot();
            super.onClick(mouseX, mouseY);
        }

        @Override
        public void onRelease(double mouseX, double mouseY) {
            super.onRelease(mouseX, mouseY);
            if (dragStart != null) {
                commit(dragStart);
                dragStart = null;
            }
        }
    }
}
