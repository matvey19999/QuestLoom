package dev.veilforge.veilquests;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid=VeilQuests.ID)
public final class QuestBookItem extends Item {
    public static final QuestBookItem INSTANCE=new QuestBookItem();

    private QuestBookItem(){
        setRegistryName(VeilQuests.ID,"quest_book");
        setUnlocalizedName("veilquests.quest_book");
        setCreativeTab(CreativeTabs.MISC);
        setMaxStackSize(1);
    }

    @SubscribeEvent
    public static void register(RegistryEvent.Register<Item> event){
        event.getRegistry().register(INSTANCE);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack){
        return VeilQuests.proxy.questBookName();
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world,EntityPlayer player,EnumHand hand){
        if(!world.isRemote&&player instanceof EntityPlayerMP)QuestNetwork.open((EntityPlayerMP)player);
        return new ActionResult<>(EnumActionResult.SUCCESS,player.getHeldItem(hand));
    }
}
