package dev.veilforge.veilquests;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** Keeps the dependency choices intact while the catalogue switches branches. */
final class DependencySelection {
    enum Result {SELECTED,REMOVED,LIMIT,INVALID}
    static final int LIMIT=QuestCatalog.PREREQUISITE_LIMIT;
    private final String questId;
    private final Set<String> selected=new LinkedHashSet<>();
    DependencySelection(String questId,Collection<String> existing){
        this.questId=questId;
        for(String id:existing)if(QuestCatalog.validId(id)&&!questId.equals(id)&&selected.size()<LIMIT)selected.add(id);
    }
    Result toggle(String id){
        if(!QuestCatalog.validId(id)||questId.equals(id))return Result.INVALID;
        if(selected.remove(id))return Result.REMOVED;
        if(selected.size()>=LIMIT)return Result.LIMIT;
        selected.add(id);return Result.SELECTED;
    }
    boolean contains(String id){return selected.contains(id);}
    int size(){return selected.size();}
    void clear(){selected.clear();}
    Collection<String> ids(){return Collections.unmodifiableSet(selected);}
}
