package dev.veilforge.veilquests;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import java.io.IOException;
import java.util.*;
import java.util.function.Consumer;

final class ItemPicker extends UiScreen {
    private static final int COLS=8,ROWS=6,CELL=36,X=87,Y=137;
    private final net.minecraft.client.gui.GuiScreen parent;private final Consumer<ItemStack> onChoose;
    private final List<IconEntry> all=new ArrayList<>(),filtered=new ArrayList<>();private final List<String> mods=new ArrayList<>();
    private GuiTextField search;private String mod="";private int scroll,modPage;private IconEntry selected;
    private static final class IconEntry{final ItemStack stack;final String name,id,mod;IconEntry(ItemStack stack){this.stack=stack;id=stack.getItem().getRegistryName().toString();mod=stack.getItem().getRegistryName().getResourceDomain();name=StackUtil.displayName(stack,id);}}
    ItemPicker(net.minecraft.client.gui.GuiScreen parent,Consumer<ItemStack> onChoose){this.parent=parent;this.onChoose=onChoose;}
    @Override public void initGui(){String query=search==null?"":search.getText();int previousScroll=scroll;super.initGui();Keyboard.enableRepeatEvents(true);search=new CrispField(this,1,fontRenderer,87,76,300,19);((CrispField)search).setSearch(true);search.setMaxStringLength(100);search.setText(query);if(all.isEmpty())load();filter();scroll=Math.min(previousScroll,maxScroll());}
    private void load(){Set<String> uniqueMods=new TreeSet<>();for(Item item:ForgeRegistries.ITEMS.getValuesCollection()){try{NonNullList<ItemStack> stacks=NonNullList.create();item.getSubItems(CreativeTabs.SEARCH,stacks);for(ItemStack stack:stacks){if(!stack.isEmpty()&&stack.getItem().getRegistryName()!=null){ItemStack icon=stack.copy();icon.setCount(1);IconEntry e=new IconEntry(icon);all.add(e);uniqueMods.add(e.mod);}}}catch(RuntimeException ex){VeilQuests.LOG.debug("Unable to enumerate creative item {}",item.getRegistryName(),ex);}}
        all.sort(Comparator.comparing((IconEntry e)->e.mod).thenComparing(e->e.name.toLowerCase(Locale.ROOT)).thenComparingInt(e->e.stack.getMetadata()));mods.addAll(uniqueMods);}
    private void filter(){String query=search.getText().toLowerCase(Locale.ROOT);filtered.clear();for(IconEntry e:all)if((mod.isEmpty()||e.mod.equals(mod))&&(query.isEmpty()||e.name.toLowerCase(Locale.ROOT).contains(query)||e.id.contains(query)))filtered.add(e);scroll=0;}
    private int maxScroll(){return Math.max(0,(filtered.size()+COLS-1)/COLS-ROWS);}
    @Override ItemStack ingredientAt(int rawX,int rawY){
        if(search==null||search.isFocused())return ItemStack.EMPTY;
        int x=vx(rawX),y=vy(rawY);
        if(hit(x,y,X,Y,COLS*CELL,ROWS*CELL)){
            int col=(x-X)/CELL,row=(y-Y)/CELL,index=(row+scroll)*COLS+col;
            if(index<filtered.size()&&hit(x,y,X+col*CELL,Y+row*CELL,32,32))return filtered.get(index).stack;
        }
        if(selected!=null&&hit(x,y,482,113,70,70))return selected.stack;
        return ItemStack.EMPTY;
    }
    @Override public void drawScreen(int rawX,int rawY,float partial){int mx=vx(rawX),my=vy(rawY);ItemStack tip=ItemStack.EMPTY;begin();panel(59,35,602,370,0xF5283843,0xFF708B98);title(l("Choose icon","Выбор иконки"),85,46,TEXT);search.drawTextBox();if(search.getText().isEmpty()&&!search.isFocused())txt(l("Search item or ID...","Поиск предмета или ID..."),105,80,MUTED);
        button(87,103,34,21,l("All","Все"),mod.isEmpty());for(int i=0;i<4;i++){int index=modPage*4+i;if(index<mods.size())button(125+i*60,103,57,21,mods.get(index),mod.equals(mods.get(index)));}button(369,103,20,21,"›",false);
        panel(81,131,306,225,0xFF1E2B35,0xFF526D7A);for(int row=0;row<ROWS;row++)for(int col=0;col<COLS;col++){int index=(scroll+row)*COLS+col;int x=X+col*CELL,y=Y+row*CELL;if(index>=filtered.size())continue;IconEntry e=filtered.get(index);panel(x,y,32,32,selected==e?0xFF443755:0xFF293B45,selected==e?0xFFC9A7E8:0xFF4C6674);item(e.stack,x+5,y+5,22);if(hit(mx,my,x,y,32,32))tip=e.stack;}if(maxScroll()>0){drawRect(377,137,380,351,0xFF405662);int bar=Math.max(16,214*ROWS/(maxScroll()+ROWS));int offset=(214-bar)*scroll/maxScroll();drawRect(377,137+offset,380,137+offset+bar,0xFF8DA8B4);}
        panel(400,76,235,280,0xFF223640,0xFF526D7A);bold(l("PREVIEW","ПРЕДПРОСМОТР"),414,88,MUTED);panel(482,113,70,70,0xFF3B314D,0xFFAD91D0);if(selected!=null){item(selected.stack,495,126,44);center(selected.name,408,196,219,TEXT);center(selected.mod,408,211,219,MUTED);wrap(selected.id,413,239,210,MUTED,3);txt(l("Variant","Вариант")+": "+selected.stack.getMetadata(),413,283,MUTED);panel(413,306,207,35,0xFF30424D,0xFF647E8B);item(selected.stack,422,310,25);txt(trim(selected.name,160),454,319,TEXT);}else center(l("Choose an item","Выберите предмет"),408,196,219,MUTED);
        txt(filtered.size()+" "+l("items","предметов"),87,370,MUTED);button(400,369,106,23,l("Cancel","Отмена"),false);button(512,369,123,23,l("Apply","Применить"),selected!=null);end();if(!tip.isEmpty())itemTooltip(tip,rawX,rawY);}
    @Override protected void mouseClicked(int mx,int my,int b)throws IOException{int x=vx(mx),y=vy(my);search.mouseClicked(x,y,b);if(b!=0)return;if(hit(x,y,87,103,34,21)){mod="";filter();return;}for(int i=0;i<4;i++)if(hit(x,y,125+i*60,103,57,21)&&modPage*4+i<mods.size()){mod=mods.get(modPage*4+i);filter();return;}if(hit(x,y,369,103,20,21)){modPage=(modPage+1)%Math.max(1,(mods.size()+3)/4);return;}if(hit(x,y,X,Y,COLS*CELL,ROWS*CELL)){int col=(x-X)/CELL,row=(y-Y)/CELL,index=(row+scroll)*COLS+col;if(index<filtered.size())selected=filtered.get(index);return;}if(hit(x,y,400,369,106,23)){mc.displayGuiScreen(parent);return;}if(hit(x,y,512,369,123,23)&&selected!=null){onChoose.accept(selected.stack.copy());mc.displayGuiScreen(parent);}}
    @Override public void handleMouseInput()throws IOException{super.handleMouseInput();int wheel=Mouse.getEventDWheel();if(wheel!=0)scroll=Math.max(0,Math.min(maxScroll(),scroll+(wheel>0?-1:1)));}
    @Override protected void keyTyped(char c,int key)throws IOException{if(key==Keyboard.KEY_ESCAPE){mc.displayGuiScreen(parent);return;}if(search.textboxKeyTyped(c,key)){filter();return;}super.keyTyped(c,key);}
    @Override public void updateScreen(){search.updateCursorCounter();}
    @Override public void onGuiClosed(){Keyboard.enableRepeatEvents(false);super.onGuiClosed();}
}
