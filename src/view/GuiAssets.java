package view;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

import javax.imageio.ImageIO;

final class GuiAssets {

    static final BufferedImage BACKGROUND = image("ui/bg_resort.png");
    static final BufferedImage LOGO = image("ui/logo.png");
    static final Font MEDIUM = font("Poppins-Medium.ttf");
    static final Font BOLD = font("Poppins-Bold.ttf");

    private static final Map<Character, Sprite> SPRITES = Map.ofEntries(
        sprite('.', "tile_lantai", "Floor"),
        sprite('#', "tile_indestructible", "Wall"),
        sprite('D', "tile_destructible", "Destructible block"),
        sprite('W', "tile_water", "Shallow water"),
        sprite('G', "tile_gate_closed", "Closed gate"),
        sprite('g', "tile_gate_open", "Open gate"),
        sprite('S', "tile_switch", "Switch"),
        sprite('X', "tile_exit", "Exit"),
        sprite('P', "player_kai", "Kai"),
        sprite('o', "bomb_normal", "Normal Bomb"),
        sprite('O', "bomb_pumped", "Pumped Bomb"),
        sprite('r', "bomb_remote", "Remote Bomb"),
        sprite('E', "enemy_patrol_kepiting", "Patrol Enemy"),
        sprite('C', "enemy_chase_ikanbuntal", "Chase Enemy"),
        sprite('L', "boss_leviathan", "Leviathan"),
        sprite('U', "boss_bubble", "Bubble"),
        sprite('*', "effect_ledakan", "Explosion"),
        sprite('!', "effect_peringatan", "Boss warning"),
        sprite('b', "powerup_bomb_up", "Bomb Up"),
        sprite('f', "powerup_fire_up", "Fire Up"),
        sprite('s', "powerup_speed_up", "Speed Up"),
        sprite('d', "powerup_remote_detonator", "Remote Detonator"),
        sprite('h', "powerup_heart", "Heart")
    );

    private GuiAssets() {
    }

    static BufferedImage spriteImage(char symbol) {
        return SPRITES.get(symbol == 'R' ? 'D' : symbol).image();
    }

    static String spriteName(char symbol) {
        return switch (symbol) {
            case 'R' -> "Reinforced block";
            case '~' -> "Boss attack";
            default -> SPRITES.get(symbol).name();
        };
    }

    private record Sprite(BufferedImage image, String name) {
    }

    private static Map.Entry<Character, Sprite> sprite(char symbol, String file, String name) {
        return Map.entry(symbol, new Sprite(image("png128/" + file + ".png"), name));
    }

    private static BufferedImage image(String path) {
        try (InputStream input = open(path)) {
            BufferedImage image = ImageIO.read(input);
            if (image == null) {
                throw new IOException("Unsupported image format");
            }
            return image;
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot load image " + path, exception);
        }
    }

    private static Font font(String file) {
        try (InputStream input = open("fonts/" + file)) {
            return Font.createFont(Font.TRUETYPE_FONT, input);
        } catch (IOException | FontFormatException exception) {
            throw new IllegalStateException("Cannot load font " + file, exception);
        }
    }

    // Ambil aset dari classpath agar jalur yang sama bisa dipakai saat run dari Gradle atau JAR.
    private static InputStream open(String path) throws IOException {
        InputStream input = GuiAssets.class.getResourceAsStream("/assets/" + path);
        if (input == null) {
            throw new IOException("Missing /assets/" + path + " on the classpath");
        }
        return input;
    }
}
