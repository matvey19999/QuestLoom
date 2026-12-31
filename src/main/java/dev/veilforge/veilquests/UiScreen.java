package dev.veilforge.veilquests;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import java.util.List;

abstract class UiScreen extends GuiScreen {
    static final int VW=720,VH=440;
    static final int TEXT=0xE4EEF1,MUTED=0xA4BBC5,TEAL=0x79D4C6,GOLD=0xE8BD7F,LOCKED=0x8498A5;
    static final ResourceLocation ATLAS=new ResourceLocation("veilquests","textures/gui/interface.png");
    float scale,originX,originY;
    @Override public void initGui(){scale=Math.min(width/(float)VW,height/(float)VH);originX=(width-VW*scale)/2;originY=(height-VH*scale)/2;}
    int virtualWidth(){return VW;} int virtualHeight(){return VH;}
    ItemStack ingredientAt(int rawX,int rawY){return ItemStack.EMPTY;}
    boolean ru(){return mc.gameSettings.language.startsWith("ru");}
    String l(String en,String russian){return ru()?russian:en;}
    int vx(int mouse){return (int)((mouse-originX)/scale);}
    int vy(int mouse){return (int)((mouse-originY)/scale);}
    void begin(){drawDefaultBackground();GlStateManager.pushMatrix();GlStateManager.translate(originX,originY,0);GlStateManager.scale(scale,scale,1);}
    void end(){GlStateManager.popMatrix();}
    boolean hit(int x,int y,int left,int top,int w,int h){return x>=left&&x<left+w&&y>=top&&y<top+h;}
    void round(int x,int y,int w,int h,int color){UiSkin.fill(x,y,w,h,color);}
    void panel(int x,int y,int w,int h,int fill,int edge){UiSkin.panel(x,y,w,h,fill,edge);}
    void button(int x,int y,int w,int h,String text,boolean active){panel(x,y,w,h,active?0xFF34535B:0xFF2A3944,active?0xFF63B9BC:0xFF526674);center(text,x,y+Math.max(1,(h-12)/2),w,active?TEAL:TEXT);}
    float fontFactor(){return 1;}
    int textWidth(String text){return (int)Math.ceil(UiFont.width(text));}
    void txt(String text,int x,int y,int color){UiFont.draw(text,x,y,color,false,1);}
    void bold(String text,int x,int y,int color){UiFont.draw(text,x,y,color,true,1);}
    void small(String text,int x,int y,int color){UiFont.draw(text,x,y,color,false,.88f);}
    String boldTrim(String t,int width){if(UiFont.width(t,true)<=width)return t;return UiFont.trim(t,Math.max(1,width-(int)Math.ceil(UiFont.width("…",true))),true)+"…";}
    void boldCenter(String text,int x,int y,int w,int color){String t=boldTrim(text,w-4);bold(t,x+(w-(int)Math.ceil(UiFont.width(t,true)))/2,y,color);}
    final void scrollbar(int x,int y,int h,int scroll,int max){if(max<=0||h<=0)return;drawRect(x,y,x+2,y+h,0xFF405662);int bar=Math.min(h,Math.max(14,h*h/(h+max)));int offset=(h-bar)*scroll/max;drawRect(x,y+offset,x+2,y+offset+bar,0xFF829DA8);}
    void title(String text,int x,int y,int color){UiFont.draw(text,x,y,color,true,1.35f);}
    void center(String text,int x,int y,int w,int color){String t=trim(text,w-4);txt(t,x+(w-textWidth(t))/2,y,color);}
    String trimRaw(String t,int width){return UiFont.trim(t,Math.max(1,width));}
    String trim(String t,int width){if(textWidth(t)<=width)return t;return trimRaw(t,Math.max(1,width-textWidth("…")))+"…";}
    int wrap(String text,int x,int y,int width,int color,int max){List<String> lines=UiFont.wrap(text,width);for(int i=0;i<Math.min(lines.size(),max);i++)txt(i==max-1&&lines.size()>max?trim(lines.get(i)+"…",width):lines.get(i),x,y+i*12,color);return y+Math.min(lines.size(),max)*12;}
    void itemTooltip(ItemStack stack,int rawX,int rawY){itemTooltip(stack,rawX,rawY,false);}
    void itemTooltip(ItemStack stack,int rawX,int rawY,boolean recipeClicks){
        if(stack.isEmpty())return;
        String name=StackUtil.displayName(stack,"");
        String id=stack.getItem().getRegistryName()==null?"":stack.getItem().getRegistryName().toString();
        String hint=JeiBridge.available()&&!ingredientAt(rawX,rawY).isEmpty()
                ? (recipeClicks?l("JEI: left click recipes · right click uses","JEI: ЛКМ рецепты · ПКМ применения")
                :l("JEI: recipe / uses shortcuts","JEI: клавиши рецептов / применений")):"";
        List<String> lines=UiFont.wrap(name,246);
        int extra=(lines.size()-1)*12;
        int h=(hint.isEmpty()?34:47)+extra;
        int w=Math.min(260,Math.max(Math.max(textWidth(name),textWidth(id)),textWidth(hint))+14);
        int x=Math.min(virtualWidth()-w-5,vx(rawX)+9),y=Math.min(virtualHeight()-h-5,vy(rawY)+9);
        GlStateManager.pushMatrix();GlStateManager.translate(originX,originY,500);GlStateManager.scale(scale,scale,1);GlStateManager.disableDepth();
        panel(x,y,w,h,0xF222293A,0xFF8A76B3); 
        for(int i=0;i<lines.size();i++)txt(lines.get(i),x+7,y+5+i*12,TEXT);
        txt(trim(id,w-14),x+7,y+19+extra,MUTED);
        if(!hint.isEmpty())small(trim(hint,w-14),x+7,y+32+extra,TEAL);
        GlStateManager.popMatrix();
    }
    void item(QuestCatalog.StackRef ref,float x,float y,float size){item(StackUtil.resolve(ref),x,y,size);}
    void item(ItemStack stack,float x,float y,float size){if(stack.isEmpty()){center("?",(int)x,(int)y,(int)size,LOCKED);return;}GlStateManager.pushMatrix();GlStateManager.translate(x,y,0);GlStateManager.scale(size/16,size/16,1);GlStateManager.enableDepth();RenderHelper.enableGUIStandardItemLighting();mc.getRenderItem().renderItemAndEffectIntoGUI(stack,0,0);RenderHelper.disableStandardItemLighting();GlStateManager.disableDepth();GlStateManager.popMatrix();GlStateManager.color(1,1,1,1);}
    void progressBar(int x,int y,int w,int amount,int total){round(x,y,w,5,0xFF425762);if(total>0&&amount>0)round(x,y,Math.max(2,w*Math.min(amount,total)/total),5,0xFF63C7B9);}
    void clip(int x,int y,int w,int h){float rx=(originX+x*scale)*mc.displayWidth/width,ry=(originY+y*scale)*mc.displayHeight/height;float rw=w*scale*mc.displayWidth/width,rh=h*scale*mc.displayHeight/height;GL11.glEnable(GL11.GL_SCISSOR_TEST);GL11.glScissor((int)rx,(int)(mc.displayHeight-ry-rh),(int)Math.ceil(rw),(int)Math.ceil(rh));}
    void unclip(){GL11.glDisable(GL11.GL_SCISSOR_TEST);}
    void glyph(int state,int x,int y,int size){UiSkin.glyph(state,x,y,size);}
    @Override public boolean doesGuiPauseGame(){return false;}
}
