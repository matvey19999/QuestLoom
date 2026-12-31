package dev.veilforge.veilquests;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;
public final class StackUtil {
    public static String displayName(ItemStack stack,String fallback) {
        if(stack.isEmpty())return fallback;
        String name=net.minecraft.util.text.TextFormatting.getTextWithoutFormattingCodes(stack.getDisplayName());
        return name==null||name.isEmpty()?fallback:name;
    }
    public static ItemStack resolve(QuestCatalog.StackRef ref) {
        if (ref == null) return ItemStack.EMPTY;
        try { Item item=ForgeRegistries.ITEMS.getValue(new ResourceLocation(ref.item)); if (item==null || item==Items.AIR) return ItemStack.EMPTY;
            ItemStack stack = new ItemStack(item,1,ref.meta); if (!ref.nbt.isEmpty()) stack.setTagCompound(JsonToNBT.getTagFromJson(ref.nbt)); return stack;
        } catch (Exception e) { return ItemStack.EMPTY; }
    }
    public static QuestCatalog.StackRef reference(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem().getRegistryName()==null) throw new IllegalArgumentException("Empty item");
        QuestCatalog.StackRef ref = new QuestCatalog.StackRef(stack.getItem().getRegistryName().toString(),stack.getMetadata(),stack.hasTagCompound()?stack.getTagCompound().toString():"");
        if (!QuestCatalog.validStack(ref)) throw new IllegalArgumentException("Icon data too large");return ref;
    }
    public static ItemStack objective(QuestCatalog.Objective o){
        if(o.target.startsWith("ore:")){java.util.List<ItemStack> ores=OreDictionary.getOres(o.target.substring(4),false);if(ores.isEmpty())return ItemStack.EMPTY;ItemStack stack=ores.get(0).copy();if(stack.getMetadata()==OreDictionary.WILDCARD_VALUE)stack.setItemDamage(0);stack.setCount(1);return stack;}
        if("break".equals(o.type)){net.minecraft.block.Block block=ForgeRegistries.BLOCKS.getValue(new ResourceLocation(o.target));if(block==null||block==net.minecraft.init.Blocks.AIR)return ItemStack.EMPTY;Item item=Item.getItemFromBlock(block);return item==Items.AIR?ItemStack.EMPTY:new ItemStack(item,1,Math.max(0,o.meta));}
        return resolve(new QuestCatalog.StackRef(o.target,Math.max(0,o.meta),""));
    }
    public static boolean available(QuestCatalog.Objective o){if("break".equals(o.type)){net.minecraft.block.Block block=ForgeRegistries.BLOCKS.getValue(new ResourceLocation(o.target));return block!=null&&block!=net.minecraft.init.Blocks.AIR;}return available(o.target);}
    public static boolean available(String id) { if(id.startsWith("ore:")) return OreDictionary.doesOreNameExist(id.substring(4))&&!OreDictionary.getOres(id.substring(4)).isEmpty();Item item=ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));return item!=null&&item!=Items.AIR; }
}
