package dev.nexus.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Entity;
import org.lwjgl.glfw.GLFW;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

public final class ClientModules {
    private static boolean fullBright, zoom, autoSprint, fpsHud, coordinatesHud;
    private static boolean arrayListHud = true, chinaHat, aspectRatio, crosshair, freeLook, freeCam;
    private static boolean blockOverlay, blockEsp, hitColor;
    private static boolean tabAnimation = true, chatAnimation = true, hotbarAnimation = true;
    private static boolean hitBubble, itemPhysic, jumpCircles, hitParticles, targetEsp, worldParticles, killEffect;
    private static boolean noRender, noRenderFire = true, noRenderWeather = true, noRenderParticles = true;
    private static boolean fpsBoost, targetHud, hitBox, customSky;
    private static int killEffectStyle;
    private static final String[] KILL_EFFECT_STYLES = {"SHOCKWAVE", "SOUL_RISE", "BURST", "FIREWORK"};
    private static int brightness = 16, zoomFov = 30;
    private static boolean omniSprint, fpsHudRight, coordinatesHudRight;
    private static int themeIndex, aspectRatioIndex, crosshairStyle;
    private static int blockOverlayOpacity = 72, blockEspRadius = 16;
    private static int chinaHatSize = 100;
    private static int particleLimit = 300;
    private static int arrayListMaxEntries = 18;
    private static int targetEspMode, customSkyStyle;
    private static final String[] CUSTOM_SKY_STYLES = {"NEBULA", "OCEAN", "SUNSET", "MINT"};
    private static final String[] TARGET_ESP_MODES = {
            "GHOSTS", "CIRCLE", "SQUARE", "ORBIT", "RINGS", "RIBBONS", "SCANNER"
    };
    private static int hitEntityId = -1;
    private static long hitColorUntilNanos;
    private static float freeLookYaw, freeLookPitch;
    private static CameraType savedFreeLookCameraType = CameraType.FIRST_PERSON;
    private static boolean freeLookPerspectiveSaved;
    private static float freeCamYaw, freeCamPitch;
    private static double freeCamX, freeCamY, freeCamZ;
    private static CameraType savedFreeCamCameraType = CameraType.FIRST_PERSON;
    private static boolean freeCamPerspectiveSaved;
    private static final double[] ASPECT_RATIOS = {16.0 / 9.0, 4.0 / 3.0, 5.0 / 4.0, 21.0 / 9.0};
    private static final String[] ASPECT_RATIO_NAMES = {"16:9", "4:3", "5:4", "21:9"};
    private static final String[] CROSSHAIR_STYLE_NAMES = {"PLUS", "DOT", "CIRCLE"};
    private static final int[] THEME_START_COLORS = {
            0xFF80B9FF, 0xFF29C58B, 0xFFEA66AC, 0xFF8268D7,
            0xFF7959D7, 0xFF16B99A, 0xFF5BAEEA
    };
    private static final int[] THEME_END_COLORS = {
            0xFF7251E8, 0xFF0C9B72, 0xFF55C3DC, 0xFFF0AFCB,
            0xFFEAA2C6, 0xFF45E86B, 0xFFBD46EA
    };
    private static int savedFov = 70;
    private static boolean zoomApplied;
    private static final String[] MODULE_NAMES = {
            "FullBright", "Zoom", "AutoSprint", "FPS", "Coordinates", "ArrayList",
            "ChinaHat", "AspectRatio", "Crosshair", "FreeLook", "FreeCam",
            "BlockOverlay", "BlockESP", "HitColor", "TabAnimation", "ChatAnimation", "HotbarAnimation",
            "HitBubble", "ItemPhysic", "JumpCircles", "HitParticles", "TargetESP", "WorldParticles", "KillEffect", "NoRender", "FPSBoost", "TargetHUD", "HitBox", "CustomSky"
    };
    private static final Map<String, Integer> BINDS = new HashMap<>();
    private static final Set<Integer> HELD_BINDS = new HashSet<>();
    private static final String[] HUD_POSITION_NAMES = {"FPS", "Coordinates", "ArrayList", "TargetHUD"};
    private static final Map<String, Float> HUD_POS_X = new HashMap<>();
    private static final Map<String, Float> HUD_POS_Y = new HashMap<>();
    private static final Map<String, Float> HUD_SCALE = new HashMap<>();
    private static float leftHandOffsetX, leftHandOffsetY, leftHandOffsetZ;
    private static float rightHandOffsetX, rightHandOffsetY, rightHandOffsetZ;
    private static final Path CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("nexus-client.properties");

    static { for (String name : MODULE_NAMES) BINDS.put(name, 0); }
    private ClientModules() {}

