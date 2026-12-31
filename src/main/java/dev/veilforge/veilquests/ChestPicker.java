package dev.veilforge.veilquests;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;
import java.io.IOException;
import java.util.function.Consumer;

/** Select a quest reward. The editor commits it through the normal server-side edit flow. */
final class ChestPicker extends UiScreen {
    private static final int COLS=8, WIDTH=83, HEIGHT=92;
    private static final int[] TONES={GOLD,TEAL,0xFFD8B6FA,0xFF91DDF5};
    private static final int PAGE=32;
    private int page;
    private int pages(){return (LootChest.ALL.size()+PAGE-1)/PAGE;}
    private final GuiScreen parent;
    private final Consumer<ItemStack> choose;
    ChestPicker(GuiScreen parent,Consumer<ItemStack> choose){this.parent=parent;this.choose=choose;}
    private int x(int i){return 14+(i%COLS)*87;}
    private int y(int i){return 45+(i%PAGE/COLS)*96;}
    private int locate(int mx,int my){
        for(int i=page*PAGE;i<Math.min((page+1)*PAGE,LootChest.ALL.size());i++)if(hit(mx,my,x(i),y(i),WIDTH,HEIGHT))return i;
        return -1;
    }
    private void label(String text,int left,int top){
        float width=UiFont.width(text,true);
        float size=Math.min(.91f,(WIDTH-8)/Math.max(1f,width));
        UiFont.draw(text,left+(WIDTH-size*width)/2,top+77-5*size,TEXT,true,size);
    }
    @Override public void drawScreen(int rawX,int rawY,float partial){
        int hover=locate(vx(rawX),vy(rawY));
        begin();
        panel(4,4,712,432,0xFF15232D,0xFF405662);
        title(l("Loot chests","Сундуки наград"),16,15,TEXT);
        txt(l("Choose a chest to add it to the rewards","Выберите сундук, чтобы добавить его в награды"),187,18,MUTED);
        if(pages()>1){
            button(482,12,30,22,"<",page>0);
            center((page+1)+" / "+pages(),514,17,60,TEXT);
            button(576,12,30,22,">",page+1<pages());
        }
        button(618,12,85,22,l("Back","Назад"),false);
        for(int i=page*PAGE;i<Math.min((page+1)*PAGE,LootChest.ALL.size());i++){
            int left=x(i),top=y(i),tone=TONES[i%PAGE/COLS];
            panel(left,top,WIDTH,HEIGHT,i==hover?0xFF304B56:0xFF22333E,i==hover?tone:0xFF415D6B);
            ItemStack stack=new ItemStack(LootChest.ALL.get(i));
            small(i<9?"0"+(i+1):Integer.toString(i+1),left+4,top+3,tone);
            clip(left+1,top+3,WIDTH-2,59);
            item(stack,left+14,top+6,55);
            unclip();
            drawRect(left+7,top+64,left+WIDTH-7,top+65,0xFF38505C);
            String name=StackUtil.displayName(stack,LootChest.ALL.get(i).key);
            if(i<PAGE&&name.startsWith("Сундук «")&&name.endsWith("»"))name=name.substring("Сундук «".length(),name.length()-1);
            if(i<PAGE&&name.endsWith(" Loot Chest"))name=name.substring(0,name.length()-" Loot Chest".length());
            label(name,left,top);
        }
        end();
    }
    @Override protected void mouseClicked(int rawX,int rawY,int button){
        if(button!=0)return;
        int mx=vx(rawX),my=vy(rawY),i=locate(mx,my);
        if(page>0&&hit(mx,my,482,12,30,22)){page--;return;}
        if(page+1<pages()&&hit(mx,my,576,12,30,22)){page++;return;}
        if(i>=0)choose.accept(new ItemStack(LootChest.ALL.get(i)));
        if(i>=0||hit(mx,my,618,12,85,22))mc.displayGuiScreen(parent);
    }
    @Override protected void keyTyped(char c,int key)throws IOException{
        if(key==Keyboard.KEY_ESCAPE)mc.displayGuiScreen(parent);
        else super.keyTyped(c,key);
    }
}
