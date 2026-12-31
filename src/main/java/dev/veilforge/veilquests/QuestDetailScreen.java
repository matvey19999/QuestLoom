package dev.veilforge.veilquests;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import java.io.IOException;
import java.util.*;

/** Individual quest window with independent, scrollable task and reward columns. */
final class QuestDetailScreen extends UiScreen {
    private static final int X=103,Y=57,W=514,H=326,COLUMN_BOTTOM=333;
    private final QuestScreen parent;
    private String id;
    private int leftScroll,rightScroll,leftMax,rightMax,ticks,columnY=174,columnHeight=159;
    private final List<DependencyHit> links=new ArrayList<>();
    private final List<IngredientHit> ingredients=new ArrayList<>();

    private static final class DependencyHit {final QuestSnapshot.Link link;final int y,h;DependencyHit(QuestSnapshot.Link link,int y,int h){this.link=link;this.y=y;this.h=h;}}
    private static final class IngredientHit {final ItemStack stack;final int x,y,w,h;IngredientHit(ItemStack stack,int x,int y,int w,int h){this.stack=stack;this.x=x;this.y=y;this.w=w;this.h=h;}}
    private static final class ItemRow {
        final ItemStack stack;final List<String> name;final int height;final QuestSnapshot.ObjectiveInfo objective;final int rewardCount;
        ItemRow(QuestSnapshot.ObjectiveInfo info){objective=info;rewardCount=0;stack=StackUtil.objective(info.objective);name=UiFont.wrap(StackUtil.displayName(stack,info.objective.target),170,true);height=48+12*Math.max(0,name.size()-1);}
        ItemRow(QuestCatalog.Reward reward){objective=null;rewardCount=reward.count;stack=StackUtil.resolve(reward.stack);name=UiFont.wrap(StackUtil.displayName(stack,reward.stack.item),168,true);height=Math.max(48,24+12*name.size());}
    }

    QuestDetailScreen(QuestScreen parent,String id){this.parent=parent;this.id=id;}
    private QuestSnapshot.Entry entry(){for(QuestSnapshot.Entry e:parent.snapshot.entries)if(e.quest.id.equals(id))return e;return null;}

    @Override ItemStack ingredientAt(int rawX,int rawY){
        int x=vx(rawX),y=vy(rawY);
        if(y<columnY||y>=COLUMN_BOTTOM-3)return ItemStack.EMPTY;
        for(IngredientHit ingredient:ingredients)if(hit(x,y,ingredient.x,ingredient.y,ingredient.w,ingredient.h))return ingredient.stack;
        return ItemStack.EMPTY;
    }

    @Override public void initGui(){super.initGui();if(parent.width!=width||parent.height!=height)parent.setWorldAndResolution(mc,width,height);}
    void accept(QuestSnapshot s){parent.accept(s);ingredients.clear();links.clear();if(entry()==null)mc.displayGuiScreen(parent);}
    @Override public void updateScreen(){if(++ticks%40==0)QuestNetwork.view(parent.snapshot.branch,true);}

