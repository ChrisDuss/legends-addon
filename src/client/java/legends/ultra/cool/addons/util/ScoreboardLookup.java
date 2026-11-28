package legends.ultra.cool.addons.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.Scoreboard;

public final class ScoreboardLookup {

    private ScoreboardLookup() {}

    /**
     * Returns true if the sidebar scoreboard contains the given text
     * anywhere (case-insensitive).
     */
    public static boolean sidebarContains(String needle) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return false;

        Scoreboard scoreboard = client.level.getScoreboard();

        // This is the objective shown on the RIGHT side of the screen
        Objective sidebar =
                scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);

        if (sidebar == null) return false;

        String search = needle.toLowerCase();

        for (PlayerScoreEntry entry : scoreboard.listPlayerScores(sidebar)) {
            String line =
                    entry.display() != null
                            ? entry.display().getString()
                            : entry.owner();

            System.out.println(line);

            if (line != null && line.toLowerCase().contains(search)) {
                return true;
            }
        }

        return false;
    }
}
