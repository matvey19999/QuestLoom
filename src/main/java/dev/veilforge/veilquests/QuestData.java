package dev.veilforge.veilquests;

import net.minecraft.nbt.*;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.WorldSavedData;
import java.io.File;
import java.util.*;

public final class QuestData extends WorldSavedData {
    private static final String NAME = "veilquests_progress";
    private final Map<UUID, QuestProgress> players = new HashMap<>();
    public QuestData() { super(NAME); }
    public QuestData(String name) { super(name); }
    public static QuestData get(WorldServer world) {
        WorldServer overworld = world.getMinecraftServer().getWorld(0);
        QuestData data = (QuestData) overworld.getPerWorldStorage().getOrLoadData(QuestData.class, NAME);
        if (data == null) {
            File file = new File(new File(overworld.getChunkSaveLocation(), "data"), NAME + ".dat");
            if (file.exists()) throw new IllegalStateException("Quest save could not be loaded: " + file);
            data = new QuestData();
            overworld.getPerWorldStorage().setData(NAME, data);
        }
        return data;
    }
    public QuestProgress progress(UUID player) { return players.computeIfAbsent(player, id -> new QuestProgress()); }
    @Override public void readFromNBT(NBTTagCompound nbt) {
        if (nbt.getInteger("schema") != 1) throw new IllegalArgumentException("Unknown quest data schema");
        players.clear();
        NBTTagList list = nbt.getTagList("players", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound row = list.getCompoundTagAt(i);
            QuestProgress progress = new QuestProgress(); progress.track(row.getString("tracked"));
            NBTTagList entries = row.getTagList("quests", 10);
            for (int j = 0; j < entries.tagCount(); j++) {
                NBTTagCompound entry = entries.getCompoundTagAt(j);
                progress.restore(entry.getString("id"), entry.getInteger("amount"), entry.getBoolean("complete"));
            }
            if (players.put(row.getUniqueId("uuid"), progress) != null) throw new IllegalArgumentException("Duplicate player progress");
        }
    }
    @Override public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        nbt.setInteger("schema", 1);
        NBTTagList list = new NBTTagList();
        for (Map.Entry<UUID, QuestProgress> player : players.entrySet()) {
            if (player.getValue().ids().isEmpty() && player.getValue().tracked().isEmpty()) continue;
            NBTTagCompound row = new NBTTagCompound(); row.setUniqueId("uuid", player.getKey()); row.setString("tracked",player.getValue().tracked());
            NBTTagList entries = new NBTTagList();
            for (String id : player.getValue().ids()) {
                NBTTagCompound entry = new NBTTagCompound(); entry.setString("id", id);
                entry.setInteger("amount", player.getValue().amount(id)); entry.setBoolean("complete", player.getValue().completed(id));
                entries.appendTag(entry);
            }
            row.setTag("quests", entries); list.appendTag(row);
        }
        nbt.setTag("players", list); return nbt;
    }
}