    @Override public void drawScreen(int rawX,int rawY,float partial){
        parent.drawScreen(-100,-100,partial);drawRect(0,0,width,height,0x990A1118);
        GlStateManager.pushMatrix();GlStateManager.translate(originX,originY,100);GlStateManager.scale(scale,scale,1);
        QuestSnapshot.Entry e=entry();if(e==null){GlStateManager.popMatrix();return;}
        QuestCatalog.Quest q=e.quest;links.clear();ingredients.clear();
        panel(X,Y,W,H,0xFF24343F,0xFF718C98);panel(X+8,Y+8,W-16,47,0xFF2C414B,0xFF53737E);
        panel(X+17,Y+15,34,32,0xFF233540,e.complete?0xFF72CBB4:0xFFE9BD78);item(q.displayIcon(),X+23,Y+20,22);
        List<String> titleLines=UiFont.wrap(q.title(ru()),248,true);
        if(titleLines.size()==1)title(titleLines.get(0),X+61,Y+14,TEXT);
        else{
            List<String> compact=UiFont.wrap(q.title(ru()),344,true);
            for(int i=0;i<compact.size();i++)bold(compact.get(i),X+61,Y+12+11*i,TEXT);
        }
        small(e.complete?l("Completed","Выполнено"):e.available?l("Available","Доступно"):l("Locked","Заблокировано"),X+62,Y+35,e.complete?TEAL:e.available?TEAL:LOCKED);
        button(X+418,Y+19,23,23,"<",false);button(X+445,Y+19,23,23,">",false);button(X+474,Y+19,23,23,"×",false);

        List<String> description=UiFont.wrap(q.description(ru()),W-34);
        for(int i=0;i<description.size();i++)txt(description.get(i),X+17,Y+64+12*i,MUTED);
        columnY=Math.max(174,Y+64+description.size()*12+20);columnHeight=COLUMN_BOTTOM-columnY;
        panel(X+13,columnY-19,240,columnHeight+19,0xFF20333D,0xFF4E6875);
        panel(X+261,columnY-19,240,columnHeight+19,0xFF20333D,0xFF4E6875);
        bold(l("OBJECTIVES","УСЛОВИЯ ЗАДАНИЯ"),X+23,columnY-14,TEAL);bold(l("REWARDS","НАГРАДЫ"),X+271,columnY-14,GOLD);
        List<ItemRow> objectives=new ArrayList<>(),rewards=new ArrayList<>();int leftContent=0,rightContent=0;
        for(QuestSnapshot.ObjectiveInfo info:e.objectives){ItemRow row=new ItemRow(info);objectives.add(row);leftContent+=row.height+5;}
        for(QuestCatalog.Reward reward:q.rewards){ItemRow row=new ItemRow(reward);rewards.add(row);rightContent+=row.height+5;}
        List<List<String>> dependencyNames=new ArrayList<>();
        if(!e.parents.isEmpty())leftContent+=19;
        for(QuestSnapshot.Link link:e.parents){List<String> name=UiFont.wrap(ru()?link.titleRu:link.title,190);dependencyNames.add(name);leftContent+=Math.max(20,8+name.size()*12)+2;}
        leftMax=Math.max(0,leftContent-columnHeight+8);rightMax=Math.max(0,rightContent-columnHeight+8);
        leftScroll=Math.min(leftScroll,leftMax);rightScroll=Math.min(rightScroll,rightMax);

        clip(X+15,columnY,236,columnHeight-3);int y=columnY+4-leftScroll;
        for(ItemRow row:objectives){drawObjective(row,X+21,y);y+=row.height+5;}
        if(!e.parents.isEmpty()){
            small(l("PREREQUISITES","ЗАВИСИМОСТИ"),X+23,y+2,MUTED);y+=19;
            for(int i=0;i<e.parents.size();i++){
                QuestSnapshot.Link link=e.parents.get(i);List<String> name=dependencyNames.get(i);int h=Math.max(20,8+name.size()*12);
                panel(X+21,y,222,h,0xFF2A3D48,0xFF4E6875);glyph(link.complete?0:3,X+25,y+3,14);
                for(int line=0;line<name.size();line++)txt(name.get(line),X+43,y+3+line*12,TEXT);
                links.add(new DependencyHit(link,y,h));y+=h+2;
            }
        }
        unclip();

        clip(X+263,columnY,236,columnHeight-3);y=columnY+4-rightScroll;
        if(rewards.isEmpty())center(l("No item rewards","Нет предметных наград"),X+264,columnY+24,233,MUTED);
        for(ItemRow row:rewards){drawReward(row,X+269,y);y+=row.height+5;}
        unclip();
        scrollbar(X+246,columnY+3,columnHeight-9,leftScroll,leftMax);scrollbar(X+494,columnY+3,columnHeight-9,rightScroll,rightMax);
        button(X+15,Y+293,162,22,id.equals(parent.snapshot.tracked)?l("Stop tracking","Не отслеживать"):l("Track quest","Отслеживать"),id.equals(parent.snapshot.tracked));
        button(X+185,Y+293,126,22,l("Close","Закрыть"),false);
        if(!q.rewards.isEmpty())button(X+318,Y+293,182,22,e.claimed?l("Reward received","Награда получена"):l("Claim reward","Получить награду"),e.complete&&!e.claimed);
        GlStateManager.popMatrix();ItemStack tip=ingredientAt(rawX,rawY);if(!tip.isEmpty())itemTooltip(tip,rawX,rawY,true);
    }

