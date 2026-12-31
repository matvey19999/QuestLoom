package dev.veilforge.veilquests;

import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import java.io.IOException;
import java.util.*;

/** Select prerequisites from the server's ordinary branch snapshots. */
final class DependencyPicker extends UiScreen {
    private static final int BRANCH_X=64,BRANCH_Y=111,BRANCH_W=181,BRANCH_ROW=30,BRANCH_ROWS=8;
    private static final int QUEST_X=255,QUEST_Y=111,QUEST_W=397,CARD_W=191,CARD_H=46,CARD_STEP=49,QUEST_ROWS=5;
    private final EditScreen parent;
    private final String ownId;
    private final DependencySelection selection;
    private QuestSnapshot snapshot;
    private String requestedBranch;
    private GuiTextField branchSearch,questSearch;
    private final List<QuestSnapshot.BranchInfo> branches=new ArrayList<>();
    private final List<QuestSnapshot.Entry> quests=new ArrayList<>();
    private int branchScroll,questScroll;
    private boolean loading,selectedOnly;
    private String notice="";

    DependencyPicker(EditScreen parent,QuestSnapshot initial,String ownId,Collection<String> existing){
        this.parent=parent;this.snapshot=initial;this.ownId=ownId;this.requestedBranch=initial.branch;this.selection=new DependencySelection(ownId,existing);
    }
    @Override public void initGui(){
        super.initGui();Keyboard.enableRepeatEvents(true);
        String b=branchSearch==null?"":branchSearch.getText(),q=questSearch==null?"":questSearch.getText();
        branchSearch=new CrispField(this,1,fontRenderer,BRANCH_X,83,BRANCH_W,20);((CrispField)branchSearch).setSearch(true);branchSearch.setMaxStringLength(64);branchSearch.setText(b);
        questSearch=new CrispField(this,2,fontRenderer,QUEST_X,83,QUEST_W,20);((CrispField)questSearch).setSearch(true);questSearch.setMaxStringLength(100);questSearch.setText(q);filter();
    }
    void accept(QuestSnapshot update){
        if(!requestedBranch.equals(update.branch)){
            if(update.branches.stream().anyMatch(b->b.branch.id.equals(requestedBranch)))return;
            requestedBranch=update.branch;
        }
        snapshot=update;loading=false;notice="";filter();
    }
    private boolean matches(String query,String... values){
        for(String value:values)if(value!=null&&value.toLowerCase(Locale.ROOT).contains(query))return true;
        return false;
    }
    private void filter(){
        if(branchSearch==null||questSearch==null)return;
        String b=branchSearch.getText().trim().toLowerCase(Locale.ROOT),q=questSearch.getText().trim().toLowerCase(Locale.ROOT);
        branches.clear();quests.clear();
        for(QuestSnapshot.BranchInfo info:snapshot.branches)if(matches(b,info.branch.id,info.branch.title,info.branch.titleRu,info.branch.groupName,info.branch.groupNameRu))branches.add(info);
        if(!loading)for(QuestSnapshot.Entry entry:snapshot.entries){QuestCatalog.Quest task=entry.quest;if(!task.id.equals(ownId)&&(!selectedOnly||selection.contains(task.id))&&matches(q,task.id,task.title,task.titleRu,task.displayIcon().item))quests.add(entry);}
        branchScroll=Math.min(branchScroll,Math.max(0,branches.size()-BRANCH_ROWS));questScroll=Math.min(questScroll,Math.max(0,(quests.size()+1)/2-QUEST_ROWS));
    }
    private void switchBranch(String id){
        if(id.equals(requestedBranch))return;
        requestedBranch=id;loading=true;questScroll=0;notice="";filter();QuestNetwork.browse(id);
    }
    private String selectedBranchTitle(){for(QuestSnapshot.BranchInfo info:snapshot.branches)if(info.branch.id.equals(requestedBranch))return info.branch.title(ru());return requestedBranch;}
    @Override public void drawScreen(int rawX,int rawY,float partial){
        int mx=vx(rawX),my=vy(rawY);String hoveredId="",hoveredTitle="";begin();
        panel(43,17,634,407,0xF5263540,0xFF698590);title(l("Choose prerequisites","Выбор зависимостей"),63,29,TEXT);
        txt(l("Select quests to complete before this one","Отметьте квесты, которые нужно выполнить раньше"),63,47,MUTED);
        bold(l("BRANCHES","ВЕТКИ"),BRANCH_X,67,MUTED);bold(boldTrim(selectedBranchTitle(),QUEST_W),QUEST_X,67,MUTED);
        branchSearch.drawTextBox();questSearch.drawTextBox();
        if(branchSearch.getText().isEmpty()&&!branchSearch.isFocused())txt(l("Search branch...","Поиск ветки..."),BRANCH_X+19,87,MUTED);
        if(questSearch.getText().isEmpty()&&!questSearch.isFocused())txt(l("Search quest, item or ID...","Поиск квеста, предмета или ID..."),QUEST_X+19,87,MUTED);
        panel(BRANCH_X,QUEST_Y,BRANCH_W,246,0xFF1F303A,0xFF4F6A78);panel(QUEST_X,QUEST_Y,QUEST_W,246,0xFF1F303A,0xFF4F6A78);
        for(int row=0;row<BRANCH_ROWS&&branchScroll+row<branches.size();row++){
            QuestCatalog.Branch b=branches.get(branchScroll+row).branch;int y=BRANCH_Y+3+row*BRANCH_ROW;boolean active=b.id.equals(requestedBranch);
            panel(BRANCH_X+4,y,BRANCH_W-12,27,active?0xFF34535B:0xFF293C47,active?0xFF68C4C5:0xFF4A6370);
            item(b.icon,BRANCH_X+8,y+4,20);bold(boldTrim(b.title(ru()),BRANCH_W-45),BRANCH_X+33,y+7,TEXT);
            if(hit(mx,my,BRANCH_X+4,y,BRANCH_W-12,27)){hoveredTitle=b.title(ru());hoveredId=b.id;}
        }
        if(loading)center(l("Loading quests...","Загрузка квестов..."),QUEST_X,218,QUEST_W,MUTED);
        else if(quests.isEmpty())center(l("No matching quests","Нет подходящих квестов"),QUEST_X,218,QUEST_W,MUTED);
        for(int row=0;row<QUEST_ROWS;row++)for(int col=0;col<2;col++){
            int index=(questScroll+row)*2+col;if(index>=quests.size())continue;
            QuestCatalog.Quest q=quests.get(index).quest;int x=QUEST_X+4+col*194,y=QUEST_Y+3+row*CARD_STEP;boolean checked=selection.contains(q.id);
            panel(x,y,CARD_W,CARD_H,checked?0xFF34535B:0xFF293C47,checked?0xFF68C4C5:0xFF4A6370);
            panel(x+5,y+7,31,31,0xFF213039,checked?0xFF68C4C5:0xFF4F6A78);item(q.displayIcon(),x+10,y+12,21);
            float size=.88f;List<String> lines=UiFont.wrap(q.title(ru()),(int)(128/size),true);
            while(lines.size()*12*size>34){size*=.9f;lines=UiFont.wrap(q.title(ru()),(int)(128/size),true);}
            float titleY=y+(CARD_H-lines.size()*12*size)/2;
            for(String line:lines){UiFont.draw(line,x+42,titleY,TEXT,true,size);titleY+=12*size;}
            if(checked)glyph(0,x+CARD_W-15,y+4,11);
            if(hit(mx,my,x,y,CARD_W,CARD_H)){hoveredTitle=q.title(ru());hoveredId=q.id;}
        }
        scrollbar(BRANCH_X+BRANCH_W-5,BRANCH_Y+4,238,branchScroll,Math.max(0,branches.size()-BRANCH_ROWS),BRANCH_ROWS);
        scrollbar(QUEST_X+QUEST_W-4,QUEST_Y+4,238,questScroll,Math.max(0,(quests.size()+1)/2-QUEST_ROWS),QUEST_ROWS);
        if(!notice.isEmpty())txt(trim(notice,586),64,360,GOLD);
        else if(!hoveredId.isEmpty())small(trim(hoveredTitle+" · ID: "+hoveredId,586),64,360,MUTED);
        else small(l("Selection is retained when changing branches","Выбранные квесты сохраняются при смене ветки"),64,360,MUTED);
        bold(l("Selected","Выбрано")+" "+selection.size()+" / "+DependencySelection.LIMIT,64,390,TEAL);
        button(181,384,113,24,l("Selected only","Отмеченные"),selectedOnly);button(299,384,93,24,l("Clear","Снять все"),false);
        button(398,384,120,24,l("Cancel","Отмена"),false);button(524,384,128,24,l("Apply","Применить"),true);end();
    }
    private void scrollbar(int x,int y,int h,int scroll,int max,int visible){if(max<=0)return;drawRect(x,y,x+2,y+h,0xFF405662);int bar=Math.max(14,h*visible/(max+visible)),offset=(h-bar)*scroll/max;drawRect(x,y+offset,x+2,y+offset+bar,0xFF8DA8B4);}
    @Override protected void mouseClicked(int rawX,int rawY,int button)throws IOException{
        int x=vx(rawX),y=vy(rawY);branchSearch.mouseClicked(x,y,button);questSearch.mouseClicked(x,y,button);if(button!=0)return;
        if(hit(x,y,398,384,120,24)){mc.displayGuiScreen(parent);return;}
        if(hit(x,y,524,384,128,24)){parent.setDependencies(selection.ids());mc.displayGuiScreen(parent);return;}
        if(hit(x,y,181,384,113,24)){selectedOnly=!selectedOnly;questScroll=0;filter();return;}
        if(hit(x,y,299,384,93,24)){selection.clear();notice="";filter();return;}
        for(int row=0;row<BRANCH_ROWS&&branchScroll+row<branches.size();row++)if(hit(x,y,BRANCH_X+4,BRANCH_Y+3+row*BRANCH_ROW,BRANCH_W-12,27)){switchBranch(branches.get(branchScroll+row).branch.id);return;}
        if(loading)return;
        for(int row=0;row<QUEST_ROWS;row++)for(int col=0;col<2;col++){
            int i=(questScroll+row)*2+col;if(i>=quests.size())continue;
            if(hit(x,y,QUEST_X+4+col*194,QUEST_Y+3+row*CARD_STEP,CARD_W,CARD_H)){
                DependencySelection.Result result=selection.toggle(quests.get(i).quest.id);
                notice=result==DependencySelection.Result.LIMIT?l("Maximum 12 prerequisites","Можно выбрать до 12 зависимостей"):"";if(selectedOnly)filter();return;
            }
        }
    }
    @Override public void handleMouseInput()throws IOException{
        super.handleMouseInput();int wheel=Mouse.getEventDWheel();if(wheel==0)return;
        int x=vx(Mouse.getEventX()*width/mc.displayWidth),y=vy(height-Mouse.getEventY()*height/mc.displayHeight-1),delta=wheel>0?-1:1;
        if(hit(x,y,BRANCH_X,BRANCH_Y,BRANCH_W,246))branchScroll=Math.max(0,Math.min(Math.max(0,branches.size()-BRANCH_ROWS),branchScroll+delta));
        else if(hit(x,y,QUEST_X,QUEST_Y,QUEST_W,246))questScroll=Math.max(0,Math.min(Math.max(0,(quests.size()+1)/2-QUEST_ROWS),questScroll+delta));
    }
    @Override protected void keyTyped(char c,int key)throws IOException{
        if(key==Keyboard.KEY_ESCAPE){mc.displayGuiScreen(parent);return;}
        if(branchSearch.isFocused()&&branchSearch.textboxKeyTyped(c,key)){branchScroll=0;filter();return;}
        if(questSearch.isFocused()&&questSearch.textboxKeyTyped(c,key)){questScroll=0;filter();return;}
        super.keyTyped(c,key);
    }
    @Override public void updateScreen(){branchSearch.updateCursorCounter();questSearch.updateCursorCounter();}
    @Override public void onGuiClosed(){Keyboard.enableRepeatEvents(false);super.onGuiClosed();}
}
