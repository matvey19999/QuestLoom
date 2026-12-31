package dev.veilforge.veilquests;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.FontRenderer;

/** Retains Minecraft keyboard editing while drawing text at integer physical pixels. */
final class CrispField extends GuiTextField {
    private final UiScreen ui;private final FontRenderer font;private final int left,top,w,h;private boolean enabled=true,search;private int start;
    void setSearch(boolean search){this.search=search;}
    CrispField(UiScreen ui,int id,FontRenderer font,int x,int y,int w,int h){super(id,font,x,y,w,h);this.ui=ui;this.font=font;left=x;top=y;this.w=w;this.h=h;}
    @Override public void setEnabled(boolean enabled){this.enabled=enabled;super.setEnabled(enabled);}
    @Override public void drawTextBox(){ui.panel(left,top,w,h,0xFF1C2A34,isFocused()?0xFF69C7C5:0xFF536B79);String text=getText();int cursor=getCursorPosition();start=Math.min(start,text.length());if(cursor<start)start=cursor;
        int margin=search?18:5;if(search)UiSkin.glyph(5,left+4,top+4,12);int room=w-margin-5;while(start<cursor&&ui.textWidth(text.substring(start,cursor))>room)start++;if(!isFocused())start=0;
        String visible=ui.trimRaw(text.substring(start),room);int end=start+visible.length();int y=top+Math.max(2,(h-(int)(9*ui.fontFactor()))/2);
        int selection=Math.max(start,Math.min(end,getSelectionEnd())),caret=Math.max(start,Math.min(end,cursor));if(selection!=caret){int a=left+margin+ui.textWidth(text.substring(start,Math.min(selection,caret))),b=left+margin+ui.textWidth(text.substring(start,Math.max(selection,caret)));net.minecraft.client.gui.Gui.drawRect(a,y,b,y+Math.max(8,(int)(10*ui.fontFactor())),0xFF375E69);}
        ui.txt(visible,left+margin,y,enabled?UiScreen.TEXT:UiScreen.MUTED);if(isFocused()&&enabled&&System.currentTimeMillis()/500%2==0){int cx=left+margin+ui.textWidth(text.substring(start,caret));net.minecraft.client.gui.Gui.drawRect(cx,y,cx+1,y+Math.max(8,(int)(10*ui.fontFactor())),UiScreen.TEAL|0xFF000000);}}
    @Override public boolean mouseClicked(int x,int y,int button){boolean handled=super.mouseClicked(x,y,button);if(isFocused()&&enabled&&button==0){int pos=Math.max(0,(int)((x-left-(search?18:5))/ui.fontFactor()));String visible=getText().substring(Math.min(start,getText().length()));setCursorPosition(Math.min(getText().length(),start+ui.trimRaw(visible,pos).length()));}return handled;}
}
