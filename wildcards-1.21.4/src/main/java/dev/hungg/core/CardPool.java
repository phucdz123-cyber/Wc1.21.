package dev.hungg.core;

import java.util.List;

public interface CardPool {
   List<Candidate> buffs(Rarity var1);

   List<Candidate> debuffs(Rarity var1);

   List<String> availableLegendaries();
}
