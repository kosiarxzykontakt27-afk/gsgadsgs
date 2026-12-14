package dev.vape.client.cmd;

import dev.vape.client.module.Config;
import dev.vape.client.module.Friends;
import dev.vape.client.module.Module;
import dev.vape.client.module.ModuleManager;
import dev.vape.client.ui.Notifications;
import dev.vape.client.ui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Komendy czatowe z prefiksem "." (nie wychodza na serwer):
 *   .help  .toggle <modul>  .list  .bind <modul> <klawisz|none>  .friend add|remove|list|clear <nick>
 *   .config save|load|delete|list <nazwa>  .panic
 * + easter eggi: .vape .coinflip .roll .8ball .joke .party .hack .credits .rainbow
 */
public final class Commands {
    private Commands() {}

    public static final String PREFIX = ".";
    private static final Random RANDOM = new Random();

    private static final String[] EIGHT_BALL = {"It is certain.", "Without a doubt.", "Yes, definitely.", "Signs point to yes.",
            "Ask again later.", "Cannot predict now.", "Don't count on it.", "My sources say no.", "Very doubtful.",
            "Outlook: red."};
    private static final String[] JOKES = {
            "Why did the creeper cross the road? To get to the other SSSSS-ide.",
            "I would tell you a joke about Nether portals, but it might take you to a hot place.",
            "Why don't skeletons fight each other? They don't have the guts.",
            "My code works on my machine - and the Ender Dragon says the same.",
            "How do you get a Minecraft player off a ladder? You can't, he's too attached.",
            "Why was the pickaxe so calm? It never lost its temper... it only lost durability."};

    // ------------------------------------------------------------------ wyjscie

    public static void info(String msg) { send("\u00A77" + msg); }
    public static void error(String msg) { send("\u00A7c" + msg); }

