package com.github.shinjoy991.mob_spawn_editor.client.screen;

import com.github.shinjoy991.mob_spawn_editor.network.DeleteRulePacket;
import com.github.shinjoy991.mob_spawn_editor.network.MswNetwork;
import com.github.shinjoy991.mob_spawn_editor.network.RulesPacket;
import com.github.shinjoy991.mob_spawn_editor.network.SetRulePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;
import java.util.Locale;

public class RuleDetailScreen extends Screen {
    private static final int PANEL_W = 290;
    private static final int PANEL_H = 184;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFF999999;
    private static final int RED = 0xFFFF5555;
    private static final int AMBER = 0xFFFFCC55;
    private final MswScreen parent;
    private final RulesPacket.RuleData rule;
    private final String scopeText;
    private final String categoryText;
    private final String mobText;
    private final List<String> reach;
    private boolean multiplier;
    private String valueText;
    private String error = "";
    private long deleteConfirmUntil;
    private int left;
    private int top;
    private Button typeButton;
    private Button deleteButton;
    private EditBox valueBox;

    public RuleDetailScreen(MswScreen parent, RulesPacket.RuleData rule, String scopeText, String categoryText, String mobText, List<String> reach) {
        super(Component.literal("Rule details"));
        this.parent = parent;
        this.rule = rule;
        this.scopeText = scopeText;
        this.categoryText = categoryText;
        this.mobText = mobText;
        this.reach = reach;
        this.multiplier = rule.multiplier();
        this.valueText = format(rule.multiplier(), rule.value());
    }

    public MswScreen parentScreen() {
        return parent;
    }

    private static String format(boolean multiplier, double value) {
        if (!multiplier) return Long.toString((long) value);
        return String.format(Locale.ROOT, "%.3f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private Component typeLabel() {
        return Component.literal(multiplier ? "Type: Multiplier" : "Type: Weight");
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        typeButton = addRenderableWidget(Button.builder(typeLabel(), button -> toggleType()).bounds(left + 12, top + 104, 120, 18).build());
        valueBox = addRenderableWidget(new EditBox(font, left + 140, top + 104, 90, 18, Component.empty()));
        valueBox.setMaxLength(9);
        valueBox.setFilter(value -> value.matches(multiplier ? "[0-9]*(\\.[0-9]{0,3})?" : "[0-9]*"));
        valueBox.setValue(valueText);
        valueBox.setResponder(value -> valueText = value);
        addRenderableWidget(Button.builder(Component.literal("Save"), button -> save()).bounds(left + 12, top + PANEL_H - 28, 70, 18).tooltip(Tooltip.create(Component.literal("Apply the new type and value."))).build());
        deleteButton = addRenderableWidget(Button.builder(Component.literal("Delete"), button -> delete()).bounds(left + 88, top + PANEL_H - 28, 70, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> onClose()).bounds(left + PANEL_W - 82, top + PANEL_H - 28, 70, 18).tooltip(Tooltip.create(Component.literal("Close without changes."))).build());
        setInitialFocus(valueBox);
        typeButton.setTooltip(Tooltip.create(Component.literal("Multiplier scales the base weight. Weight sets an exact number.")));
        deleteButton.setTooltip(Tooltip.create(Component.literal("Delete this rule. Click twice to confirm.")));
    }

    private void toggleType() {
        multiplier = !multiplier;
        valueText = multiplier ? "1" : "100";
        valueBox.setValue(valueText);
        typeButton.setMessage(typeLabel());
        error = "";
    }

    private void save() {
        double value;
        try {
            value = Double.parseDouble(valueBox.getValue());
        } catch (NumberFormatException e) {
            error = "Enter a number";
            return;
        }
        if (value > (multiplier ? 1000.0 : 1_000_000.0)) {
            error = multiplier ? "A multiplier is at most 1000" : "A weight is at most 1000000";
            return;
        }
        MswNetwork.CHANNEL.sendToServer(new SetRulePacket(rule.scope(), rule.category(), rule.mob(), multiplier, multiplier ? value : Math.round(value)));
        parent.beginRuleChange("Saving rule...");
        Minecraft.getInstance().setScreen(parent);
    }

    private void delete() {
        long now = System.currentTimeMillis();
        if (deleteConfirmUntil == 0 || now >= deleteConfirmUntil) {
            deleteConfirmUntil = now + 4000;
            deleteButton.setMessage(Component.literal("Confirm?"));
            return;
        }
        MswNetwork.CHANNEL.sendToServer(new DeleteRulePacket(rule.scope(), rule.category(), rule.mob()));
        parent.beginRuleChange("Deleting rule...");
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void tick() {
        super.tick();
        if (deleteConfirmUntil != 0 && System.currentTimeMillis() >= deleteConfirmUntil) {
            deleteConfirmUntil = 0;
            deleteButton.setMessage(Component.literal("Delete"));
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == 257 || keyCode == 335) && valueBox != null && valueBox.isFocused()) {
            save();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        parent.render(g, -1, -1, partialTick);
        g.flush();
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 400.0F);
        g.fill(0, 0, width, height, 0xAA000000);
        g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xFF1B1F26);
        g.renderOutline(left, top, PANEL_W, PANEL_H, 0xFF55657A);
        int x = left + 12;
        int textWidth = PANEL_W - 24;
        g.drawString(font, "Rule details", x, top + 10, WHITE);
        g.drawString(font, clip("Scope: " + scopeText, textWidth), x, top + 28, WHITE);
        g.drawString(font, clip("Category: " + categoryText, textWidth), x, top + 40, WHITE);
        g.drawString(font, clip("Mob: " + mobText, textWidth), x, top + 52, WHITE);
        g.drawString(font, "Saved: " + (rule.multiplier() ? "multiplier x" : "weight =") + format(rule.multiplier(), rule.value()), x, top + 64, AMBER);
        g.drawString(font, "Edit", x, top + 92, GRAY);
        if (!error.isEmpty()) g.drawString(font, clip(error, textWidth - 40), x + 34, top + 92, RED);
        int y = top + 128;
        for (int i = 0; i < reach.size(); i++) {
            for (FormattedCharSequence line : font.split(Component.literal(reach.get(i)), textWidth)) {
                if (y > top + PANEL_H - 40) break;
                g.drawString(font, line, x, y, i == 0 ? 0xFFBBBBBB : GRAY);
                y += 10;
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
        g.pose().popPose();
    }

    private String clip(String text, int maxWidth) {
        if (maxWidth <= 0) return "";
        if (font.width(text) <= maxWidth) return text;
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width("..."))) + "...";
    }
}
