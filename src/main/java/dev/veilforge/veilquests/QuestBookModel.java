package dev.veilforge.veilquests;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid=VeilQuests.ID,value=Side.CLIENT)
public final class QuestBookModel {
    @SubscribeEvent
    public static void register(ModelRegistryEvent event){
        for(LootChest chest:LootChest.ALL)
            ModelLoader.setCustomModelResourceLocation(chest,0,new ModelResourceLocation(chest.model,"inventory"));
        ModelLoader.setCustomModelResourceLocation(QuestBookItem.INSTANCE,0,
                new ModelResourceLocation("veilquests:quest_book","inventory"));
    }
}
