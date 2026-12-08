package pluginsfix.bladecustomtituls.hook;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.SuffixNode;
import org.bukkit.Bukkit;

import java.util.UUID;

public final class LuckPermsHook {

    private final boolean enabled;
    private LuckPerms luckPerms;

    public LuckPermsHook() {
        this.enabled = Bukkit.getPluginManager().isPluginEnabled("LuckPerms");
        if (this.enabled) {
            this.luckPerms = LuckPermsProvider.get();
        }
    }

    public boolean isEnabled() {
        return enabled && luckPerms != null;
    }

    public void setSuffix(UUID uuid, String suffix, int priority) {
        if (!isEnabled()) {
            return;
        }
        luckPerms.getUserManager().modifyUser(uuid, (User user) -> {
            user.data().clear(node -> node.getType() == NodeType.SUFFIX
                    && node instanceof SuffixNode sn && sn.getPriority() == priority);
            if (suffix != null && !suffix.isEmpty()) {
                SuffixNode node = SuffixNode.builder(" " + suffix, priority).build();
                user.data().add(node);
            }
        });
    }

    public void clearSuffix(UUID uuid, int priority) {
        if (!isEnabled()) {
            return;
        }
        luckPerms.getUserManager().modifyUser(uuid, (User user) ->
                user.data().clear(node -> node.getType() == NodeType.SUFFIX
                        && node instanceof SuffixNode sn && sn.getPriority() == priority));
    }
}
