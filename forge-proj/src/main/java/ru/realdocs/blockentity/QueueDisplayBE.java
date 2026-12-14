package ru.realdocs.blockentity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import ru.realdocs.ModEntities;

/**
 * Configurable Wall-Mounted Electronic Queue LED Display Board (1x1, 2x1, 3x1, or 2x2 hall board)
 * & channel holder for Queue Terminals.
 */
public class QueueDisplayBE extends OfficeBE {
   private static final Map<ResourceKey<Level>, Set<BlockPos>> LOADED = new ConcurrentHashMap<>();

   public String queueId = "A";
   public String windowNo = "01";
   public String title = "";
   public int boardW = 2;
   public int boardH = 1;
   /** 0 = Classic Red+Green, 1 = Amber+Gold, 2 = Cyan+White, 3 = Emerald+Yellow. */
   public int ledColor = 0;

   public int currentNum = 0;
   public String currentWin = "01";
   public long flashUntil = 0L;
   /** Recent calls formatted "A-14|01" (newest first, up to 4 rows for 2x2 hall boards). */
   public final List<String> history = new ArrayList<>();

   public QueueDisplayBE(BlockPos pos, BlockState state) {
      super(ModEntities.QUEUE_DISPLAY.get(), pos, state);
   }

   @Override
   public AABB getRenderBoundingBox() {
      return new AABB(this.worldPosition).inflate(4.5);
   }

   public void pushHistory(String ticket, String win) {
      String entry = ticket + "|" + win;
      this.history.remove(entry);
      this.history.add(0, entry);
      while (this.history.size() > 4) {
         this.history.remove(this.history.size() - 1);
      }
   }

   public static Set<BlockPos> loadedIn(ResourceKey<Level> dim) {
      return LOADED.get(dim);
   }

   @Override
   public void setLevel(Level level) {
      super.setLevel(level);
      if (level != null && !level.isClientSide) {
         LOADED.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(this.worldPosition.immutable());
      }
   }

   @Override
   public void setRemoved() {
      if (this.level != null && !this.level.isClientSide) {
         Set<BlockPos> s = LOADED.get(this.level.dimension());
         if (s != null) s.remove(this.worldPosition);
      }
      super.setRemoved();
   }

   @Override
   public void onChunkUnloaded() {
      if (this.level != null && !this.level.isClientSide) {
         Set<BlockPos> s = LOADED.get(this.level.dimension());
         if (s != null) s.remove(this.worldPosition);
      }
      super.onChunkUnloaded();
   }

   @Override
   protected void writeClient(CompoundTag t) {
      t.putString("Q", this.queueId);
      t.putString("W", this.currentWin);
      t.putString("Title", this.title);
      t.putInt("BW", this.boardW);
      t.putInt("BH", this.boardH);
      t.putInt("Col", this.ledColor);
      t.putInt("N", this.currentNum);
      t.putLong("Flash", this.flashUntil);
      ListTag hl = new ListTag();
      for (String s : this.history) hl.add(StringTag.valueOf(s));
      t.put("Hist", hl);
   }

   @Override
   protected void readClient(CompoundTag t) {
      this.queueId = t.contains("Q") && !t.getString("Q").isBlank() ? t.getString("Q") : "A";
      this.currentWin = t.contains("W") && !t.getString("W").isBlank() ? t.getString("W") : "01";
      this.title = t.getString("Title");
      this.boardW = t.contains("BW") ? Math.max(1, Math.min(3, t.getInt("BW"))) : 1;
      this.boardH = t.contains("BH") ? Math.max(1, Math.min(2, t.getInt("BH"))) : 1;
      this.ledColor = Math.max(0, Math.min(3, t.getInt("Col")));
      this.currentNum = t.getInt("N");
      this.flashUntil = t.getLong("Flash");
      this.history.clear();
      ListTag hl = t.getList("Hist", 8);
      for (int i = 0; i < hl.size(); i++) this.history.add(hl.getString(i));
   }

   @Override
   protected void writeData(CompoundTag t) {
      t.putString("Q", this.queueId);
      t.putString("WinNo", this.windowNo);
      t.putString("Title", this.title);
      t.putInt("BW", this.boardW);
      t.putInt("BH", this.boardH);
      t.putInt("Col", this.ledColor);
      t.putInt("N", this.currentNum);
      t.putString("W", this.currentWin);
      ListTag hl = new ListTag();
      for (String s : this.history) hl.add(StringTag.valueOf(s));
      t.put("Hist", hl);
   }

   @Override
   protected void readData(CompoundTag t) {
      this.queueId = t.contains("Q") && !t.getString("Q").isBlank() ? t.getString("Q") : "A";
      this.windowNo = t.contains("WinNo") && !t.getString("WinNo").isBlank() ? t.getString("WinNo") : "01";
      this.title = t.getString("Title");
      this.boardW = t.contains("BW") ? Math.max(1, Math.min(3, t.getInt("BW"))) : 1;
      this.boardH = t.contains("BH") ? Math.max(1, Math.min(2, t.getInt("BH"))) : 1;
      this.ledColor = Math.max(0, Math.min(3, t.getInt("Col")));
      this.currentNum = t.getInt("N");
      this.currentWin = t.contains("W") && !t.getString("W").isBlank() ? t.getString("W") : this.windowNo;
      this.history.clear();
      ListTag hl = t.getList("Hist", 8);
      for (int i = 0; i < hl.size(); i++) this.history.add(hl.getString(i));
   }
}
