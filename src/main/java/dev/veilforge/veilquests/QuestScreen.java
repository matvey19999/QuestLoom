package dev.veilforge.veilquests;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import java.io.IOException;
import java.util.*;

final class QuestScreen extends UiScreen {
    private static final int NW=QuestLayout.CARD_WIDTH,NH=QuestLayout.CARD_HEIGHT; private int GX=154,GY=120,GW=389,GH=292,fullW=VW,fullH=VH,extraW,extraH,leftExtra,rightExtra,graphExtra,detailShift;
    @Override int virtualWidth(){return fullW;} @Override int virtualHeight(){return fullH;} 
    private int G(int x){return x+leftExtra;} private int C(int x){return x+leftExtra+graphExtra;} private int R(int x){return x+detailShift;} private int B(int y){return y+extraH;} private int E(int w){return w+rightExtra;} private int L(int w){return w+leftExtra;}
    QuestSnapshot snapshot;
    private String selected="",pending="",linkSource="";
    private GuiTextField branchesSearch,questSearch;
    private final Set<String> collapsed=new HashSet<>();
    private final Map<String,View> views=new HashMap<>();private final GraphRenderer graph=new GraphRenderer();
    private final Map<String,NodeLabel> nodeLabels=new HashMap<>();
    private final List<Row> rows=new ArrayList<>();
    private final List<LinkHit> links=new ArrayList<>();
    private final List<IngredientHit> detailIngredients=new ArrayList<>();
    private boolean editing,dragPan,overview;
    private int scroll,detailScroll,detailMax,ticks,noticeTicks,lastX,lastY;
    private String notice="";
    private Drag drag;
    private ItemStack tooltip=ItemStack.EMPTY;
    private static final class View{float x,y,zoom=1;boolean ready;}
    private static final class Drag {
        final String id,branch;final long revision;final int originX,originY,mouseX,mouseY;final float zoom;
        int x,y,waitTicks;boolean pending,engaged;
        Drag(QuestSnapshot.Entry entry,QuestSnapshot snapshot,int mouseX,int mouseY,float zoom){
            id=entry.quest.id;branch=snapshot.branch;revision=snapshot.revision;originX=x=entry.quest.x;originY=y=entry.quest.y;this.mouseX=mouseX;this.mouseY=mouseY;this.zoom=zoom;
        }
        void move(int mouseX,int mouseY){
            if(!engaged&&Math.abs(mouseX-this.mouseX)<2&&Math.abs(mouseY-this.mouseY)<2)return;
            engaged=true;x=QuestLayout.dragCoordinate(originX,this.mouseX,mouseX,zoom);y=QuestLayout.dragCoordinate(originY,this.mouseY,mouseY,zoom);
        }
        boolean moved(){return x!=originX||y!=originY;}
    }
    private static final class NodeLabel{
        final List<String> lines;
        final float size;
        NodeLabel(String title){
            float fontSize=.95f;
            List<String> wrapped=UiFont.wrap(title,(int)((NW-8)/fontSize),true);
            while(wrapped.size()*12*fontSize>26){
                fontSize*=.90f;
                wrapped=UiFont.wrap(title,(int)((NW-8)/fontSize),true);
            }
            this.lines=wrapped;
            this.size=fontSize;
        }
    }
    private static final class Row{String group,id;int y,h;Row(String group,String id,int y,int h){this.group=group;this.id=id;this.y=y;this.h=h;}}
    private static final class LinkHit{QuestSnapshot.Link link;int y;LinkHit(QuestSnapshot.Link l,int y){link=l;this.y=y;}}
    private static final class IngredientHit{
        final ItemStack stack;final int x,y,w,h;
        IngredientHit(ItemStack stack,int x,int y,int w,int h){this.stack=stack;this.x=x;this.y=y;this.w=w;this.h=h;}
    }
    QuestScreen(QuestSnapshot snapshot){this.snapshot=snapshot;choose();}
    void accept(QuestSnapshot update){boolean changed=!snapshot.branch.equals(update.branch);String focusId=changed?pending:"";
        if(drag!=null&&(changed||!update.editor||drag.pending&&update.editorResponse&&"move".equals(update.editorAction)&&drag.id.equals(update.editedId)))drag=null;
        if(snapshot.revision!=update.revision)nodeLabels.clear();snapshot=update;if(!snapshot.editor)editing=false;
        if(changed){detailScroll=0;selected=pending;pending="";overview=false;linkSource="";}
        if(!update.message.isEmpty()){notice=update.message.equals("Saved")?l("Saved","Сохранено"):update.message.equals("Reward claimed")?l("Reward claimed","Награда получена"):update.message.equals("Already claimed")?l("Already claimed","Награда уже получена"):update.message.equals("Inventory full")?l("Inventory full","Инвентарь заполнен"):EditorMessages.display(update.message,ru());noticeTicks=100;}
        choose();if(!view().ready)fit();if(!focusId.isEmpty())focus(entry(focusId));}
    void selectDetail(String id){selected=id;detailScroll=0;}
    void focusQuest(String id){focus(entry(id));}
    QuestLayout.Position newQuestPosition(){
        List<QuestCatalog.Quest> occupied=new ArrayList<>();for(QuestSnapshot.Entry entry:snapshot.entries)occupied.add(entry.quest);
        View v=view();return QuestLayout.freePosition(occupied,Math.round(-v.x/v.zoom),Math.round(-v.y/v.zoom));
    }
    void releaseGraph(){graph.dispose();}
    private void choose(){if(entry(selected)==null)selected=snapshot.entries.isEmpty()?"":snapshot.entries.get(0).quest.id;}
    private QuestSnapshot.Entry entry(String id){for(QuestSnapshot.Entry e:snapshot.entries)if(e.quest.id.equals(id))return e;return null;}
    private QuestSnapshot.BranchInfo branch(String id){for(QuestSnapshot.BranchInfo b:snapshot.branches)if(b.branch.id.equals(id))return b;return null;}
    private View view(){return views.computeIfAbsent(snapshot.branch,k->new View());}
    @Override public void initGui(){super.initGui();originX=originY=0;fullW=Math.round(width/scale);fullH=Math.round(height/scale);extraW=Math.max(0,fullW-VW);extraH=Math.max(0,fullH-VH);leftExtra=Math.round(extraW*.16f);rightExtra=Math.round(extraW*.17f);graphExtra=extraW-leftExtra-rightExtra;detailShift=leftExtra+graphExtra;GX=G(154);GY=120;GW=389+graphExtra;GH=292+extraH;String a=branchesSearch==null?"":branchesSearch.getText(),b=questSearch==null?"":questSearch.getText();
        branchesSearch=new CrispField(this,1,fontRenderer,16,79,L(122),20);((CrispField)branchesSearch).setSearch(true);branchesSearch.setMaxStringLength(64);branchesSearch.setText(a);questSearch=new CrispField(this,2,fontRenderer,G(159),91,180+graphExtra,19);((CrispField)questSearch).setSearch(true);questSearch.setMaxStringLength(64);questSearch.setText(b);if(!view().ready)fit();Keyboard.enableRepeatEvents(true);}
    @Override public void onGuiClosed(){Keyboard.enableRepeatEvents(false);drag=null;dragPan=false;graph.dispose();super.onGuiClosed();}
    @Override public void updateScreen(){
        branchesSearch.updateCursorCounter();questSearch.updateCursorCounter();if(noticeTicks>0)noticeTicks--;
        if(drag!=null&&drag.pending&&++drag.waitTicks>200){drag=null;notice=l("Position not confirmed. Refreshing...","Позиция не подтверждена. Обновление...");noticeTicks=100;QuestNetwork.view(snapshot.branch,true);}
        if(++ticks%40==0&&!dragPan&&drag==null)QuestNetwork.view(snapshot.branch,true);
    }
    private void fit(){View v=view();if(snapshot.entries.isEmpty()){v.x=v.y=0;v.zoom=1;v.ready=true;return;}int minX=Integer.MAX_VALUE,minY=minX,maxX=Integer.MIN_VALUE,maxY=maxX;
        for(QuestSnapshot.Entry e:snapshot.entries){minX=Math.min(minX,e.quest.x);minY=Math.min(minY,e.quest.y);maxX=Math.max(maxX,e.quest.x);maxY=Math.max(maxY,e.quest.y);}
        v.zoom=Math.max(.025f,Math.min(1.15f,Math.min((GW-15f)/(maxX-minX+NW+12),(GH-14f)/(maxY-minY+NH+12))));v.x=-(minX+maxX)*v.zoom/2;v.y=-(minY+maxY)*v.zoom/2;v.ready=true;}
    private float sx(int x){return GX+GW/2f+view().x+x*view().zoom;}private float sy(int y){return GY+GH/2f+view().y+y*view().zoom;}
    private int positionX(QuestSnapshot.Entry entry){return drag!=null&&drag.id.equals(entry.quest.id)?drag.x:entry.quest.x;}
    private int positionY(QuestSnapshot.Entry entry){return drag!=null&&drag.id.equals(entry.quest.id)?drag.y:entry.quest.y;}
    private void zoom(float factor,int x,int y){View v=view();float old=v.zoom;float next=Math.max(.025f,Math.min(2.5f,old*factor));float cx=x-(GX+GW/2f),cy=y-(GY+GH/2f);v.x=cx-(cx-v.x)*next/old;v.y=cy-(cy-v.y)*next/old;v.zoom=next;overview=false;}
    private void focus(QuestSnapshot.Entry e){if(e==null)return;selected=e.quest.id;detailScroll=0;View v=view();v.zoom=Math.max(.8f,v.zoom);v.x=-e.quest.x*v.zoom;v.y=-e.quest.y*v.zoom;}
    void openBranch(String id,String target){if(snapshot.branch.equals(id)){focus(entry(target));return;}pending=target;QuestNetwork.view(id,false);}
    @Override public void drawScreen(int mouseX,int mouseY,float partial){int x=vx(mouseX),y=vy(mouseY);tooltip=ItemStack.EMPTY;begin();panel(4,4,712+extraW,432+extraH,0xF51C2730,0xFF526671);panel(9,9,702+extraW,42,0xFF283742,0xFF435B68);glyph(1,15,16,25);title("QuestLoom",45,14,TEXT);txt(l("Quest book","Книга заданий"),45,33,MUTED);txt(l("Progress","Прогресс"),495+extraW,16,MUTED);txt(snapshot.completed+" / "+snapshot.total,634+extraW,16,TEXT);progressBar(495+extraW,34,205,snapshot.completed,snapshot.total);
        if(snapshot.editor)button(346+extraW/2,20,99,20,editing?l("Player mode","Режим игрока"):l("Editor","Редактор"),editing);
        drawSidebar(x,y);drawGraph(x,y);drawDetail(x,y);if(noticeTicks>0){panel(G(155),B(413),388+graphExtra,18,0xF03C494B,0xFF91C4B8);center(notice,G(155),B(418),388+graphExtra,TEXT);}end();if(!tooltip.isEmpty())itemTooltip(tooltip,mouseX,mouseY);}
    private void drawSidebar(int mx,int my){panel(9,57,L(140),374+extraH,0xFF202C36,0xFF425966);bold(l("BRANCHES","ВЕТКИ"),15,63,MUTED);bold(Integer.toString(snapshot.branches.size()),L(124),63,TEXT);branchesSearch.drawTextBox();if(branchesSearch.getText().isEmpty()&&!branchesSearch.isFocused())txt(l("Search branch...","Поиск ветки..."),34,82,MUTED);
        String filter=branchesSearch.getText().toLowerCase(Locale.ROOT);Map<String,List<QuestSnapshot.BranchInfo>> groups=new LinkedHashMap<>();
        for(QuestSnapshot.BranchInfo b:snapshot.branches){if(!filter.isEmpty()&&!b.branch.title(ru()).toLowerCase(Locale.ROOT).contains(filter)&&!b.branch.id.contains(filter)&&!b.branch.groupTitle(ru()).toLowerCase(Locale.ROOT).contains(filter))continue;groups.computeIfAbsent(b.branch.group,k->new ArrayList<>()).add(b);}
        int height=0;for(Map.Entry<String,List<QuestSnapshot.BranchInfo>> group:groups.entrySet())height+=23+(collapsed.contains(group.getKey())&&filter.isEmpty()?0:31*group.getValue().size());int bottom=B(editing?391:410);scroll=Math.max(0,Math.min(scroll,Math.max(0,height-(bottom-103))));int y=103-scroll;rows.clear();clip(13,103,L(132),bottom-103);
        for(Map.Entry<String,List<QuestSnapshot.BranchInfo>> group:groups.entrySet()){boolean folded=collapsed.contains(group.getKey())&&filter.isEmpty();if(y+20>103&&y<bottom){panel(15,y,L(128),20,0xFF32434F,0xFF4A6370);bold(folded?">":"v",20,y+3,TEAL);bold(boldTrim(group.getValue().get(0).branch.groupTitle(ru()),L(85)),31,y+3,TEXT);small(Integer.toString(group.getValue().size()),L(124),y+4,MUTED);rows.add(new Row(group.getKey(),null,y,20));}y+=23;
            if(!folded)for(QuestSnapshot.BranchInfo b:group.getValue()){if(y+29>103&&y<bottom){boolean active=b.branch.id.equals(snapshot.branch);panel(16,y,L(126),29,active?0xFF34535B:0xFF2A3843,active?0xFF6AC4C3:0xFF455A66);panel(20,y+4,23,22,0xFF22313B,0xFF536B79);item(b.branch.icon,23,y+7,17);bold(boldTrim(b.branch.title(ru()),L(91)),47,y+4,TEXT);small(b.completed+" / "+b.total,47,y+17,MUTED);rows.add(new Row(null,b.branch.id,y,29));if(hit(mx,my,17,y,27,29)&&my>=103&&my<bottom)tooltip=StackUtil.resolve(b.branch.icon);}y+=31;}}
        unclip();if(height>bottom-103){drawRect(L(145),103,L(147),bottom,0xFF344A57);int bar=Math.max(14,(bottom-103)*(bottom-103)/height);int offset=(bottom-103-bar)*scroll/Math.max(1,height-(bottom-103));drawRect(L(145),103+offset,L(147),103+offset+bar,0xFF819EA9);}if(editing){button(14,B(394),L(130),16,l("+ Branch","+ Ветка"),true);button(14,B(412),L(130),15,l("Edit branch","Редактировать ветку"),false);}else small(ClientProxy.openKeyName()+l(" - quest book"," - книга заданий"),16,B(417),MUTED);}
    private void drawGraph(int mx,int my){panel(G(153),57,391+graphExtra,374+extraH,0xFF182630,0xFF425966);QuestSnapshot.BranchInfo b=branch(snapshot.branch);title(b==null?"":boldTrim(b.branch.title(ru()),(editing?150:245)+graphExtra),G(159),62,TEXT);if(b!=null)small(b.completed+" / "+b.total+" "+l("quests","заданий"),G(160),78,MUTED);if(editing)button(C(377),59,80,20,linkSource.isEmpty()?l("Link quests","Связать"):l("Cancel link","Отмена связи"),!linkSource.isEmpty());questSearch.drawTextBox();if(questSearch.getText().isEmpty()&&!questSearch.isFocused())txt(l("Search quest...","Поиск задания..."),G(177),94,MUTED);
        button(C(344),91,17,19,"−",false);button(C(364),91,42,19,Math.round(view().zoom*100)+"%",false);button(C(409),91,17,19,"+",false);button(C(429),91,34,19,l("Fit","Обзор"),overview);if(editing)button(C(466),91,72,19,l("+ Quest","+ Квест"),true);else button(C(466),91,72,19,l("Focus","К заданию"),false);
        clip(GX,GY,GW,GH);for(int xx=GX+5;xx<GX+GW;xx+=15)for(int yy=GY+4;yy<GY+GH;yy+=15)drawRect(xx,yy,xx+1,yy+1,0xFF2B3D47);
        long signature=Objects.hash(snapshot.branch,snapshot.revision,snapshot.completed,selected,view().x,view().y,view().zoom,drag==null?"":drag.id,drag==null?0:drag.x,drag==null?0:drag.y);if(graph.begin(signature,GX,GY,GW,GH)){for(QuestSnapshot.Entry e:snapshot.entries)for(QuestSnapshot.Link link:e.parents){QuestSnapshot.Entry parent=entry(link.id);if(parent!=null)edge(parent,e);}graph.finish();}graph.draw();
        for(QuestSnapshot.Entry e:snapshot.entries)if(drag==null||!drag.id.equals(e.quest.id))node(e,mx,my);
        if(drag!=null){QuestSnapshot.Entry moving=entry(drag.id);if(moving!=null)node(moving,mx,my);}
        unclip();if(view().zoom>.6f&&snapshot.entries.size()>12)drawMini();
        if(snapshot.entries.isEmpty())center(l("Empty branch — add a quest in the editor","Пустая ветка — добавьте квест в редакторе"),GX,GY+GH/2,GW,MUTED);
        String controls=editing?l("Drag quest: move · Drag background: pan","ЛКМ на задании — перетащить · на фоне — переместить дерево"):l("Wheel: zoom · Drag: pan","Колесо: масштаб · Перетаскивание: перемещение");
        small(trim(controls,376+graphExtra),G(159),B(416),MUTED);}
    private int nodeW(){float z=view().zoom;return z<.65f?Math.max(10,Math.round(46*z)):Math.max(10,Math.round(NW*z));} private int nodeH(){float z=view().zoom;return z<.65f?nodeW():Math.max(10,Math.round(NH*z));}
    private void edge(QuestSnapshot.Entry a,QuestSnapshot.Entry b){float ax=sx(positionX(a)),ay=sy(positionY(a)),bx=sx(positionX(b)),by=sy(positionY(b)),dx=bx-ax,dy=by-ay;float halfW=nodeW()/2f,halfH=nodeH()/2f;
        boolean horizontal=Math.abs(dx)>Math.abs(dy);float c1x,c1y,c2x,c2y;if(horizontal){float sign=Math.signum(dx);ax+=halfW*sign;bx-=halfW*sign;float length=Math.max(8,Math.abs(bx-ax)*.55f);c1x=ax+length*sign;c2x=bx-length*sign;c1y=ay;c2y=by;}else{float sign=Math.signum(dy);ay+=halfH*sign;by-=halfH*sign;float length=Math.max(8,Math.abs(by-ay)*.55f);c1y=ay+length*sign;c2y=by-length*sign;c1x=ax;c2x=bx;}
        QuestSnapshot.BranchInfo section=branch(snapshot.branch);boolean magic=section!=null && section.branch.group.equals("magic");graph.curve(ax,ay,c1x,c1y,c2x,c2y,bx,by,b.quest.id.equals(selected)?0xD6B47A:magic?0xA98BD0:a.complete?0x69BDA8:b.available?0x76B9CB:0x607786,view().zoom>.35f,view().zoom<.5f?.65f:1.55f);
    }
    private int color(QuestSnapshot.Entry e){return e.quest.id.equals(selected)?0xFFE7BD79:e.complete?0xFF70BDA6:e.available?0xFF68C4C5:0xFF576F7C;}
    private void node(QuestSnapshot.Entry e,int mx,int my){float z=view().zoom,cx=sx(positionX(e)),cy=sy(positionY(e));int w=nodeW(),h=nodeH(),x=Math.round(cx-w/2f),y=Math.round(cy-h/2f);if(x+w<GX||x>GX+GW||y+h<GY||y>GY+GH)return;int fill=e.quest.id.equals(selected)?0xFF463B2B:e.complete?0xFF27443C:e.available?0xFF284650:0xFF28343E;panel(x,y,w,h,fill,color(e));
        if(z<.65f){int size=Math.max(6,Math.min(w,h)-3);item(e.quest.displayIcon(),cx-size/2f,cy-size/2f,size);}else{
            int size=Math.max(7,(int)(20*z)),frame=Math.max(10,(int)(25*z));
            float frameY=y+Math.max(2,3*z);
            UiSkin.panel(cx-frame/2f,frameY,frame,frame,0xFF213039,color(e));
            item(e.quest.displayIcon(),cx-size/2f,frameY+(frame-size)/2f,size);
            String title=e.quest.title(ru());
            NodeLabel label=nodeLabels.computeIfAbsent(title,NodeLabel::new);
            float fontSize=label.size*z,lineHeight=12*fontSize;
            float titleY=y+30*z+(26*z-label.lines.size()*lineHeight)/2;
            for(String line:label.lines){
                float textWidth=UiFont.width(line,true)*fontSize;
                UiFont.draw(line,cx-textWidth/2,titleY,TEXT,true,fontSize);
                titleY+=lineHeight;
            }
            glyph(e.complete?0:e.available?1:3,x+w-Math.max(7,(int)(13*z)),y+1,Math.max(7,(int)(12*z)));
        }
        if(drag==null&&hit(mx,my,x,y,w,h)&&hit(mx,my,GX,GY,GW,GH))tooltip=StackUtil.resolve(e.quest.displayIcon());}
    private QuestSnapshot.Entry at(int mx,int my){List<QuestSnapshot.Entry> list=snapshot.entries;for(int i=list.size()-1;i>=0;i--){QuestSnapshot.Entry e=list.get(i);if(Math.abs(mx-sx(positionX(e)))<=nodeW()/2f&&Math.abs(my-sy(positionY(e)))<=nodeH()/2f)return e;}return null;}
    @Override ItemStack ingredientAt(int rawX,int rawY){
        if(branchesSearch==null||questSearch==null||branchesSearch.isFocused()||questSearch.isFocused())return ItemStack.EMPTY;
        int x=vx(rawX),y=vy(rawY);
        if(hit(x,y,GX,GY,GW,GH)){
            if(view().zoom>.6f&&snapshot.entries.size()>12&&hit(x,y,GX+5,GY+GH-58,91,52))return ItemStack.EMPTY;
            QuestSnapshot.Entry node=at(x,y);
            if(node!=null)return StackUtil.resolve(node.quest.displayIcon());
        }
        if(y>=103&&y<B(editing?391:410))for(Row row:rows){
            if(row.id!=null&&hit(x,y,17,row.y,27,row.h)){
                QuestSnapshot.BranchInfo info=branch(row.id);
                if(info!=null)return StackUtil.resolve(info.branch.icon);
            }
        }
        for(IngredientHit ingredient:detailIngredients)if(hit(x,y,ingredient.x,ingredient.y,ingredient.w,ingredient.h))return ingredient.stack;
        return ItemStack.EMPTY;
    }
    private void detailIngredient(ItemStack stack,int x,int y,int w,int h,int bottom){
        int top=Math.max(61,y),end=Math.min(bottom,y+h);
        if(end>top&&!stack.isEmpty())detailIngredients.add(new IngredientHit(stack,x,top,w,end-top));
    }
    private void drawMini(){int x=GX+5,y=GY+GH-58;panel(x,y,91,52,0xEE1D303B,0xFF65828C);txt(l("Overview","Обзор"),x+4,y+3,MUTED);int[] box=bounds();for(QuestSnapshot.Entry e:snapshot.entries){int xx=x+5+(positionX(e)-box[0])*80/Math.max(1,box[2]-box[0]);int yy=y+14+(positionY(e)-box[1])*34/Math.max(1,box[3]-box[1]);drawRect(xx,yy,xx+2,yy+2,color(e));}}
    private int[] bounds(){int[] b={Integer.MAX_VALUE,Integer.MAX_VALUE,Integer.MIN_VALUE,Integer.MIN_VALUE};for(QuestSnapshot.Entry e:snapshot.entries){int x=positionX(e),y=positionY(e);b[0]=Math.min(b[0],x);b[1]=Math.min(b[1],y);b[2]=Math.max(b[2],x);b[3]=Math.max(b[3],y);}return b;}
    private void drawDetail(int mx,int my){
        panel(R(548),57,E(162),374+extraH,0xFF24333D,0xFF4A616C);QuestSnapshot.Entry e=entry(selected);links.clear();detailIngredients.clear();if(e==null){center(l("Choose a quest","Выберите задание"),R(549),82,E(160),MUTED);return;}
        QuestCatalog.Quest q=e.quest;boolean claim=!q.rewards.isEmpty();int bottom=B((editing||claim)?387:403);int y=66-detailScroll;clip(R(552),61,E(154),bottom-61);QuestSnapshot.BranchInfo active=branch(snapshot.branch);bold(boldTrim(active==null?"":active.branch.title(ru()).toUpperCase(Locale.ROOT),E(148)),R(555),y,GOLD);y+=17;
        panel(R(554),y,33,33,0xFF253943,color(e));item(q.displayIcon(),R(559),y+5,23);detailIngredient(StackUtil.resolve(q.displayIcon()),R(554),y,33,33,bottom);List<String> titleLines=UiFont.wrap(q.title(ru()),E(110),true);for(int i=0;i<titleLines.size();i++)bold(titleLines.get(i),R(592),y+3+i*12,TEXT);y+=Math.max(35,10+titleLines.size()*12);
        txt(e.complete?l("Completed","Выполнено"):e.available?l("Available","Доступно"):l("Locked","Заблокировано"),R(555),y,e.complete?TEAL:e.available?TEAL:LOCKED);y+=17;drawRect(R(555),y,R(703)+rightExtra,y+1,0xFF405662);y+=8;y=wrap(q.description(ru()),R(555),y,E(148),MUTED,7)+9;
        bold(l("OBJECTIVES","УСЛОВИЯ ЗАДАНИЯ"),R(555),y,MUTED);y+=14;
        for(QuestSnapshot.ObjectiveInfo info:e.objectives){QuestCatalog.Objective o=info.objective;ItemStack target=StackUtil.objective(o);String name=StackUtil.displayName(target,o.target);String type="craft".equals(o.type)?l("Craft at workbench","Скрафтить в верстаке"):"break".equals(o.type)?l("Break block","Сломать блок"):l("Have item","Иметь предмет");List<String> nameLines=UiFont.wrap(name,E(111),true);int rowHeight=60+12*Math.max(0,nameLines.size()-1);panel(R(554),y,E(150),rowHeight,0xFF30424C,0xFF51717A);item(target,R(560),y+17,21);txt(trim(type,E(138)),R(560),y+5,MUTED);for(int line=0;line<nameLines.size();line++)bold(nameLines.get(line),R(587),y+19+12*line,TEXT);txt(info.amount+" / "+o.count,R(587),y+rowHeight-27,info.amount>=o.count?TEAL:TEXT);progressBar(R(560),y+rowHeight-11,E(138),info.amount,o.count);detailIngredient(target,R(555),y+13,29,30,bottom);if(hit(mx,my,R(555),y+13,29,30)&&my>=61&&my<bottom)tooltip=target;y+=rowHeight+6;if(info.missing)y=wrap(l("Item mod unavailable","Предмет недоступен"),R(555),y,E(148),GOLD,2)+5;}
        bold(l("PREREQUISITES","ЗАВИСИМОСТИ"),R(555),y,MUTED);y+=15;if(e.parents.isEmpty()){txt(l("None","Нет"),R(555),y,MUTED);y+=15;}for(QuestSnapshot.Link link:e.parents){txt(link.complete?"✓":"·",R(556),y,link.complete?TEAL:LOCKED);txt(trim(ru()?link.titleRu:link.title,E(131)),R(569),y,TEXT);if(!link.branch.equals(snapshot.branch)){y+=12;QuestSnapshot.BranchInfo b=branch(link.branch);txt(trim("› "+(b==null?link.branch:b.branch.title(ru())),E(132)),R(570),y,TEAL);}links.add(new LinkHit(link,y-2));y+=15;}
        if(claim){y+=8;bold(l("REWARDS","НАГРАДЫ"),R(555),y,MUTED);y+=15;for(QuestCatalog.Reward reward:q.rewards){ItemStack stack=StackUtil.resolve(reward.stack);List<String> nameLines=UiFont.wrap(StackUtil.displayName(stack,reward.stack.item),E(111));int rowHeight=Math.max(36,24+12*nameLines.size());panel(R(554),y,E(150),rowHeight,0xFF2C3D48,0xFF4A6572);item(stack,R(560),y+7,22);for(int line=0;line<nameLines.size();line++)txt(nameLines.get(line),R(587),y+5+12*line,TEXT);txt("× "+reward.count,R(587),y+7+12*nameLines.size(),TEAL);detailIngredient(stack,R(555),y,29,33,bottom);if(hit(mx,my,R(555),y,29,33)&&my>=61&&my<bottom)tooltip=stack;y+=rowHeight+5;}}
        if(editing){txt("ID: "+trim(q.id,130),R(555),y+2,MUTED);y+=14;}unclip();detailMax=Math.max(0,y+detailScroll-bottom+5);detailScroll=Math.min(detailScroll,detailMax);
        scrollbar(R(706)+rightExtra,64,bottom-68,detailScroll,detailMax);
        if(editing)button(R(554),B(389),E(150),17,l("Edit quest","Редактировать квест"),true);else if(claim)button(R(554),B(389),E(150),17,e.claimed?l("Reward received","Награда получена"):l("Claim reward","Получить награду"),e.complete&&!e.claimed);button(R(554),B(408),E(150),19,selected.equals(snapshot.tracked)?l("Stop tracking","Не отслеживать"):l("Track quest","Отслеживать"),selected.equals(snapshot.tracked));}
    @Override protected void mouseClicked(int mx,int my,int button)throws IOException{if(drag!=null)return;int x=vx(mx),y=vy(my);branchesSearch.mouseClicked(x,y,button);questSearch.mouseClicked(x,y,button);if(button==1&&hit(x,y,GX,GY,GW,GH)){QuestSnapshot.Entry target=at(x,y);if(target!=null){selectDetail(target.quest.id);mc.displayGuiScreen(new QuestDetailScreen(this,target.quest.id));}return;}if(button!=0)return;
        if(snapshot.editor&&hit(x,y,346+extraW/2,20,99,20)){editing=!editing;linkSource="";return;}if(editing&&hit(x,y,C(377),59,80,20)){linkSource=linkSource.isEmpty()?selected:"";if(!linkSource.isEmpty()){notice=l("Click dependent quest","Выберите зависимый квест");noticeTicks=100;}return;}if(hit(x,y,13,103,L(132),B(editing?288:307))){for(Row r:rows)if(y>=r.y&&y<r.y+r.h){if(r.group!=null){if(!collapsed.add(r.group))collapsed.remove(r.group);}else openBranch(r.id,"");return;}}
        if(editing&&hit(x,y,14,B(394),L(130),16)){mc.displayGuiScreen(EditScreen.branch(this,null));return;}if(editing&&hit(x,y,14,B(412),L(130),15)){mc.displayGuiScreen(EditScreen.branch(this,branch(snapshot.branch).branch));return;}
        if(hit(x,y,C(344),91,17,19)){zoom(.8f,GX+GW/2,GY+GH/2);return;}if(hit(x,y,C(364),91,42,19)||hit(x,y,C(429),91,34,19)){fit();overview=true;return;}if(hit(x,y,C(409),91,17,19)){zoom(1.25f,GX+GW/2,GY+GH/2);return;}if(hit(x,y,C(466),91,72,19)){if(editing)mc.displayGuiScreen(EditScreen.quest(this,null));else focus(entry(selected));return;}
        if(hit(x,y,R(554),B(408),E(150),19)&&entry(selected)!=null){QuestNetwork.track(snapshot.branch,selected.equals(snapshot.tracked)?"":selected);return;}if(hit(x,y,R(554),B(389),E(150),17)&&entry(selected)!=null){QuestSnapshot.Entry e=entry(selected);if(editing)mc.displayGuiScreen(EditScreen.quest(this,e.quest));else if(!e.quest.rewards.isEmpty()&&e.complete&&!e.claimed)QuestNetwork.claim(snapshot.branch,selected);return;}
        if(hit(x,y,R(552),61,E(154),B(editing?326:343))){for(LinkHit link:links)if(Math.abs(y-link.y)<12){openBranch(link.link.branch,link.link.id);return;}}
        if(hit(x,y,GX,GY,GW,GH)){if(view().zoom>.6f&&snapshot.entries.size()>12&&hit(x,y,GX+5,GY+GH-58,91,52)){int[] b=bounds();float fx=Math.max(0,Math.min(1,(x-GX-10)/80f)),fy=Math.max(0,Math.min(1,(y-(GY+GH-44))/34f));view().x=-(b[0]+(b[2]-b[0])*fx)*view().zoom;view().y=-(b[1]+(b[3]-b[1])*fy)*view().zoom;return;}
            QuestSnapshot.Entry e=at(x,y);
            if(e!=null){
                if(editing&&!linkSource.isEmpty()){if(!e.quest.id.equals(linkSource)){QuestCatalog.Quest copy=new com.google.gson.Gson().fromJson(new com.google.gson.Gson().toJson(e.quest),QuestCatalog.Quest.class);List<String> parents=new ArrayList<>(Arrays.asList(copy.requires));if(!parents.contains(linkSource)){parents.add(linkSource);copy.requires=parents.toArray(new String[0]);CatalogStore.Edit edit=new CatalogStore.Edit();edit.action="quest_edit";edit.revision=snapshot.revision;edit.quest=copy;QuestNetwork.edit(snapshot.branch,edit);}}linkSource="";return;}
                selected=e.quest.id;detailScroll=0;
                if(editing)drag=new Drag(e,snapshot,x,y,view().zoom);
                else{mc.displayGuiScreen(new QuestDetailScreen(this,e.quest.id));return;}
            }else dragPan=true;
            lastX=x;lastY=y;
        }
    }
    @Override protected void mouseClickMove(int mx,int my,int button,long time){
        if(button!=0)return;int x=vx(mx),y=vy(my);
        if(dragPan){view().x+=x-lastX;view().y+=y-lastY;}
        else if(drag!=null&&!drag.pending)drag.move(x,y);
        lastX=x;lastY=y;
    }
    @Override protected void mouseReleased(int mx,int my,int state){
        if(state!=0)return;dragPan=false;
        if(drag==null||drag.pending)return;
        drag.move(vx(mx),vy(my));
        if(!drag.moved()||!editing||!snapshot.editor){drag=null;return;}
        CatalogStore.Edit edit=new CatalogStore.Edit();edit.action="move";edit.revision=drag.revision;edit.id=drag.id;edit.x=drag.x;edit.y=drag.y;
        drag.pending=true;drag.waitTicks=0;QuestNetwork.edit(drag.branch,edit);
    }
    @Override public void handleMouseInput()throws IOException{super.handleMouseInput();int wheel=Mouse.getEventDWheel();if(wheel!=0&&drag==null&&!dragPan){int x=vx(Mouse.getEventX()*width/mc.displayWidth),y=vy(height-Mouse.getEventY()*height/mc.displayHeight-1);if(hit(x,y,GX,GY,GW,GH))zoom(wheel>0?1.18f:.847f,x,y);else if(x<L(149))scroll=Math.max(0,scroll+(wheel>0?-36:36));else if(x>R(548))detailScroll=Math.max(0,Math.min(detailMax,detailScroll+(wheel>0?-22:22)));}}
    @Override protected void keyTyped(char c,int key)throws IOException{if(drag!=null){if(key==Keyboard.KEY_ESCAPE&&!drag.pending)drag=null;return;}if(key==Keyboard.KEY_ESCAPE){super.keyTyped(c,key);return;}if(branchesSearch.isFocused()&&branchesSearch.textboxKeyTyped(c,key)){scroll=0;return;}if(questSearch.isFocused()){if(key==Keyboard.KEY_RETURN){String query=questSearch.getText().toLowerCase(Locale.ROOT);for(QuestSnapshot.Entry e:snapshot.entries)if(e.quest.title(ru()).toLowerCase(Locale.ROOT).contains(query)||e.quest.id.contains(query)){focus(e);break;}return;}if(questSearch.textboxKeyTyped(c,key))return;}super.keyTyped(c,key);}
    void submit(CatalogStore.Edit edit,String branch){mc.displayGuiScreen(this);QuestNetwork.edit(branch,edit);}
}

