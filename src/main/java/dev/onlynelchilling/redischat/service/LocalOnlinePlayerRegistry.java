package dev.onlynelchilling.redischat.service;

import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class LocalOnlinePlayerRegistry {

    private final Set<String> onlineNames = ConcurrentHashMap.newKeySet();

    public void add(String playerName) {
        if (playerName != null && !playerName.isEmpty()) {
            onlineNames.add(playerName);
        }
    }

    public void remove(String playerName) {
        if (playerName != null) {
            onlineNames.remove(playerName);
        }
    }

    public boolean isOnlineLocally(String playerName) {
        return playerName != null && onlineNames.contains(playerName);
    }

    public String[] replaceFromOnlinePlayers(Collection<? extends Player> players) {
        onlineNames.clear();
        if (players == null || players.isEmpty()) {
            return new String[0];
        }
        String[] names = new String[players.size()];
        int index = 0;
        for (Player player : players) {
            String name = player.getName();
            onlineNames.add(name);
            names[index++] = name;
        }
        return names;
    }

    public void clear() {
        onlineNames.clear();
    }
}
