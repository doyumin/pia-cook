package pia.cooking;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * /cook &lt;하위명령&gt; — 각 모듈이 {@link #register} 로 하위 명령어를 추가한다.
 * 기본 제공: /cook reload
 */
public final class CookCommand implements BasicCommand {

    /** 하위 명령어. permission 이 null 이면 누구나. */
    public interface Subcommand {
        String permission();

        String usage();

        void execute(CommandSender sender, String[] args);

        default Collection<String> suggest(CommandSender sender, String[] args) {
            return List.of();
        }
    }

    public static final String ADMIN = "pia.cooking.admin";

    private final Map<String, Subcommand> subcommands = new TreeMap<>();

    CookCommand(CookingPlugin plugin) {
        register("reload", new Subcommand() {
            @Override
            public String permission() {
                return ADMIN;
            }

            @Override
            public String usage() {
                return "/cook reload";
            }

            @Override
            public void execute(CommandSender sender, String[] args) {
                plugin.reloadAll();
                sender.sendMessage(Component.text("요리 설정을 다시 불러왔습니다.", NamedTextColor.GREEN));
            }
        });
    }

    public void register(String name, Subcommand subcommand) {
        subcommands.put(name.toLowerCase(), subcommand);
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        Subcommand sub = args.length == 0 ? null : subcommands.get(args[0].toLowerCase());
        if (sub == null || !allowed(sender, sub)) {
            sendHelp(sender);
            return;
        }
        sub.execute(sender, Arrays.copyOfRange(args, 1, args.length));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length <= 1) {
            String prefix = args.length == 0 ? "" : args[0].toLowerCase();
            List<String> names = new ArrayList<>();
            subcommands.forEach((name, sub) -> {
                if (name.startsWith(prefix) && allowed(sender, sub)) {
                    names.add(name);
                }
            });
            return names;
        }
        Subcommand sub = subcommands.get(args[0].toLowerCase());
        if (sub == null || !allowed(sender, sub)) {
            return List.of();
        }
        return sub.suggest(sender, Arrays.copyOfRange(args, 1, args.length));
    }

    private static boolean allowed(CommandSender sender, Subcommand sub) {
        return sub.permission() == null || sender.hasPermission(sub.permission());
    }

    private void sendHelp(CommandSender sender) {
        subcommands.values().stream()
                .filter(sub -> allowed(sender, sub))
                .forEach(sub -> sender.sendMessage(Component.text(sub.usage(), NamedTextColor.YELLOW)));
    }
}