    private static void send(String msg) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.inGameHud != null) {
            mc.inGameHud.getChatHud().addMessage(Text.literal("\u00A74[\u00A7cVape\u00A74] \u00A7r" + msg));
        }
    }

    private static Module find(String name) {
        String n = name.toLowerCase().replace(" ", "").replace("_", "").replace("-", "");
        for (Module m : ModuleManager.ALL) {
            if (m.name.toLowerCase().replace(" ", "").replace("-", "").equals(n)) return m;
        }
        return null;
    }

    private static int parseKey(String s) {
        s = s.toLowerCase();
        switch (s) {
            case "none", "off", "-" -> { return -1; }
            case "rshift" -> s = "right.shift";
            case "lshift" -> s = "left.shift";
            case "rctrl" -> s = "right.control";
            case "lctrl" -> s = "left.control";
            case "ralt" -> s = "right.alt";
            case "lalt" -> s = "left.alt";
            default -> { }
        }
        try {
            return InputUtil.fromTranslationKey("key.keyboard." + s).getCode();
        } catch (IllegalArgumentException e) {
            return Integer.MIN_VALUE;
        }
    }

    // ------------------------------------------------------------------ obsluga

    /** zwraca true, jesli wiadomosc byla komenda (i nie ma jej wysylac na serwer) */
    public static boolean handle(String message) {
        if (message == null || !message.startsWith(PREFIX) || message.startsWith(PREFIX + PREFIX) || message.length() < 2) {
            return false;
        }
        String[] a = message.substring(1).trim().split("\\s+");
        String cmd = a[0].toLowerCase();
        try {
            run(cmd, a);
        } catch (Exception e) {
            error("Something went wrong: " + e.getMessage());
        }
        return true;
    }

    private static void run(String cmd, String[] a) {
        switch (cmd) {
            case "help", "?" -> {
                info("\u00A7cCommands:");
                info(".toggle <module>  \u00A78(alias .t)");
                info(".list  \u00A78- enabled modules");
                info(".bind <module> <key|none>");
                info(".friend add|remove|list|clear <name>");
                info(".config save|load|delete|list <name>");
                info(".panic  \u00A78- disable everything and hide the HUD (End key)");
                info("\u00A78Fun: .vape .coinflip .roll .8ball .joke .party .hack .credits");
            }
            case "toggle", "t" -> {
                if (a.length < 2) { error("Usage: .toggle <module>"); return; }
                Module m = find(String.join("", Arrays.copyOfRange(a, 1, a.length)));
                if (m == null) { error("No such module."); return; }
                if (m.soon) { error(m.name + " is not available yet."); return; }
                m.toggle();
                info(m.name + (m.isEnabled() ? " \u00A7aenabled" : " \u00A7cdisabled"));
            }
            case "list", "modules" -> {
                StringBuilder sb = new StringBuilder();
                for (Module m : ModuleManager.ALL) if (m.isEnabled()) sb.append(m.name).append(", ");
                info(sb.length() == 0 ? "No modules enabled." : "Enabled: " + sb.substring(0, sb.length() - 2));
            }
            case "bind" -> {
                if (a.length < 3) { error("Usage: .bind <module> <key|none>"); return; }
                Module m = find(String.join("", Arrays.copyOfRange(a, 1, a.length - 1)));
                if (m == null) { error("No such module."); return; }
                int key = parseKey(a[a.length - 1]);
                if (key == Integer.MIN_VALUE) { error("Unknown key. Try: k, f, 4, space, rshift, none"); return; }
                m.key = key;
                Config.save();
                info(m.name + (key == -1 ? " unbound" : " bound to \u00A7c" + a[a.length - 1].toUpperCase()));
            }
            case "friend", "friends" -> friend(a);
            case "config", "cfg" -> config(a);
            case "panic" -> Panic.run();

            // ---- easter eggi
            case "vape" -> {
                send("\u00A7c \\    /\u00A7r  \u00A74V A P E");
                send("\u00A7c  \\  /\u00A7r   \u00A77red forever");
                send("\u00A7c   \\/\u00A7r");
            }
            case "coinflip", "flip" -> info(RANDOM.nextBoolean() ? "\u00A7eHeads!" : "\u00A7eTails!");
            case "roll" -> {
                int sides = 6;
                try { if (a.length > 1) sides = Math.max(2, Math.min(1000, Integer.parseInt(a[1]))); } catch (NumberFormatException ignored) {}
                info("You rolled \u00A7c" + (RANDOM.nextInt(sides) + 1) + "\u00A77 (d" + sides + ")");
            }
            case "8ball" -> info("\u00A74\u00A7o" + EIGHT_BALL[RANDOM.nextInt(EIGHT_BALL.length)]);
            case "joke" -> info(JOKES[RANDOM.nextInt(JOKES.length)]);
            case "party" -> {
                Party.start(8);
                info("\u00A7cParty time!");
            }
            case "hack" -> {
                info("\u00A7aConnecting to the mainframe...");
                info("\u00A7aBypassing firewall... \u00A78[\u00A7a||||||||||\u00A78]");
                info("\u00A7aDownloading all the diamonds...");
                info("\u00A7cJust kidding. \u00A77Touch grass.");
            }
            case "credits" -> {
                info("\u00A7cVape Client\u00A77 - made with love, red and way too much coffee.");
                info("\u00A78Hint: try the Konami code in the Vape GUI...");
            }
            case "rainbow" -> {
                if (!Theme.rainbowUnlocked) { info("\u00A78Locked. Some secrets are found, not typed."); return; }
                Theme.set(Theme.index == Theme.RAINBOW ? 0 : Theme.RAINBOW);
                Config.save();
                info(Theme.index == Theme.RAINBOW ? "\u00A7cR\u00A76a\u00A7ei\u00A7an\u00A7bb\u00A79o\u00A7cw\u00A7r on!" : "Back to red.");
            }
            default -> error("Unknown command. Type .help");
        }
    }

    private static void friend(String[] a) {
        String sub = a.length > 1 ? a[1].toLowerCase() : "list";
        switch (sub) {
            case "add" -> {
                if (a.length < 3) { error("Usage: .friend add <name>"); return; }
                if (Friends.add(a[2])) { Config.save(); info("Added \u00A7c" + a[2] + "\u00A77 to friends."); }
                else error("Could not add (already a friend or invalid name).");
            }
            case "remove", "del" -> {
                if (a.length < 3) { error("Usage: .friend remove <name>"); return; }
                Friends.remove(a[2]);
                Config.save();
                info("Removed " + a[2] + ".");
            }
            case "clear" -> { Friends.list().clear(); Config.save(); info("Friends cleared."); }
            default -> {
                List<String> l = Friends.list();
                info(l.isEmpty() ? "No friends yet." : "Friends (" + l.size() + "): " + String.join(", ", l));
            }
        }
    }

    private static void config(String[] a) {
        String sub = a.length > 1 ? a[1].toLowerCase() : "list";
        String name = a.length > 2 ? a[2] : "";
        switch (sub) {
            case "save" -> info(Config.saveProfile(name) ? "Profile \u00A7c" + name + "\u00A77 saved." : "Usage: .config save <name>");
            case "load" -> {
                if (Config.loadProfile(name)) { info("Profile \u00A7c" + name + "\u00A77 loaded."); Notifications.pushText("Profile loaded", name); }
                else error("No such profile.");
            }
            case "delete", "del" -> info(Config.deleteProfile(name) ? "Profile deleted." : "No such profile.");
            default -> {
                List<String> l = Config.listProfiles();
                info(l.isEmpty() ? "No profiles yet. Use .config save <name>" : "Profiles: " + String.join(", ", l));
            }
        }
    }
}
