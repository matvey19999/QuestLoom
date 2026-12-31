package dev.veilforge.veilquests;

import com.google.gson.Gson;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

@Mod.EventBusSubscriber(modid=VeilQuests.ID)
public final class LootChest extends Item {
    static final List<LootChest> ALL = new ArrayList<>();
    private static final String DEFAULT = "/assets/veilquests/loot.json";
    private static Map<String,Table> tables;
    final String key;
    final ResourceLocation model;
    private static final String CUSTOM="custom_chests.json";
    private static final int MAX_CUSTOM=480;

    static final class Table {
        String id;
        String nameRu, nameEn, model;
        String item;
        int meta;
        int max;
        String[] fallback;
        void check(){
            if(id==null||!id.matches("[a-z][a-z0-9_]{0,47}")||"minecraft:air".equals(item)||!QuestCatalog.validItem(item)||item.startsWith("veilquests:")||meta<0||meta>=32767||
                max<1||max>64||fallback==null||fallback.length==0)
                throw new IllegalArgumentException("Invalid loot table: "+id);
            for(String s:fallback)
                if(!QuestCatalog.validItem(s)||!s.startsWith("minecraft:")||"minecraft:air".equals(s))
                    throw new IllegalArgumentException("Invalid fallback in "+id);
        }
    }

    private static boolean validName(String s){
        return s!=null&&!s.trim().isEmpty()&&s.length()<=48&&!s.matches("(?s).*[\\p{Cntrl}§].*");
    }

    private LootChest(String id){
        key=id;
        setRegistryName(VeilQuests.ID,"loot_"+key);
        String modelId=tables.get(key).model;
        model=modelId==null?getRegistryName():new ResourceLocation(VeilQuests.ID,
                modelId.startsWith("custom/")?modelId:"loot_"+modelId);
        setUnlocalizedName("veilquests.loot_"+key);
        setCreativeTab(CreativeTabs.MISC);
        setMaxStackSize(16);
    }

    @Override public String getItemStackDisplayName(ItemStack stack){
        Table table=tables.get(key);
        if(table.model==null)return super.getItemStackDisplayName(stack);
        return VeilQuests.proxy.russian()?table.nameRu:table.nameEn;
    }

    private static Map<String,Table> read(InputStream stream) throws IOException {
        try(Reader in=new InputStreamReader(stream,StandardCharsets.UTF_8)){
            Map<String,Table> result=new LinkedHashMap<>();
            Table[] rows=new Gson().fromJson(in,Table[].class);
            if(rows==null)throw new IllegalArgumentException("Expected a JSON array");
            for(Table t:rows){
                if(t==null)throw new IllegalArgumentException("Null chest");
                t.check();
                if(result.put(t.id,t)!=null)throw new IllegalArgumentException("Duplicate chest "+t.id);
            }
            return result;
        }
    }

