package dev.veilforge.veilquests;

import net.minecraft.command.*;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

@Mod(modid = VeilQuests.ID, name = "QuestLoom", version = VeilQuests.VERSION,
        acceptedMinecraftVersions = "[1.12.2]", dependencies = "required-after:forge@[14.23.5.2860,)", acceptableRemoteVersions = "[0.3.1]")
public final class VeilQuests {
    public static final String ID = "veilquests", VERSION = "0.3.1";
    @SidedProxy(clientSide = "dev.veilforge.veilquests.ClientProxy", serverSide = "dev.veilforge.veilquests.CommonProxy")
    public static CommonProxy proxy;
    static QuestService service;
    static final org.apache.logging.log4j.Logger LOG=org.apache.logging.log4j.LogManager.getLogger("QuestLoom");
    @Mod.EventHandler public void preInit(FMLPreInitializationEvent event) throws IOException {
        Path directory = event.getModConfigurationDirectory().toPath().resolve(ID);
        Files.createDirectories(directory);
        LootChest.configure(directory);
        Path path = directory.resolve("quests.json");
        if (!Files.exists(path)) {
            try (InputStream source = VeilQuests.class.getResourceAsStream("/assets/veilquests/quests.json")) { Files.copy(source, path); }
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) { service = new QuestService(new CatalogStore(path, QuestCatalog.read(reader))); }
        QuestNetwork.register(); MinecraftForge.EVENT_BUS.register(service); proxy.register();
        event.getModLog().info("QuestLoom catalogue loaded from {}", path);
    }
    @Mod.EventHandler public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandBase() {
            @Override public String getName() { return "questloom"; }
            @Override public String getUsage(ICommandSender sender) { return "/" + getName(); }
            @Override public int getRequiredPermissionLevel() { return 0; }
            @Override public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                QuestNetwork.open(getCommandSenderAsPlayer(sender));
            }
        });
    }
    @Mod.EventHandler public void serverStopped(FMLServerStoppedEvent event) { QuestNetwork.clear();service.clear(); }
}

