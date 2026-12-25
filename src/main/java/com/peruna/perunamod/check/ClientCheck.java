package com.peruna.perunamod.check;

import com.peruna.perunamod.Peruna;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStreamReader;
import java.io.BufferedReader;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Scratch only: plays check/shots.txt in a flat world and saves pictures. */
@EventBusSubscriber(modid = Peruna.MODID, value = Dist.CLIENT)
final class ClientCheck {
    private static List<String> lines;
    private static int at, wait = 100;
    private static boolean started;

    private static String[] found = {"0", "0"};

    @SubscribeEvent
    static void chat(net.neoforged.neoforge.client.event.ClientChatReceivedEvent event) {
        var m = java.util.regex.Pattern.compile("\\[(-?\\d+), [^,]+, (-?\\d+)\\]").matcher(event.getMessage().getString());
        Peruna.LOGGER.info("CHECK chat: {}", event.getMessage().getString());
        if (m.find()) found = new String[] {m.group(1), m.group(2)};
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) throws Exception {
        var mc = Minecraft.getInstance();
        if (!started && mc.screen instanceof TitleScreen) {
            started = true;
            Peruna.LOGGER.info("CHECK title screen reached");
            var rules = new GameRules(WorldDataConfiguration.DEFAULT.enabledFeatures());
            var settings = new LevelSettings("check", GameType.CREATIVE, false, Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("check", settings, new WorldOptions(5, true, false), WorldPresets::createNormalWorldDimensions, mc.screen);
        }
        if (mc.player == null || mc.level == null) return;
        if (wait-- > 0) return;
        wait = 0;
        if (lines == null) try (var in = new BufferedReader(new InputStreamReader(ClientCheck.class.getResourceAsStream("/shots.txt")))) { lines = in.lines().filter(l -> !l.isBlank()).toList(); }
        if (at >= lines.size()) { Peruna.LOGGER.info("CHECK done"); mc.stop(); return; }
        String[] line = lines.get(at++).split(" ", 2);
        switch (line[0]) {
            case "wait" -> wait = Integer.parseInt(line[1]);
            case "hide" -> mc.options.hideGui = line[1].equals("on");
            case "camera" -> mc.options.setCameraType(CameraType.valueOf(line[1]));
            case "close" -> mc.setScreen(null);
            case "use" -> { mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND); wait = 2; }
            case "click" -> { if (mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit) mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, hit); else if (mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit) mc.gameMode.interact(mc.player, hit.getEntity(), net.minecraft.world.InteractionHand.MAIN_HAND); Peruna.LOGGER.info("CHECK clicked {}", mc.hitResult.getType()); wait = 2; }
            case "look" -> { var v = line[1].split(" "); mc.player.setYRot(Float.parseFloat(v[0])); mc.player.setXRot(Float.parseFloat(v[1])); wait = 2; }
            case "talk" -> { for (var e : mc.level.entitiesForRendering()) if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString().equals(line[1]) && e.distanceTo(mc.player) < 6) { mc.gameMode.interact(mc.player, e, net.minecraft.world.InteractionHand.MAIN_HAND); break; } wait = 10; }
            case "slot" -> { mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, Integer.parseInt(line[1]), 0, net.minecraft.world.inventory.ClickType.PICKUP, mc.player); wait = 10; }
            case "fly" -> { mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); mc.player.setDeltaMovement(0, 0, 0); }
            case "near" -> { mc.player.connection.sendCommand("tp @s " + found[0] + " " + line[1] + " " + found[1]); wait = 5; }
            case "seek" -> { // seek block dx dy dz: stand there, seen from the block
                var v = line[1].split(" "); int fx = Integer.parseInt(found[0]), fz = Integer.parseInt(found[1]); boolean ok = false;
                for (var p : net.minecraft.core.BlockPos.betweenClosed(fx - 40, -60, fz - 40, fx + 40, 250, fz + 40)) if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(p).getBlock()).toString().equals(v[0])) {
                    mc.player.connection.sendCommand("tp @s " + (p.getX() + Double.parseDouble(v[1])) + " " + (p.getY() + Double.parseDouble(v[2])) + " " + (p.getZ() + Double.parseDouble(v[3])) + " facing " + p.getX() + " " + (p.getY() + 1) + " " + p.getZ());
                    Peruna.LOGGER.info("CHECK {} is at {}", v[0], p); ok = true; break; }
                if (!ok) Peruna.LOGGER.info("CHECK no {} near {} {}", v[0], fx, fz);
                wait = 60; }
            case "goto" -> { var v = line[1].split(" "); mc.player.connection.sendCommand("execute positioned " + (Integer.parseInt(found[0]) + Integer.parseInt(v[0])) + " 0 " + (Integer.parseInt(found[1]) + Integer.parseInt(v[2])) + " positioned over motion_blocking_no_leaves run tp @s ~ ~" + v[1] + " ~"); wait = 5; }
            case "jump" -> mc.options.keyJump.setDown(line[1].equals("on"));
            case "forward" -> mc.options.keyUp.setDown(line[1].equals("on"));
            case "log" -> Peruna.LOGGER.info("CHECK {} at {} vehicle {} speed {} screen {}", line[1], mc.player.position(), mc.player.getVehicle(), mc.player.getVehicle() == null ? 0 : mc.player.getVehicle().getDeltaMovement().horizontalDistance(), mc.screen);
            case "shot" -> {
                String name = line[1];
                Screenshot.takeScreenshot(mc.getMainRenderTarget(), image -> {
                    try (image) {
                        var out = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
                        for (int x = 0; x < out.getWidth(); x++) for (int y = 0; y < out.getHeight(); y++) out.setRGB(x, y, image.getPixel(x, y) & 0xFFFFFF);
                        new File("shots").mkdirs();
                        ImageIO.write(out, "jpg", new File("shots/" + name + ".jpg"));
                        Peruna.LOGGER.info("CHECK shot {}", name);
                    } catch (Exception e) { Peruna.LOGGER.error("CHECK shot failed", e); }
                });
                wait = 5;
            }
            default -> mc.player.connection.sendCommand(String.join(" ", line));
        }
    }
}
