package com.blockreplace.client;

import com.blockreplace.BridgeProcess;
import com.blockreplace.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    private TextFieldWidget nameField;
    private ButtonWidget connectBtn;

    public MenuScreen() { super(Text.literal("Block Replace")); }

    @Override
    protected void init() {
        int cx = width / 2;
        int y = height / 2 - 85;

        nameField = new TextFieldWidget(textRenderer, cx - 100, y + 28, 200, 20, Text.literal("TikTok username"));
        nameField.setMaxLength(40);
        nameField.setPlaceholder(Text.literal("TikTok username (no @)"));
        nameField.setText(Config.username);
        addDrawableChild(nameField);

        connectBtn = ButtonWidget.builder(Text.literal("Connect to TikTok"), b -> toggle())
            .dimensions(cx - 100, y + 54, 200, 20).build();
        addDrawableChild(connectBtn);

        addDrawableChild(ButtonWidget.builder(Text.literal("Pause"), b -> cmd("blockreplace pause"))
            .dimensions(cx - 100, y + 108, 64, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Resume"), b -> cmd("blockreplace resume"))
            .dimensions(cx - 32, y + 108, 64, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Pick now"), b -> cmd("blockreplace now"))
            .dimensions(cx + 36, y + 108, 64, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Test Rose"), b -> cmd("blockreplace gift rose"))
            .dimensions(cx - 100, y + 134, 64, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Test Heart"), b -> cmd("blockreplace gift hand heart"))
            .dimensions(cx - 32, y + 134, 64, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Test Galaxy"), b -> cmd("blockreplace gift galaxy"))
            .dimensions(cx + 36, y + 134, 64, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
            .dimensions(cx - 100, y + 164, 200, 20).build());
    }

    private void toggle() {
        if (BridgeProcess.isActive()) {
            BridgeProcess.stop();
            Config.autoConnect = false;
            Config.save();
            return;
        }
        String n = nameField.getText().trim().replace("@", "");
        if (n.isEmpty()) { BridgeProcess.status = "Type your TikTok username first."; return; }
        Config.username = n;
        Config.autoConnect = true;
        Config.save();
        BridgeProcess.start(n);
    }

    private void cmd(String c) {
        if (client != null && client.player != null) client.player.networkHandler.sendChatCommand(c);
    }

    @Override
    public void tick() {
        connectBtn.setMessage(Text.literal(BridgeProcess.isActive() ? "Disconnect" : "Connect to TikTok"));
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int cx = width / 2, y = height / 2 - 85;
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Block Replace"), cx, y + 6, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Your TikTok username (you must be LIVE)"), cx, y + 17, 0xFFAAAAAA);

        int color = BridgeProcess.status.startsWith("Connected") ? 0xFF55FF55
                  : (BridgeProcess.status.contains("fail") || BridgeProcess.status.contains("not found")
                     || BridgeProcess.status.startsWith("Error")) ? 0xFFFF5555 : 0xFFFFFF55;
        String st = BridgeProcess.status;
        if (textRenderer.getWidth(st) > width - 20) st = textRenderer.trimToWidth(st, width - 30) + "...";
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(st), cx, y + 80, color);
        ctx.drawCenteredTextWithShadow(textRenderer,
            Text.literal("Chat messages received: " + BridgeProcess.chatCount), cx, y + 92, 0xFFFFFFFF);
        String last = BridgeProcess.lastChat;
        if (!last.isEmpty()) {
            if (textRenderer.getWidth(last) > 260) last = textRenderer.trimToWidth(last, 250) + "...";
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Last: " + last), cx, y + 190, 0xFFAAAAAA);
        }
    }
}
