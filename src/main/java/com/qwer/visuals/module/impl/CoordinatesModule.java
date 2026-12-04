package com.qwer.visuals.module.impl;

import com.qwer.visuals.module.HudModule;
import com.qwer.visuals.module.setting.BoolSetting;
import com.qwer.visuals.module.setting.NumberSetting;
import com.qwer.visuals.util.Glass;
import com.qwer.visuals.util.Render2D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Direction;

public final class CoordinatesModule extends HudModule {
    private final NumberSetting decimals = add(new NumberSetting("Decimals", 0, 0, 2, 1));
    private final BoolSetting direction = add(new BoolSetting("Show direction", true));

    private final StringBuilder sb = new StringBuilder(48);
    private String text = "";
    private long lx = Long.MIN_VALUE, ly, lz;
    private int ld = -1;
    private Direction lf;
    private boolean ldir;

    public CoordinatesModule() {
        super("Coordinates", "Координаты игрока и направление взгляда.");
    }

    private static void appendFixed(StringBuilder sb, long scaled, int dec) {
        if (scaled < 0) {
            sb.append('-');
            scaled = -scaled;
        }
        if (dec == 0) {
            sb.append(scaled);
            return;
        }
        long p = dec == 1 ? 10 : 100;
        sb.append(scaled / p).append('.');
        long f = scaled % p;
        if (dec == 2 && f < 10) sb.append('0');
        sb.append(f);
    }

    private static String dirName(Direction d) {
        return switch (d) {
            case NORTH -> "N";
            case SOUTH -> "S";
            case EAST -> "E";
            case WEST -> "W";
            default -> "";
        };
    }

    @Override
    public int renderHud(DrawContext g, MinecraftClient mc, int x, int y, int sw, int sh) {
        if (mc.player == null) return 0;
        int dec = decimals.getInt();
        int scale = dec == 0 ? 1 : (dec == 1 ? 10 : 100);
        long kx = (long) Math.floor(mc.player.getX() * scale);
        long ky = (long) Math.floor(mc.player.getY() * scale);
        long kz = (long) Math.floor(mc.player.getZ() * scale);
        Direction f = mc.player.getHorizontalFacing();
        boolean dir = direction.get();

        if (kx != lx || ky != ly || kz != lz || dec != ld || f != lf || dir != ldir) {
            lx = kx;
            ly = ky;
            lz = kz;
            ld = dec;
            lf = f;
            ldir = dir;
            sb.setLength(0);
            sb.append("XYZ ");
            appendFixed(sb, kx, dec);
            sb.append(' ');
            appendFixed(sb, ky, dec);
            sb.append(' ');
            appendFixed(sb, kz, dec);
            if (dir) sb.append("  ").append(dirName(f));
            text = sb.toString();
        }
        int w = 16 + Render2D.width(text);
        Glass.capsule(g, x, y, w, 18, 9, 0f, 0f);
        Render2D.text(g, text, x + 8, y + 5, 0xFFFFFFFF, true);
        return 18;
    }
}
