package pia.cooking.content;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pia.cooking.CookCommand;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/** content 모듈이 /cook 에 붙이는 하위 명령어: recipes, give. */
final class ContentCommands {

    private static final int MAX_GIVE_AMOUNT = 2304;

    private final Supplier<ContentData> data;
    private final ItemFactory factory;
    private final RecipeBookGui gui;

    ContentCommands(Supplier<ContentData> data, ItemFactory factory, RecipeBookGui gui) {
        this.data = data;
        this.factory = factory;
        this.gui = gui;
    }

    void registerAll(CookCommand commands) {
        commands.register("recipes", new CookCommand.Subcommand() {
            @Override
            public String permission() {
                return null;
            }

            @Override
            public String usage() {
                return "/cook recipes";
            }

            @Override
            public void execute(CommandSender sender, String[] args) {
                if (sender instanceof Player player) {
                    gui.open(player, 0);
                } else {
                    sender.sendMessage(Component.text("플레이어만 사용할 수 있는 명령어입니다.", NamedTextColor.RED));
                }
            }
        });

        commands.register("give", new CookCommand.Subcommand() {
            @Override
            public String permission() {
                return CookCommand.ADMIN;
            }

            @Override
            public String usage() {
                return "/cook give <아이템ID> [등급 1~5] [개수]";
            }

            @Override
            public void execute(CommandSender sender, String[] args) {
                give(sender, args, usage());
            }

            @Override
            public Collection<String> suggest(CommandSender sender, String[] args) {
                return suggestGive(args);
            }
        });
    }

    private void give(CommandSender sender, String[] args, String usage) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("플레이어만 사용할 수 있는 명령어입니다.", NamedTextColor.RED));
            return;
        }
        if (args.length < 1) {
            sender.sendMessage(Component.text("사용법: " + usage, NamedTextColor.YELLOW));
            return;
        }
        ItemDef def = data.get().items().get(args[0]);
        if (def == null) {
            sender.sendMessage(Component.text("알 수 없는 아이템 ID 입니다: " + args[0], NamedTextColor.RED));
            return;
        }
        Integer grade = args.length >= 2 ? parseInt(args[1]) : Integer.valueOf(Grade.MIN);
        if (grade == null || grade < Grade.MIN || grade > Grade.MAX) {
            sender.sendMessage(Component.text("등급은 1~5 사이의 숫자여야 합니다.", NamedTextColor.RED));
            return;
        }
        Integer amount = args.length >= 3 ? parseInt(args[2]) : Integer.valueOf(1);
        if (amount == null || amount < 1 || amount > MAX_GIVE_AMOUNT) {
            sender.sendMessage(Component.text("개수는 1~" + MAX_GIVE_AMOUNT + " 사이의 숫자여야 합니다.", NamedTextColor.RED));
            return;
        }

        int remaining = amount;
        boolean dropped = false;
        while (remaining > 0) {
            ItemStack stack = factory.create(def, grade, 1);
            int size = Math.min(remaining, stack.getMaxStackSize());
            stack.setAmount(size);
            remaining -= size;
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);
            for (ItemStack left : leftover.values()) {
                player.getWorld().dropItem(player.getLocation(), left);
                dropped = true;
            }
        }
        sender.sendMessage(Component.text(def.name() + " (" + Grade.name(grade) + ") " + amount + "개를 지급했습니다."
                + (dropped ? " 인벤토리가 가득 차서 일부는 바닥에 떨어졌습니다." : ""), NamedTextColor.GREEN));
    }

    private Collection<String> suggestGive(String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> matches = new ArrayList<>();
            for (String id : data.get().items().ids()) {
                String shortName = id.substring(id.indexOf(':') + 1);
                if (id.startsWith(prefix) || shortName.startsWith(prefix)) {
                    matches.add(id);
                }
            }
            return matches;
        }
        if (args.length == 2) {
            return List.of("1", "2", "3", "4", "5");
        }
        if (args.length == 3) {
            return List.of("1", "16", "32", "64");
        }
        return List.of();
    }

    private static Integer parseInt(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
