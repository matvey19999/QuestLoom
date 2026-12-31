package dev.veilforge.veilquests;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
@SideOnly(Side.CLIENT)
public final class ClientProxy extends CommonProxy {
    private static final KeyBinding OPEN_KEY=new KeyBinding("key.veilquests.open",Keyboard.KEY_GRAVE,"key.categories.veilquests");
    @Override public boolean russian(){return Minecraft.getMinecraft().gameSettings.language.startsWith("ru");}
    @Override public String questBookName(){
        String key="item.veilquests.quest_book.name";
        String name=net.minecraft.client.resources.I18n.format(key);
        if(!key.equals(name))return name;
        return Minecraft.getMinecraft().gameSettings.language.startsWith("ru")?"Книга заданий":"Quest Book";
    }
    static String openKeyName(){return OPEN_KEY.getKeyCode()==Keyboard.KEY_GRAVE&&Minecraft.getMinecraft().gameSettings.language.startsWith("ru")?"Ё":net.minecraft.client.settings.GameSettings.getKeyDisplayString(OPEN_KEY.getKeyCode());}
    private QuestSnapshot current;private net.minecraft.client.multiplayer.WorldClient world;private int ticks;
    @Override public void register(){ClientRegistry.registerKeyBinding(OPEN_KEY);MinecraftForge.EVENT_BUS.register(this);net.minecraft.client.resources.IResourceManager resources=Minecraft.getMinecraft().getResourceManager();if(resources instanceof net.minecraft.client.resources.IReloadableResourceManager)((net.minecraft.client.resources.IReloadableResourceManager)resources).registerReloadListener(manager->QuestLocalization.clear());}
    @SubscribeEvent public void onTick(TickEvent.ClientTickEvent e){if(e.phase!=TickEvent.Phase.END)return;Minecraft mc=Minecraft.getMinecraft();if(world!=mc.world){world=mc.world;current=null;if(world!=null)QuestLocalization.dictionary();}
        if(mc.player==null)return;if(OPEN_KEY.isPressed()&&mc.currentScreen==null)QuestNetwork.view(current==null?"":current.branch,false);
        if(mc.currentScreen==null&&current!=null&&current.trackedCount>0&&++ticks%100==0)QuestNetwork.view(current.branch,true);}
    @Override public void open(QuestSnapshot snapshot){Minecraft mc=Minecraft.getMinecraft();mc.addScheduledTask(()->{
        if(snapshot.browse){if(mc.currentScreen instanceof DependencyPicker)((DependencyPicker)mc.currentScreen).accept(snapshot);return;}
        current=snapshot;
        if(mc.currentScreen instanceof QuestScreen)((QuestScreen)mc.currentScreen).accept(snapshot);
        else if(mc.currentScreen instanceof QuestDetailScreen)((QuestDetailScreen)mc.currentScreen).accept(snapshot);
        else if(mc.currentScreen instanceof EditScreen)((EditScreen)mc.currentScreen).accept(snapshot);
        else if(mc.currentScreen instanceof DependencyPicker)return;
        else if(snapshot.show)mc.displayGuiScreen(new QuestScreen(snapshot));
    });}
    @SubscribeEvent public void hud(RenderGameOverlayEvent.Post e){Minecraft mc=Minecraft.getMinecraft();if(e.getType()!=RenderGameOverlayEvent.ElementType.ALL||mc.currentScreen!=null||mc.gameSettings.hideGUI||current==null||current.trackedCount<=0||current.trackedAmount>=current.trackedCount)return;
        String title=mc.gameSettings.language.startsWith("ru")?current.trackedTitleRu:current.trackedTitle;String line=title+"  "+current.trackedAmount+" / "+current.trackedCount;int w=mc.fontRenderer.getStringWidth(line)+14;net.minecraft.client.gui.Gui.drawRect(7,7,7+w,22,0xCC202D36);net.minecraft.client.gui.Gui.drawRect(7,7,9,22,0xFF62C6B9);mc.fontRenderer.drawStringWithShadow(line,14,11,0xE2F2F1);}
}
