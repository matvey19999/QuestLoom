package dev.veilforge.veilquests;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import java.util.*;

/** A claimed marker lives in the same persisted player NBT as the inventory. */
final class Rewards {
    private static final String KEY="veilquests_claimed";
    private static NBTTagCompound persisted(EntityPlayer p){return p.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);}
    static boolean claimed(EntityPlayer p,String id){return persisted(p).getCompoundTag(KEY).getBoolean(id);}
    static void copyClaims(EntityPlayer original,EntityPlayer copy){NBTTagCompound claims=persisted(original).getCompoundTag(KEY);if(!claims.hasNoTags()){NBTTagCompound data=persisted(copy);data.setTag(KEY,claims.copy());copy.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG,data);}}
    static void claim(EntityPlayerMP p,QuestCatalog.Quest quest){
        if(claimed(p,quest.id))throw new IllegalArgumentException("Already claimed");if(quest.rewards.isEmpty())throw new IllegalArgumentException("No reward");
        List<ItemStack> slots=new ArrayList<>();for(ItemStack stack:p.inventory.mainInventory)slots.add(stack.copy());
        for(QuestCatalog.Reward reward:quest.rewards){ItemStack template=StackUtil.resolve(reward.stack);if(template.isEmpty())throw new IllegalArgumentException("Reward item unavailable");int remaining=reward.count;
            for(int i=0;i<slots.size()&&remaining>0;i++){ItemStack slot=slots.get(i);if(!slot.isEmpty()&&slot.isStackable()&&ItemStack.areItemsEqual(slot,template)&&ItemStack.areItemStackTagsEqual(slot,template)){int added=Math.min(remaining,Math.max(0,Math.min(slot.getMaxStackSize(),p.inventory.getInventoryStackLimit())-slot.getCount()));slot.grow(added);remaining-=added;}}
            for(int i=0;i<slots.size()&&remaining>0;i++)if(slots.get(i).isEmpty()){ItemStack placed=template.copy();int added=Math.min(remaining,Math.min(placed.getMaxStackSize(),p.inventory.getInventoryStackLimit()));placed.setCount(added);slots.set(i,placed);remaining-=added;}
            if(remaining>0)throw new IllegalArgumentException("Inventory full");
        }
        NBTTagCompound data=persisted(p),claims=data.getCompoundTag(KEY);claims.setBoolean(quest.id,true);data.setTag(KEY,claims);p.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG,data);
        for(int i=0;i<slots.size();i++)p.inventory.setInventorySlotContents(i,slots.get(i));p.inventory.markDirty();p.openContainer.detectAndSendChanges();p.getServer().getPlayerList().saveAllPlayerData();
    }
}
