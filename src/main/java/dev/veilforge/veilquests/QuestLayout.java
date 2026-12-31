package dev.veilforge.veilquests;

import java.util.Collection;

/** Shared logical node geometry and placement in catalogue coordinates. */
final class QuestLayout {
    static final int CARD_WIDTH=82,CARD_HEIGHT=60,POSITION_LIMIT=32768;
    private static final int STEP_X=CARD_WIDTH+18,STEP_Y=CARD_HEIGHT+18;
    private QuestLayout() {}
    static final class Position {
        final int x,y;
        Position(int x,int y){this.x=x;this.y=y;}
    }
    static int clamp(long value){return (int)Math.max(-POSITION_LIMIT,Math.min(POSITION_LIMIT,value));}
    static int dragCoordinate(int origin,int pointerStart,int pointer,float zoom){
        return clamp((long)origin+Math.round(((long)pointer-pointerStart)/(double)zoom));
    }
    static Position freePosition(Collection<QuestCatalog.Quest> occupied,int x,int y){
        x=clamp(x);y=clamp(y);
        for(int ring=0;ring<=32;ring++){
            for(int dy=-ring;dy<=ring;dy++)for(int dx=-ring;dx<=ring;dx++){
                if(Math.abs(dx)!=ring&&Math.abs(dy)!=ring)continue;
                int nextX=x+dx*STEP_X,nextY=y+dy*STEP_Y;
                if(Math.abs(nextX)>POSITION_LIMIT||Math.abs(nextY)>POSITION_LIMIT)continue;
                if(free(occupied,nextX,nextY))return new Position(nextX,nextY);
            }
        }
        throw new IllegalArgumentException("No free quest position");
    }
    private static boolean free(Collection<QuestCatalog.Quest> occupied,int x,int y){
        for(QuestCatalog.Quest quest:occupied)if(Math.abs((long)x-quest.x)<STEP_X&&Math.abs((long)y-quest.y)<STEP_Y)return false;
        return true;
    }
}
