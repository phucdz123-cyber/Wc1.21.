package dev.hungg.state;

import com.mojang.serialization.Codec;
import dev.hungg.Wildcards;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class WildcardsWorldState extends SavedData {
   public static final Codec<WildcardsWorldState> CODEC = RunStateCodec.CODEC.xmap(WildcardsWorldState::new, WildcardsWorldState::run);
   public static final SavedDataType<WildcardsWorldState> TYPE = new SavedDataType(
      Wildcards.id("run"), WildcardsWorldState::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE
   );
   private final RunState run;

   public WildcardsWorldState() {
      this(new RunState());
   }

   private WildcardsWorldState(RunState run) {
      this.run = run;
      run.setChangeListener(this::setDirty);
   }

   public RunState run() {
      return this.run;
   }

   public static WildcardsWorldState get(MinecraftServer server) {
      return (WildcardsWorldState)server.getDataStorage().computeIfAbsent(TYPE);
   }
}