    private void drawObjective(ItemRow row,int x,int y){
        QuestSnapshot.ObjectiveInfo info=row.objective;QuestCatalog.Objective o=info.objective;
        String type="craft".equals(o.type)?l("Craft at workbench","Скрафтить в верстаке"):"break".equals(o.type)?l("Break block","Сломать блок"):l("Have item","Иметь предмет");
        panel(x,y,222,row.height,0xFF304650,0xFF597783);panel(x+6,y+6,30,30,0xFF223640,0xFF597783);item(row.stack,x+11,y+11,20);
        small(type,x+43,y+4,MUTED);
        for(int i=0;i<row.name.size();i++)bold(row.name.get(i),x+43,y+16+i*12,TEXT);
        small(info.amount+" / "+o.count,x+43,y+row.height-18,info.amount>=o.count?TEAL:TEXT);
        progressBar(x+7,y+row.height-7,208,info.amount,o.count);
        ingredients.add(new IngredientHit(row.stack,x+5,y+4,32,34));
    }

    private void drawReward(ItemRow row,int x,int y){
        panel(x,y,222,row.height,0xFF30424C,0xFF52717B);panel(x+7,y+7,31,31,0xFF253640,0xFF627C87);item(row.stack,x+12,y+12,21);
        for(int i=0;i<row.name.size();i++)bold(row.name.get(i),x+43,y+7+i*12,TEXT);
        small("× "+row.rewardCount,x+43,y+10+row.name.size()*12,GOLD);
        ingredients.add(new IngredientHit(row.stack,x,y,222,row.height));
    }


    private void navigate(int delta){List<QuestSnapshot.Entry> list=parent.snapshot.entries;for(int i=0;i<list.size();i++)if(list.get(i).quest.id.equals(id)){int next=i+delta;if(next>=0&&next<list.size()){id=list.get(next).quest.id;parent.selectDetail(id);leftScroll=rightScroll=0;ingredients.clear();links.clear();}return;}}
    @Override protected void mouseClicked(int rawX,int rawY,int button)throws IOException{
        if((button==0||button==1)&&JeiBridge.open(ingredientAt(rawX,rawY),button==1))return;
        if(button!=0)return;int x=vx(rawX),y=vy(rawY);QuestSnapshot.Entry e=entry();if(e==null)return;
        if(hit(x,y,X+474,Y+19,23,23)||hit(x,y,X+185,Y+293,126,22)){mc.displayGuiScreen(parent);return;}
        if(hit(x,y,X+418,Y+19,23,23)){navigate(-1);return;}if(hit(x,y,X+445,Y+19,23,23)){navigate(1);return;}
        if(hit(x,y,X+15,Y+293,162,22)){QuestNetwork.track(parent.snapshot.branch,id.equals(parent.snapshot.tracked)?"":id);return;}
        if(hit(x,y,X+318,Y+293,182,22)&&e.complete&&!e.claimed&&!e.quest.rewards.isEmpty()){QuestNetwork.claim(parent.snapshot.branch,id);return;}
        if(hit(x,y,X+21,columnY,222,columnHeight-3))for(DependencyHit link:links)if(y>=link.y&&y<link.y+link.h){mc.displayGuiScreen(parent);parent.openBranch(link.link.branch,link.link.id);return;}
    }
    @Override public void handleMouseInput()throws IOException{super.handleMouseInput();int wheel=Mouse.getEventDWheel();if(wheel!=0){int x=vx(Mouse.getEventX()*width/mc.displayWidth),y=vy(height-Mouse.getEventY()*height/mc.displayHeight-1);if(y>=columnY&&y<COLUMN_BOTTOM){if(x<X+257)leftScroll=Math.max(0,Math.min(leftMax,leftScroll+(wheel>0?-36:36)));else rightScroll=Math.max(0,Math.min(rightMax,rightScroll+(wheel>0?-36:36)));ingredients.clear();links.clear();}}}
    @Override protected void keyTyped(char c,int key)throws IOException{if(key==Keyboard.KEY_ESCAPE){mc.displayGuiScreen(parent);return;}if(key==Keyboard.KEY_LEFT){navigate(-1);return;}if(key==Keyboard.KEY_RIGHT){navigate(1);return;}super.keyTyped(c,key);}
    @Override public void onGuiClosed(){ingredients.clear();parent.releaseGraph();super.onGuiClosed();}
}
