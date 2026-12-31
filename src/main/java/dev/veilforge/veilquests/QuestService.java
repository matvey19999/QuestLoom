package dev.veilforge.veilquests;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.inventory.ContainerWorkbench;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.ItemCraftedEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.oredict.OreDictionary;
import java.util.*;

public final class QuestService {
    final CatalogStore store;
    private final Map<WorldServer,List<BreakAttempt>> pending=new WeakHashMap<>();
    private static final class BreakAttempt {final EntityPlayerMP player;final BlockPos pos;final IBlockState state;BreakAttempt(EntityPlayerMP p,BlockPos pos,IBlockState state){player=p;this.pos=pos.toImmutable();this.state=state;}}
    QuestService(CatalogStore store) { this.store=store; }
    private boolean eligible(EntityPlayerMP p){return !(p instanceof FakePlayer)&&!p.isCreative()&&!p.isSpectator();}
    @SubscribeEvent public void onPlayerTick(TickEvent.PlayerTickEvent event){if(event.phase==TickEvent.Phase.END&&event.player instanceof EntityPlayerMP&&event.player.ticksExisted%40==0)refresh((EntityPlayerMP)event.player);}
    @SubscribeEvent public void crafted(ItemCraftedEvent e){if(e.player instanceof EntityPlayerMP&&e.player.openContainer instanceof ContainerWorkbench&&e.craftMatrix.getSizeInventory()==9&&!e.crafting.isEmpty()&&e.crafting.getItem().getRegistryName()!=null){EntityPlayerMP p=(EntityPlayerMP)e.player;if(eligible(p))record(p,"craft",e.crafting.getItem().getRegistryName().toString(),e.crafting.getMetadata(),e.crafting.getCount());}}
    @SubscribeEvent(priority=EventPriority.LOWEST) public void breaking(BlockEvent.BreakEvent e){if(!e.isCanceled()&&e.getWorld() instanceof WorldServer&&e.getPlayer() instanceof EntityPlayerMP&&eligible((EntityPlayerMP)e.getPlayer()))pending.computeIfAbsent((WorldServer)e.getWorld(),w->new ArrayList<>()).add(new BreakAttempt((EntityPlayerMP)e.getPlayer(),e.getPos(),e.getState()));}
    @SubscribeEvent public void worldTick(TickEvent.WorldTickEvent event){if(event.phase!=TickEvent.Phase.END||!(event.world instanceof WorldServer))return;WorldServer world=(WorldServer)event.world;List<BreakAttempt> list=pending.remove(world);if(list==null)return;for(BreakAttempt b:list)if(eligible(b.player)&&b.player.getServerWorld()==world&&world.isBlockLoaded(b.pos)&&!world.getBlockState(b.pos).equals(b.state)&&b.state.getBlock().getRegistryName()!=null)record(b.player,"break",b.state.getBlock().getRegistryName().toString(),b.state.getBlock().getMetaFromState(b.state),1);}
    @SubscribeEvent public void clonePlayer(net.minecraftforge.event.entity.player.PlayerEvent.Clone e){if(!e.getEntityPlayer().world.isRemote)Rewards.copyClaims(e.getOriginal(),e.getEntityPlayer());}
    void clear(){pending.clear();}
    private void record(EntityPlayerMP p,String type,String target,int meta,int count){QuestData data=QuestData.get(p.getServerWorld());if(data.progress(p.getUniqueID()).event(store.catalog(),type,target,meta,count))data.markDirty();}
    private QuestProgress refresh(EntityPlayerMP player){QuestData data=QuestData.get(player.getServerWorld());QuestProgress progress=data.progress(player.getUniqueID());if(eligible(player)){
        Map<String,Integer> counts=new HashMap<>();for(ItemStack stack:player.inventory.mainInventory)if(!stack.isEmpty()&&stack.getItem().getRegistryName()!=null){String id=stack.getItem().getRegistryName().toString();counts.merge(id+"@-1",stack.getCount(),Integer::sum);counts.merge(id+"@"+stack.getMetadata(),stack.getCount(),Integer::sum);for(int ore:OreDictionary.getOreIDs(stack))counts.merge("ore:"+OreDictionary.getOreName(ore),stack.getCount(),Integer::sum);}
        if(progress.observe(store.catalog(),(q,o)->counts.getOrDefault(o.target.startsWith("ore:")?o.target:o.target+"@"+o.meta,0)))data.markDirty();}return progress;}
    boolean editor(EntityPlayerMP player){return !(player instanceof FakePlayer)&&player.canUseCommand(4,"veilquests");}
    public QuestSnapshot snapshot(EntityPlayerMP player,String requested,String message){QuestCatalog catalog=store.catalog();QuestProgress progress=refresh(player);QuestSnapshot snapshot=new QuestSnapshot();snapshot.branch=catalog.branch(requested)==null?catalog.branches().iterator().next().id:requested;snapshot.revision=store.revision();snapshot.editor=editor(player);snapshot.tracked=progress.tracked();snapshot.message=message;
        QuestCatalog.Quest tracked=catalog.find(snapshot.tracked);if(tracked!=null){snapshot.trackedTitle=tracked.title;snapshot.trackedTitleRu=tracked.titleRu;for(QuestCatalog.Objective o:tracked.objectives){snapshot.trackedCount+=o.count;snapshot.trackedAmount+=progress.completed(tracked.id)?o.count:Math.min(o.count,progress.amount(tracked.id,o.id));}}
        for(QuestCatalog.Branch b:catalog.branches()){QuestSnapshot.BranchInfo info=new QuestSnapshot.BranchInfo();info.branch=b;info.total=catalog.quests(b.id).size();for(QuestCatalog.Quest q:catalog.quests(b.id))if(progress.completed(q.id))info.completed++;snapshot.branches.add(info);snapshot.total+=info.total;snapshot.completed+=info.completed;}
        for(QuestCatalog.Quest q:catalog.quests(snapshot.branch)){QuestSnapshot.Entry entry=new QuestSnapshot.Entry();entry.quest=q;entry.complete=progress.completed(q.id);entry.available=entry.complete||progress.available(q);entry.claimed=Rewards.claimed(player,q.id);
            for(QuestCatalog.Objective o:q.objectives){QuestSnapshot.ObjectiveInfo info=new QuestSnapshot.ObjectiveInfo();info.objective=o;info.amount=entry.complete?o.count:Math.min(o.count,progress.amount(q.id,o.id));info.missing=!StackUtil.available(o);entry.objectives.add(info);entry.missingItem|=info.missing;}entry.amount=entry.objectives.get(0).amount;
            for(String parent:q.requires){QuestCatalog.Quest p=catalog.find(parent);QuestSnapshot.Link link=new QuestSnapshot.Link();link.id=p.id;link.branch=p.branch;link.title=p.title;link.titleRu=p.titleRu;link.complete=progress.completed(p.id);entry.parents.add(link);}snapshot.entries.add(entry);}
        return snapshot;}
    void track(EntityPlayerMP p,String id){QuestData data=QuestData.get(p.getServerWorld());QuestProgress progress=data.progress(p.getUniqueID());if(!id.isEmpty()&&store.catalog().find(id)==null)throw new IllegalArgumentException("Unknown quest");if(progress.track(id))data.markDirty();}
    void claim(EntityPlayerMP p,String id){QuestCatalog.Quest q=store.catalog().find(id);if(!eligible(p)||q==null||!refresh(p).completed(id))throw new IllegalArgumentException("Quest not completed");Rewards.claim(p,q);}
}