    public static void load(Minecraft client) {
        Properties p = new Properties();
        if (Files.exists(CONFIG_FILE)) {
            try (InputStream input = Files.newInputStream(CONFIG_FILE)) { p.load(input); }
            catch (IOException ignored) { }
        }
        fullBright = Boolean.parseBoolean(p.getProperty("fullBright", "false"));
        zoom = Boolean.parseBoolean(p.getProperty("zoom", "false"));
        autoSprint = Boolean.parseBoolean(p.getProperty("autoSprint", "false"));
        fpsHud = Boolean.parseBoolean(p.getProperty("fpsHud", "false"));
        coordinatesHud = Boolean.parseBoolean(p.getProperty("coordinatesHud", "false"));
        arrayListHud = Boolean.parseBoolean(p.getProperty("arrayListHud", "true"));
        chinaHat = Boolean.parseBoolean(p.getProperty("chinaHat", "false"));
        aspectRatio = Boolean.parseBoolean(p.getProperty("aspectRatio", "false"));
        crosshair = Boolean.parseBoolean(p.getProperty("crosshair", "false"));
        blockOverlay = Boolean.parseBoolean(p.getProperty("blockOverlay", "false"));
        blockEsp = Boolean.parseBoolean(p.getProperty("blockEsp", "false"));
        blockEspRadius = clamp(parseInt(p.getProperty("blockEspRadius"), 16), 8, 32);
        hitColor = Boolean.parseBoolean(p.getProperty("hitColor", "false"));
        tabAnimation = Boolean.parseBoolean(p.getProperty("tabAnimation", "true"));
        chatAnimation = Boolean.parseBoolean(p.getProperty("chatAnimation", "true"));
        hotbarAnimation = Boolean.parseBoolean(p.getProperty("hotbarAnimation", "true"));
        blockOverlayOpacity = clamp(parseInt(p.getProperty("blockOverlayOpacity"), 72), 24, 150);
        chinaHatSize = clamp(parseInt(p.getProperty("chinaHatSize"), 100), 60, 160);
        particleLimit = clamp(parseInt(p.getProperty("particleLimit"), 300), 80, 800);
        arrayListMaxEntries = clamp(parseInt(p.getProperty("arrayListMaxEntries"), 18), 1, 18);
        targetEspMode = clamp(parseInt(p.getProperty("targetEspMode"), 0), 0, TARGET_ESP_MODES.length - 1);
        hitBubble = Boolean.parseBoolean(p.getProperty("hitBubble", "false"));
        itemPhysic = Boolean.parseBoolean(p.getProperty("itemPhysic", "false"));
        jumpCircles = Boolean.parseBoolean(p.getProperty("jumpCircles", "false"));
        hitParticles = Boolean.parseBoolean(p.getProperty("hitParticles", "false"));
        targetEsp = Boolean.parseBoolean(p.getProperty("targetEsp", "false"));
        worldParticles = Boolean.parseBoolean(p.getProperty("worldParticles", "false"));
        killEffect = Boolean.parseBoolean(p.getProperty("killEffect", "false"));
        noRender = Boolean.parseBoolean(p.getProperty("noRender", "false"));
        fpsBoost = Boolean.parseBoolean(p.getProperty("fpsBoost", "false"));
        targetHud = Boolean.parseBoolean(p.getProperty("targetHud", "false"));
        hitBox = Boolean.parseBoolean(p.getProperty("hitBox", "false"));
        customSky = Boolean.parseBoolean(p.getProperty("customSky", "false"));
        customSkyStyle = clamp(parseInt(p.getProperty("customSkyStyle"), 0), 0, CUSTOM_SKY_STYLES.length - 1);
        if (fpsBoost) FpsBoostOptimizer.load(p, client);
        noRenderFire = Boolean.parseBoolean(p.getProperty("noRenderFire", "true"));
        noRenderWeather = Boolean.parseBoolean(p.getProperty("noRenderWeather", "true"));
        noRenderParticles = Boolean.parseBoolean(p.getProperty("noRenderParticles", "true"));
        killEffectStyle = clamp(parseInt(p.getProperty("killEffectStyle"), 0), 0, KILL_EFFECT_STYLES.length - 1);
        brightness = clamp(parseInt(p.getProperty("brightness"), 16), 1, 16);
        zoomFov = clamp(parseInt(p.getProperty("zoomFov"), 30), 10, 70);
        omniSprint = Boolean.parseBoolean(p.getProperty("omniSprint", "false"));
        fpsHudRight = Boolean.parseBoolean(p.getProperty("fpsHudRight", "false"));
        coordinatesHudRight = Boolean.parseBoolean(p.getProperty("coordinatesHudRight", "false"));
        themeIndex = clamp(parseInt(p.getProperty("themeIndex"), 0), 0, 6);
        aspectRatioIndex = clamp(parseInt(p.getProperty("aspectRatioIndex"), 0), 0, 3);
        crosshairStyle = clamp(parseInt(p.getProperty("crosshairStyle"), 0), 0, 2);
        HUD_POS_X.clear();
        HUD_POS_Y.clear();
        HUD_SCALE.clear();
        for (String name : HUD_POSITION_NAMES) {
            String x = p.getProperty("hud." + name + ".x");
            String y = p.getProperty("hud." + name + ".y");
            String scale = p.getProperty("hud." + name + ".scale");
            if (x != null) HUD_POS_X.put(name, clamp(parseFloat(x, 0.0F), 0.0F, 1.0F));
            if (y != null) HUD_POS_Y.put(name, clamp(parseFloat(y, 0.0F), 0.0F, 1.0F));
            if (scale != null) HUD_SCALE.put(name, clamp(parseFloat(scale, 1.0F), 0.5F, 2.5F));
        }
        // Migrate the former shared hand offsets into both hands when per-hand values are absent.
        float legacyHandX = parseFloat(p.getProperty("hand.offset.x"), 0.0F);
        float legacyHandY = parseFloat(p.getProperty("hand.offset.y"), 0.0F);
        float legacyHandZ = parseFloat(p.getProperty("hand.offset.z"), 0.0F);
        leftHandOffsetX = clamp(parseFloat(p.getProperty("hand.left.x"), legacyHandX), -0.8F, 0.8F);
        leftHandOffsetY = clamp(parseFloat(p.getProperty("hand.left.y"), legacyHandY), -0.8F, 0.8F);
        leftHandOffsetZ = clamp(parseFloat(p.getProperty("hand.left.z"), legacyHandZ), -3.0F, 0.8F);
        rightHandOffsetX = clamp(parseFloat(p.getProperty("hand.right.x"), legacyHandX), -0.8F, 0.8F);
        rightHandOffsetY = clamp(parseFloat(p.getProperty("hand.right.y"), legacyHandY), -0.8F, 0.8F);
        rightHandOffsetZ = clamp(parseFloat(p.getProperty("hand.right.z"), legacyHandZ), -3.0F, 0.8F);
        freeLook = false;
        freeLookPerspectiveSaved = false;
        freeCam = false;
        freeCamPerspectiveSaved = false;
        for (String name : MODULE_NAMES) BINDS.put(name, Math.max(0, parseInt(p.getProperty("bind." + name), 0)));
        if (zoom) savedFov = client.options.fov().get();
    }