    static void configure(Path directory)throws IOException{
        Path file=directory.resolve("loot.json");
        if(!Files.exists(file)){
            try(InputStream source=LootChest.class.getResourceAsStream(DEFAULT)){Files.copy(source,file);}
        }
        Map<String,Table> originals=read(LootChest.class.getResourceAsStream(DEFAULT));
        try {
            Map<String,Table> settings=read(Files.newInputStream(file));
            if(!settings.keySet().equals(originals.keySet()))
                throw new IllegalArgumentException("Chest IDs must match the bundled loot.json");
            tables=new LinkedHashMap<>();
            for(String key:originals.keySet()){
                Table row=settings.get(key);
                row.model=null;
                tables.put(key,row);
            }
        }catch(RuntimeException bad){
            VeilQuests.LOG.error("Invalid {}. Using built-in loot tables without overwriting the file.",file,bad);
            tables=new LinkedHashMap<>(originals);
        }
        // Never start a world with custom item registrations silently omitted.
        Path custom=directory.resolve(CUSTOM);
        if(!Files.exists(custom))Files.write(custom,"[]\n".getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        try {
            Map<String,Table> extras=read(Files.newInputStream(custom));
            if(extras.size()>MAX_CUSTOM)throw new IllegalArgumentException("At most "+MAX_CUSTOM+" extra chests");
            for(Table row:extras.values()){
                if(originals.containsKey(row.id))throw new IllegalArgumentException("Reserved chest ID: "+row.id);
                if(!validName(row.nameRu)||!validName(row.nameEn))
                    throw new IllegalArgumentException("Expected nameRu and nameEn (1-48 characters): "+row.id);
                if(row.model==null||(!originals.containsKey(row.model)&&!row.model.matches("custom/[a-z0-9_]{1,48}")))
                    throw new IllegalArgumentException("Use a built-in model ID or custom/my_model: "+row.id);
            }
            tables.putAll(extras);
        } catch(RuntimeException bad){
            throw new IOException("Invalid "+custom+": "+bad.getMessage(),bad);
        }
    }

    @SubscribeEvent public static void register(RegistryEvent.Register<Item> e){
        for(String id:tables.keySet()){
            LootChest chest=new LootChest(id);
            ALL.add(chest);
            e.getRegistry().register(chest);
        }
    }

    // Only reward unmodified materials the player already has. Check the registry at
    // use time so packs may omit any of the optional mods without changing save IDs.
    ItemStack roll(EntityPlayer player,Random rng){
        Table t=tables.get(key);
        ItemStack sample=StackUtil.resolve(new QuestCatalog.StackRef(t.item,t.meta,""));
        if(!sample.isEmpty()&&sample.isStackable()&&!sample.isItemStackDamageable()){
            for(ItemStack s:player.inventory.mainInventory){
                if(!s.isEmpty()&&ItemStack.areItemsEqual(s,sample)&&ItemStack.areItemStackTagsEqual(s,sample)){
                    sample.setCount(1+rng.nextInt(Math.min(t.max,sample.getMaxStackSize())));
                    return sample;
                }
            }
        }
        String id=t.fallback[rng.nextInt(t.fallback.length)];
        ItemStack basic=StackUtil.resolve(new QuestCatalog.StackRef(id,0,""));
        if(!basic.isEmpty()) basic.setCount(1+rng.nextInt(Math.min(3,basic.getMaxStackSize())));
        return basic;
    }

    // Plan a whole-stack transfer before consuming a chest. No partial grants or drops.
    static boolean store(EntityPlayer player,EnumHand hand,ItemStack prize){
        ItemStack held=player.getHeldItem(hand);
        if(held.isEmpty()||prize.isEmpty())return false;
        if(held.getCount()==1){
            player.setHeldItem(hand,prize);
            return true;
        }
        List<ItemStack> slots=player.inventory.mainInventory;
        int free=-1;
        for(int i=0;i<slots.size();i++){
            ItemStack s=slots.get(i);
            if(s.isEmpty()){if(free<0)free=i;continue;}
            if(ItemStack.areItemsEqual(s,prize)&&ItemStack.areItemStackTagsEqual(s,prize)
                    &&s.getMaxStackSize()-s.getCount()>=prize.getCount()){
                s.grow(prize.getCount());
                held.shrink(1);
                return true;
            }
        }
        if(free<0)return false;
        slots.set(free,prize);
        held.shrink(1);
        return true;
    }

    @Override public ActionResult<ItemStack> onItemRightClick(World world,EntityPlayer player,EnumHand hand){
        ItemStack held=player.getHeldItem(hand);
        if(held.getItem()!=this||player.isSpectator()||player.getCooldownTracker().hasCooldown(this))
            return new ActionResult<>(EnumActionResult.FAIL,held);
        if(!world.isRemote){
            ItemStack prize=roll(player,world.rand);
            if(prize.isEmpty()||!store(player,hand,prize)){
                player.sendStatusMessage(new TextComponentTranslation(prize.isEmpty()?"veilquests.loot.invalid":"veilquests.loot.full"),true);
                return new ActionResult<>(EnumActionResult.FAIL,held);
            }
            player.inventory.markDirty();
            player.openContainer.detectAndSendChanges();
            player.getCooldownTracker().setCooldown(this,8);
            world.playSound(null,player.getPosition(),SoundEvents.BLOCK_CHEST_OPEN,SoundCategory.PLAYERS,.6F,1.15F);
            player.sendStatusMessage(new TextComponentTranslation("veilquests.loot.received",prize.getTextComponent(),prize.getCount()),true);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS,player.getHeldItem(hand));
    }
}
