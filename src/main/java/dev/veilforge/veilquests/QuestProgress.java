package dev.veilforge.veilquests;
import java.util.*;
import java.util.function.ToIntFunction;

/** Persistent per-condition progress, with stable IDs and one completion per quest. */
public final class QuestProgress {
    private final Map<String,Integer> amounts=new HashMap<>();
    private final Set<String> complete=new HashSet<>();private String tracked="";
    private static String key(String id,String objective){return "main".equals(objective)?id:id+"/"+objective;}
    public String tracked(){return tracked;}
    public boolean track(String id){if(id==null||!id.isEmpty()&&!QuestCatalog.validId(id))throw new IllegalArgumentException("Invalid tracked quest");if(tracked.equals(id))return false;tracked=id;return true;}
    public boolean completed(String id){return complete.contains(id);}
    public int amount(String id){return amounts.getOrDefault(id,0);}
    public int amount(String id,String objective){return amount(key(id,objective));}
    public boolean available(QuestCatalog.Quest quest){for(String parent:quest.requires)if(!completed(parent))return false;return true;}
    private boolean set(QuestCatalog.Quest q,QuestCatalog.Objective o,int value){String key=key(q.id,o.id);int next=Math.min(o.count,Math.max(0,value));if(next<=amount(key))return false;amounts.put(key,next);return true;}
    private boolean finish(QuestCatalog.Quest q){for(QuestCatalog.Objective o:q.objectives)if(amount(q.id,o.id)<o.count)return false;return complete.add(q.id);}
    public boolean update(QuestCatalog catalog,ToIntFunction<QuestCatalog.Quest> count){return observe(catalog,(q,o)->count.applyAsInt(q));}
    public interface Counter{int amount(QuestCatalog.Quest q,QuestCatalog.Objective o);}
    public boolean observe(QuestCatalog catalog,Counter count){boolean changed=false;for(QuestCatalog.Quest q:catalog.ordered())if(!completed(q.id)&&available(q)){for(QuestCatalog.Objective o:q.objectives)if("collect".equals(o.type))changed|=set(q,o,count.amount(q,o));changed|=finish(q);}return changed;}
    /** One actual event may contribute to concurrently available quests, but not to a newly unlocked descendant. */
    public boolean event(QuestCatalog catalog,String type,String target,int meta,int count){if(count<=0)return false;boolean changed=false;List<QuestCatalog.Quest> touched=new ArrayList<>();for(QuestCatalog.Quest q:catalog.ordered())if(!completed(q.id)&&available(q)){boolean applied=false;for(QuestCatalog.Objective o:q.objectives)if(o.type.equals(type)&&o.target.equals(target)&&(o.meta<0||o.meta==meta))applied|=set(q,o,amount(q.id,o.id)+Math.min(count,4096));if(applied){touched.add(q);changed=true;}}for(QuestCatalog.Quest q:touched)changed|=finish(q);return changed;}
    public Set<String> ids(){Set<String> result=new HashSet<>(amounts.keySet());result.addAll(complete);return result;}
    public void restore(String id,int amount,boolean completed){String[] parts=id.split("/",-1);if(parts.length>2||!QuestCatalog.validId(parts[0])||parts.length==2&&!QuestCatalog.validId(parts[1])||amount<0||amount>4096||completed&&parts.length!=1)throw new IllegalArgumentException("Invalid quest progress");amounts.put(id,amount);if(completed)complete.add(id);}
}