    private static int parseInt(String value, int fallback) {
        try { return Integer.parseInt(value); } catch (NumberFormatException ignored) { return fallback; }
    }
    private static float parseFloat(String value, float fallback) {
        if (value == null || value.isBlank()) return fallback;
        try {
            float parsed = Float.parseFloat(value);
            return Float.isFinite(parsed) ? parsed : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
    private static float clamp(float value, float min, float max) { return Math.max(min, Math.min(max, value)); }

    private static void save() {
        Properties p = new Properties();
        p.setProperty("fullBright", Boolean.toString(fullBright));
        p.setProperty("zoom", Boolean.toString(zoom));
        p.setProperty("autoSprint", Boolean.toString(autoSprint));
        p.setProperty("fpsHud", Boolean.toString(fpsHud));
        p.setProperty("coordinatesHud", Boolean.toString(coordinatesHud));
        p.setProperty("arrayListHud", Boolean.toString(arrayListHud));
        p.setProperty("chinaHat", Boolean.toString(chinaHat));
        p.setProperty("aspectRatio", Boolean.toString(aspectRatio));
        p.setProperty("crosshair", Boolean.toString(crosshair));
        p.setProperty("blockOverlay", Boolean.toString(blockOverlay));
        p.setProperty("blockEsp", Boolean.toString(blockEsp));
        p.setProperty("blockEspRadius", Integer.toString(blockEspRadius));
        p.setProperty("hitColor", Boolean.toString(hitColor));
        p.setProperty("tabAnimation", Boolean.toString(tabAnimation));
        p.setProperty("chatAnimation", Boolean.toString(chatAnimation));
        p.setProperty("hotbarAnimation", Boolean.toString(hotbarAnimation));
        p.setProperty("blockOverlayOpacity", Integer.toString(blockOverlayOpacity));
        p.setProperty("chinaHatSize", Integer.toString(chinaHatSize));
        p.setProperty("particleLimit", Integer.toString(particleLimit));
        p.setProperty("arrayListMaxEntries", Integer.toString(arrayListMaxEntries));
        p.setProperty("targetEspMode", Integer.toString(targetEspMode));
        p.setProperty("hitBubble", Boolean.toString(hitBubble));
        p.setProperty("itemPhysic", Boolean.toString(itemPhysic));
        p.setProperty("jumpCircles", Boolean.toString(jumpCircles));
        p.setProperty("hitParticles", Boolean.toString(hitParticles));
        p.setProperty("targetEsp", Boolean.toString(targetEsp));
        p.setProperty("worldParticles", Boolean.toString(worldParticles));
        p.setProperty("killEffect", Boolean.toString(killEffect));
        p.setProperty("noRender", Boolean.toString(noRender));
        p.setProperty("fpsBoost", Boolean.toString(fpsBoost));
        p.setProperty("targetHud", Boolean.toString(targetHud));
        p.setProperty("hitBox", Boolean.toString(hitBox));
        p.setProperty("customSky", Boolean.toString(customSky));
        p.setProperty("customSkyStyle", Integer.toString(customSkyStyle));
        p.setProperty("targetHud.configured", "true");
        FpsBoostOptimizer.writeTo(p);
        p.setProperty("noRenderFire", Boolean.toString(noRenderFire));
        p.setProperty("noRenderWeather", Boolean.toString(noRenderWeather));
        p.setProperty("noRenderParticles", Boolean.toString(noRenderParticles));
        p.setProperty("killEffectStyle", Integer.toString(killEffectStyle));
        p.setProperty("brightness", Integer.toString(brightness));
        p.setProperty("zoomFov", Integer.toString(zoomFov));
        p.setProperty("omniSprint", Boolean.toString(omniSprint));
        p.setProperty("fpsHudRight", Boolean.toString(fpsHudRight));
        p.setProperty("coordinatesHudRight", Boolean.toString(coordinatesHudRight));
        p.setProperty("themeIndex", Integer.toString(themeIndex));
        p.setProperty("aspectRatioIndex", Integer.toString(aspectRatioIndex));
        p.setProperty("crosshairStyle", Integer.toString(crosshairStyle));
        for (String name : HUD_POSITION_NAMES) {
            if (HUD_POS_X.containsKey(name)) p.setProperty("hud." + name + ".x", Float.toString(HUD_POS_X.get(name)));
            if (HUD_POS_Y.containsKey(name)) p.setProperty("hud." + name + ".y", Float.toString(HUD_POS_Y.get(name)));
            p.setProperty("hud." + name + ".scale", Float.toString(getHudScale(name)));
        }
        p.setProperty("hand.left.x", Float.toString(leftHandOffsetX));
        p.setProperty("hand.left.y", Float.toString(leftHandOffsetY));
        p.setProperty("hand.left.z", Float.toString(leftHandOffsetZ));
        p.setProperty("hand.right.x", Float.toString(rightHandOffsetX));
        p.setProperty("hand.right.y", Float.toString(rightHandOffsetY));
        p.setProperty("hand.right.z", Float.toString(rightHandOffsetZ));
        for (String name : MODULE_NAMES) p.setProperty("bind." + name, Integer.toString(getBind(name)));
        try {
            Files.createDirectories(CONFIG_FILE.getParent());
            try (OutputStream output = Files.newOutputStream(CONFIG_FILE)) { p.store(output, "NEXUS Client settings"); }
        } catch (IOException ignored) { }
    }

    public static int getHudX(String name, int maxX, int defaultX) {
        maxX = Math.max(0, maxX);
        Float normalized = HUD_POS_X.get(name);
        return normalized == null ? Math.max(0, Math.min(maxX, defaultX))
                : Math.max(0, Math.min(maxX, Math.round(normalized * maxX)));
    }

    public static int getHudY(String name, int maxY, int defaultY) {
        maxY = Math.max(0, maxY);
        Float normalized = HUD_POS_Y.get(name);
        return normalized == null ? Math.max(0, Math.min(maxY, defaultY))
                : Math.max(0, Math.min(maxY, Math.round(normalized * maxY)));
    }

    public static void setHudPosition(String name, int x, int y, int maxX, int maxY) {
        if (!"FPS".equals(name) && !"Coordinates".equals(name) && !"ArrayList".equals(name) && !"TargetHUD".equals(name)) return;
        HUD_POS_X.put(name, maxX <= 0 ? 0.0F : clamp(x / (float)maxX, 0.0F, 1.0F));
        HUD_POS_Y.put(name, maxY <= 0 ? 0.0F : clamp(y / (float)maxY, 0.0F, 1.0F));
    }

    public static float getHudScale(String name) {
        return clamp(HUD_SCALE.getOrDefault(name, 1.0F), 0.5F, 2.5F);
    }

    public static void adjustHudScale(String name, double scrollY) {
        if (!"FPS".equals(name) && !"Coordinates".equals(name) && !"ArrayList".equals(name) && !"TargetHUD".equals(name)) return;
        if (scrollY == 0.0) return;
        int steps = Math.max(1, Math.min(5, (int)Math.ceil(Math.abs(scrollY))));
        float change = 0.1F * steps * (scrollY > 0.0 ? 1.0F : -1.0F);
        HUD_SCALE.put(name, clamp(getHudScale(name) + change, 0.5F, 2.5F));
        save();
    }

    public static float getHandOffsetX(HumanoidArm arm) {
        return arm == HumanoidArm.LEFT ? leftHandOffsetX : rightHandOffsetX;
    }
    public static float getHandOffsetY(HumanoidArm arm) {
        return arm == HumanoidArm.LEFT ? leftHandOffsetY : rightHandOffsetY;
    }
    public static float getHandOffsetZ(HumanoidArm arm) {
        return arm == HumanoidArm.LEFT ? leftHandOffsetZ : rightHandOffsetZ;
    }

    public static void setHandOffsets(HumanoidArm arm, float x, float y, float z) {
        if (arm == HumanoidArm.LEFT) {
            leftHandOffsetX = clamp(x, -0.8F, 0.8F);
            leftHandOffsetY = clamp(y, -0.8F, 0.8F);
            leftHandOffsetZ = clamp(z, -3.0F, 0.8F);
        } else {
            rightHandOffsetX = clamp(x, -0.8F, 0.8F);
            rightHandOffsetY = clamp(y, -0.8F, 0.8F);
            rightHandOffsetZ = clamp(z, -3.0F, 0.8F);
        }
    }

    public static void adjustHandDepth(HumanoidArm arm, double scrollY) {
        if (scrollY == 0.0) return;
        int steps = Math.max(1, Math.min(5, (int)Math.ceil(Math.abs(scrollY))));
        // In first-person coordinates, negative Z moves the hand farther from the camera.
        // Wheel up moves farther away; wheel down brings it closer.
        float z = getHandOffsetZ(arm) + (scrollY > 0.0 ? -0.12F : 0.12F) * steps;
        setHandOffsets(arm, getHandOffsetX(arm), getHandOffsetY(arm), z);
        save();
    }

    public static void saveLayout() {
        save();
    }

    public static boolean isEnabled(String name) {
        return switch (name) {
            case "FullBright" -> fullBright;
            case "Zoom" -> zoom;
            case "AutoSprint" -> autoSprint;
            case "FPS" -> fpsHud;
            case "Coordinates" -> coordinatesHud;
            case "ArrayList" -> arrayListHud;
            case "ChinaHat" -> chinaHat;
            case "AspectRatio" -> aspectRatio;
            case "Crosshair" -> crosshair;
            case "FreeLook" -> freeLook;
            case "FreeCam" -> freeCam;
            case "BlockOverlay" -> blockOverlay;
            case "BlockESP" -> blockEsp;
            case "HitColor" -> hitColor;
            case "TabAnimation" -> tabAnimation;
            case "ChatAnimation" -> chatAnimation;
            case "HotbarAnimation" -> hotbarAnimation;
            case "HitBubble" -> hitBubble;
            case "ItemPhysic" -> itemPhysic;
            case "JumpCircles" -> jumpCircles;
            case "HitParticles" -> hitParticles;
            case "TargetESP" -> targetEsp;
            case "WorldParticles" -> worldParticles;
            case "KillEffect" -> killEffect;
            case "NoRender" -> noRender;
            case "FPSBoost" -> fpsBoost;
            case "TargetHUD" -> targetHud;
            case "HitBox" -> hitBox;
            case "CustomSky" -> customSky;
            default -> false;
        };
    }

    public static void toggle(String name, Minecraft client) {
        switch (name) {
            case "FullBright" -> fullBright = !fullBright;
            case "Zoom" -> {
                zoom = !zoom;
                if (zoom && client.player != null) {
                    savedFov = client.options.fov().get();
                    zoomApplied = true;
                    client.options.fov().set(zoomFov);
                } else if (!zoom && zoomApplied) restoreFov(client);
            }
            case "AutoSprint" -> autoSprint = !autoSprint;
            case "FPS" -> fpsHud = !fpsHud;
            case "Coordinates" -> coordinatesHud = !coordinatesHud;
            case "ArrayList" -> arrayListHud = !arrayListHud;
            case "ChinaHat" -> chinaHat = !chinaHat;
            case "AspectRatio" -> aspectRatio = !aspectRatio;
            case "Crosshair" -> crosshair = !crosshair;
            case "FreeLook" -> {
                if (freeLook) {
                    disableFreeLook(client);
                } else if (client.player != null) {
                    if (freeCam) disableFreeCam(client);
                    freeLookYaw = client.player.getYRot();
                    freeLookPitch = client.player.getXRot();
                    savedFreeLookCameraType = client.options.getCameraType();
                    freeLookPerspectiveSaved = true;
                    client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    freeLook = true;
                }
            }
            case "FreeCam" -> {
                if (freeCam) disableFreeCam(client);
                else if (client.player != null) enableFreeCam(client);
            }
            case "BlockOverlay" -> blockOverlay = !blockOverlay;
            case "BlockESP" -> blockEsp = !blockEsp;
            case "HitColor" -> hitColor = !hitColor;
            case "TabAnimation" -> tabAnimation = !tabAnimation;
            case "ChatAnimation" -> chatAnimation = !chatAnimation;
            case "HotbarAnimation" -> hotbarAnimation = !hotbarAnimation;
            case "HitBubble" -> hitBubble = !hitBubble;
            case "ItemPhysic" -> itemPhysic = !itemPhysic;
            case "JumpCircles" -> jumpCircles = !jumpCircles;
            case "HitParticles" -> hitParticles = !hitParticles;
            case "TargetESP" -> targetEsp = !targetEsp;
            case "WorldParticles" -> worldParticles = !worldParticles;
            case "KillEffect" -> killEffect = !killEffect;
            case "NoRender" -> noRender = !noRender;
            case "FPSBoost" -> {
                if (fpsBoost) {
                    FpsBoostOptimizer.disable(client);
                    fpsBoost = false;
                } else {
                    FpsBoostOptimizer.enable(client);
                    fpsBoost = true;
                }
            }
            case "TargetHUD" -> targetHud = !targetHud;
            case "HitBox" -> hitBox = !hitBox;
            case "CustomSky" -> customSky = !customSky;
        }
        save();
    }

    public static int getBind(String name) { return BINDS.getOrDefault(name, 0); }
    public static String getBindName(String name) {
        int key = getBind(name);
        if (key == 0) return "NONE";
        String keyName = GLFW.glfwGetKeyName(key, 0);
        if (keyName != null && !keyName.isBlank()) return keyName.toUpperCase();
        return switch (key) {
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "L-SHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "R-SHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "L-CTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "R-CTRL";
            case GLFW.GLFW_KEY_LEFT_ALT -> "L-ALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "R-ALT";
            case GLFW.GLFW_KEY_F1 -> "F1"; case GLFW.GLFW_KEY_F2 -> "F2";
            case GLFW.GLFW_KEY_F3 -> "F3"; case GLFW.GLFW_KEY_F4 -> "F4";
            case GLFW.GLFW_KEY_F5 -> "F5"; case GLFW.GLFW_KEY_F6 -> "F6";
            case GLFW.GLFW_KEY_F7 -> "F7"; case GLFW.GLFW_KEY_F8 -> "F8";
            case GLFW.GLFW_KEY_F9 -> "F9"; case GLFW.GLFW_KEY_F10 -> "F10";
            case GLFW.GLFW_KEY_F11 -> "F11"; case GLFW.GLFW_KEY_F12 -> "F12";
            default -> "KEY " + key;
        };
    }
    public static void setBind(String name, int key) {
        if (!BINDS.containsKey(name)) return;
        int safeKey = key == GLFW.GLFW_KEY_RIGHT_SHIFT ? 0 : Math.max(0, key);
        for (String other : MODULE_NAMES) if (!other.equals(name) && getBind(other) == safeKey && safeKey != 0) BINDS.put(other, 0);
        BINDS.put(name, safeKey);
        HELD_BINDS.remove(safeKey);
        save();
    }

    public static List<String> getEnabledModules() {
        List<String> enabled = new ArrayList<>();
        for (String name : new String[]{"FullBright", "Zoom", "AutoSprint", "ChinaHat", "AspectRatio",
                "Crosshair", "FreeLook", "FreeCam", "BlockOverlay", "BlockESP", "HitColor",
                "HitBubble", "ItemPhysic", "JumpCircles", "HitParticles", "TargetESP", "WorldParticles", "KillEffect", "NoRender", "HitBox", "CustomSky"})
            if (isEnabled(name)) enabled.add(name);
        return enabled;
    }

    public static int getBrightness() { return brightness; }
    public static int getZoomFov() { return zoomFov; }
    public static boolean isOmniSprint() { return omniSprint; }
    public static int getBlockOverlayOpacity() { return blockOverlayOpacity; }
    public static int getChinaHatSize() { return chinaHatSize; }
    public static void setChinaHatSize(int value) {
        chinaHatSize = clamp(value, 60, 160);
        save();
    }
    public static int getParticleLimit() { return particleLimit; }
    public static int getCustomSkyStyle() { return customSkyStyle; }
    public static String getCustomSkyStyleName() { return CUSTOM_SKY_STYLES[customSkyStyle]; }
    public static void cycleCustomSkyStyle() {
        customSkyStyle = (customSkyStyle + 1) % CUSTOM_SKY_STYLES.length;
        save();
    }
    public static int getArrayListMaxEntries() { return arrayListMaxEntries; }
    public static void setArrayListMaxEntries(int value) {
        arrayListMaxEntries = clamp(value, 1, 18);
        save();
    }
    public static void setParticleLimit(int value) {
        particleLimit = clamp(value, 80, 800);
        save();
    }
    public static boolean isNoRenderFire() { return noRender && noRenderFire; }
    public static boolean isNoRenderWeather() { return noRender && noRenderWeather; }
    public static boolean isNoRenderParticles() { return noRender && noRenderParticles; }
    public static void toggleNoRenderOption(int option) {
        switch (option) {
            case 0 -> noRenderFire = !noRenderFire;
            case 1 -> noRenderWeather = !noRenderWeather;
            case 2 -> noRenderParticles = !noRenderParticles;
            default -> { return; }
        }
        save();
    }
    public static boolean isNoRenderOptionEnabled(int option) {
        return switch (option) {
            case 0 -> noRenderFire;
            case 1 -> noRenderWeather;
            case 2 -> noRenderParticles;
            default -> false;
        };
    }
    public static int getKillEffectStyle() { return killEffectStyle; }
    public static String getKillEffectStyleName() { return KILL_EFFECT_STYLES[killEffectStyle]; }
    public static void cycleKillEffectStyle() {
        killEffectStyle = (killEffectStyle + 1) % KILL_EFFECT_STYLES.length;
        save();
    }
    public static int getTargetEspMode() { return targetEspMode; }
    public static String getTargetEspModeName() { return TARGET_ESP_MODES[targetEspMode]; }
    public static void cycleTargetEspMode() {
        targetEspMode = (targetEspMode + 1) % TARGET_ESP_MODES.length;
        save();
    }
    public static void cycleBlockOverlayOpacity() {
        blockOverlayOpacity = blockOverlayOpacity >= 126 ? 48 : blockOverlayOpacity + 26;
        save();
    }
    public static int getHitEntityId() { return hitEntityId; }
    public static int getHitColorAlpha() {
        long remaining = hitColorUntilNanos - System.nanoTime();
        if (remaining <= 0L) return 0;
        return (int)(150.0F * Math.min(1.0F, remaining / 360_000_000.0F));
    }
    public static void markHit(Entity entity) {
        if (entity == null) return;
        hitEntityId = entity.getId();
        hitColorUntilNanos = System.nanoTime() + 360_000_000L;
    }
    public static boolean isHudRight(String module) { return module.equals("FPS") ? fpsHudRight : coordinatesHudRight; }
    public static int getThemeIndex() { return themeIndex; }
    public static int getThemeStartColor() { return THEME_START_COLORS[themeIndex]; }
    public static int getThemeEndColor() { return THEME_END_COLORS[themeIndex]; }
    public static int getThemeStartColor(int index) { return THEME_START_COLORS[clamp(index, 0, 6)]; }
    public static int getThemeEndColor(int index) { return THEME_END_COLORS[clamp(index, 0, 6)]; }
    public static void setThemeIndex(int index) { themeIndex = clamp(index, 0, 6); save(); }

    public static String getAspectRatioName() { return ASPECT_RATIO_NAMES[aspectRatioIndex]; }
    public static double getAspectRatio() { return ASPECT_RATIOS[aspectRatioIndex]; }
    public static void cycleAspectRatio() { aspectRatioIndex = (aspectRatioIndex + 1) % ASPECT_RATIOS.length; save(); }
    public static int getCrosshairStyle() { return crosshairStyle; }
    public static String getCrosshairStyleName() { return CROSSHAIR_STYLE_NAMES[crosshairStyle]; }
    public static void cycleCrosshairStyle() { crosshairStyle = (crosshairStyle + 1) % CROSSHAIR_STYLE_NAMES.length; save(); }
    public static float getFreeLookYaw() { return freeLookYaw; }
    public static float getFreeLookPitch() { return freeLookPitch; }
    public static float getFreeCamYaw() { return freeCamYaw; }
    public static float getFreeCamPitch() { return freeCamPitch; }
    public static double getFreeCamX() { return freeCamX; }
    public static double getFreeCamY() { return freeCamY; }
    public static double getFreeCamZ() { return freeCamZ; }
    public static int getBlockEspRadius() { return blockEspRadius; }
    public static void setBlockEspRadius(int value) {
        blockEspRadius = clamp(value, 8, 32);
        save();
    }

    private static void enableFreeCam(Minecraft client) {
        if (freeLook) disableFreeLook(client);
        LocalPlayer player = client.player;
        if (player == null) return;
        freeCamX = player.getX();
        freeCamY = player.getEyeY();
        freeCamZ = player.getZ();
        freeCamYaw = player.getYRot();
        freeCamPitch = player.getXRot();
        savedFreeCamCameraType = client.options.getCameraType();
        freeCamPerspectiveSaved = true;
        client.options.setCameraType(CameraType.FIRST_PERSON);
        freeCam = true;
    }

    private static void disableFreeCam(Minecraft client) {
        freeCam = false;
        if (freeCamPerspectiveSaved) {
            client.options.setCameraType(savedFreeCamCameraType);
            freeCamPerspectiveSaved = false;
        }
    }

    public static void updateFreeCam(double deltaX, double deltaY, Minecraft client) {
        if (!freeCam || client.player == null) return;
        double sensitivity = client.options.sensitivity().get();
        double scaled = sensitivity * 0.6 + 0.2;
        scaled = scaled * scaled * scaled * 8.0 * 0.15;
        freeCamYaw += (float)(deltaX * scaled);
        freeCamPitch = clamp(freeCamPitch + (float)(deltaY * scaled), -89.0F, 89.0F);
    }

    private static void tickFreeCam(Minecraft client) {
        if (!freeCam || client.player == null || client.screen != null) return;

        float forward = (client.options.keyUp.isDown() ? 1.0F : 0.0F)
                - (client.options.keyDown.isDown() ? 1.0F : 0.0F);
        float strafe = (client.options.keyRight.isDown() ? 1.0F : 0.0F)
                - (client.options.keyLeft.isDown() ? 1.0F : 0.0F);
        float vertical = (client.options.keyJump.isDown() ? 1.0F : 0.0F)
                - (client.options.keyShift.isDown() ? 1.0F : 0.0F);

        float horizontalLength = (float)Math.sqrt(forward * forward + strafe * strafe);
        if (horizontalLength > 1.0F) {
            forward /= horizontalLength;
            strafe /= horizontalLength;
        }

        double yaw = Math.toRadians(freeCamYaw);
        double pitch = Math.toRadians(freeCamPitch);
        double forwardScale = Math.cos(pitch);
        double forwardX = -Math.sin(yaw) * forwardScale;
        double forwardY = -Math.sin(pitch);
        double forwardZ = Math.cos(yaw) * forwardScale;
        double rightX = Math.cos(yaw);
        double rightZ = Math.sin(yaw);
        double speed = client.options.keySprint.isDown() ? 0.8 : 0.35;

        freeCamX += (forward * forwardX + strafe * rightX) * speed;
        freeCamY += (forward * forwardY + vertical) * speed;
        freeCamZ += (forward * forwardZ + strafe * rightZ) * speed;
    }

    private static void disableFreeLook(Minecraft client) {
        freeLook = false;
        if (freeLookPerspectiveSaved) {
            client.options.setCameraType(savedFreeLookCameraType);
            freeLookPerspectiveSaved = false;
        }
    }

    public static void updateFreeLook(double deltaX, double deltaY, Minecraft client) {
        if (!freeLook || client.player == null) return;
        double sensitivity = client.options.sensitivity().get();
        double scaled = sensitivity * 0.6 + 0.2;
        scaled = scaled * scaled * scaled * 8.0 * 0.15;
        freeLookYaw += (float)(deltaX * scaled);
        freeLookPitch = clamp(freeLookPitch + (float)(deltaY * scaled), -89.0F, 89.0F);
    }

    public static void setBrightness(int value, Minecraft client) { brightness = clamp(value, 1, 16); save(); }
    public static void setZoomFov(int value, Minecraft client) {
        zoomFov = clamp(value, 10, 70);
        if (zoom && zoomApplied) client.options.fov().set(zoomFov);
        save();
    }
    public static void toggleSprintMode() { omniSprint = !omniSprint; save(); }
    public static void toggleHudSide(String module) {
        if (module.equals("FPS")) fpsHudRight = !fpsHudRight;
        if (module.equals("Coordinates")) coordinatesHudRight = !coordinatesHudRight;
        save();
    }

    private static void handleBinds(Minecraft client) {
        for (String name : MODULE_NAMES) {
            int key = getBind(name);
            if (key == 0) continue;
            boolean down = InputConstants.isKeyDown(client.getWindow(), key);
            boolean wasDown = HELD_BINDS.contains(key);
            if (down && !wasDown) {
                HELD_BINDS.add(key);
                if (client.screen == null && client.player != null) toggle(name, client);
            } else if (!down) HELD_BINDS.remove(key);
        }
    }

    public static void tick(Minecraft client) {
        FpsBoostOptimizer.applyPending(client);
        handleBinds(client);
        if (client.player == null) {
            if (zoomApplied) restoreFov(client);
            if (freeLook || freeLookPerspectiveSaved) disableFreeLook(client);
            if (freeCam || freeCamPerspectiveSaved) disableFreeCam(client);
            return;
        }
        if (zoom && !zoomApplied) {
            savedFov = client.options.fov().get();
            zoomApplied = true;
            client.options.fov().set(zoomFov);
        } else if (zoom && zoomApplied && client.options.fov().get() != zoomFov) {
            client.options.fov().set(zoomFov);
        } else if (!zoom && zoomApplied) restoreFov(client);

        LocalPlayer player = client.player;
        if (freeCam) tickFreeCam(client);
        boolean moving = omniSprint ? (player.zza != 0.0F || player.xxa != 0.0F) : player.zza > 0.0F;
        if (autoSprint && player.isAlive() && player.getFoodData().getFoodLevel() > 6 && moving && !player.isCrouching())
            player.setSprinting(true);
    }

    private static void restoreFov(Minecraft client) {
        client.options.fov().set(savedFov);
        zoomApplied = false;
    }
}
