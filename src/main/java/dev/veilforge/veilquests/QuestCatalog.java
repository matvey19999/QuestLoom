package dev.veilforge.veilquests;

import com.google.gson.Gson;
import java.io.Reader;
import java.util.*;

/** Validated independent catalog. IDs remain stable across edits and saves. */
public final class QuestCatalog {
    public static final int LIMIT = 8192, BRANCH_LIMIT = 256, GROUP_LIMIT = 64, PER_BRANCH_LIMIT = 256, PREREQUISITE_LIMIT = 12;
    private static final Gson GSON = new Gson();
    public static final class StackRef {
        public String item = "minecraft:book";
        public int meta = 0;
        public String nbt = "";
        public StackRef() {}
        public StackRef(String item, int meta, String nbt) { this.item = item; this.meta = meta; this.nbt = nbt; }
    }
    public static final class Branch {
        public String id, group = "general", groupName = "General", groupNameRu = "Общее", title, titleRu;
        public StackRef icon = new StackRef();
        public String title(boolean ru) { return ru ? titleRu : title; }
        public String groupTitle(boolean ru) { return ru ? groupNameRu : groupName; }
    }
    public static final class Objective {
        public String id="main", type="collect", target="minecraft:log"; public int meta=-1,count=1;
    }
    public static final class Reward { public StackRef stack=new StackRef(); public int count=1; }
    public static final class Quest {
        public String id, branch, title, titleRu, description, descriptionRu, item;
        public String[] requires = {};
        public int count = 1, meta = -1, x, y;
        public StackRef icon;
        public List<Objective> objectives=new ArrayList<>(); public List<Reward> rewards=new ArrayList<>();
        public String title(boolean ru) { return ru ? titleRu : title; }
        public String description(boolean ru) { return ru ? descriptionRu : description; }
        public StackRef displayIcon() { return icon != null ? icon : new StackRef(item != null && !item.startsWith("ore:") ? item : "minecraft:book", Math.max(0, meta), ""); }
    }
    public static final class Document {
        public int schema = 1;
        public List<Branch> branches = new ArrayList<>();
        public List<Quest> quests = new ArrayList<>();
    }
    private final Map<String, Branch> branches = new LinkedHashMap<>();
    private final Map<String, Quest> byId = new LinkedHashMap<>();
    private final Map<String, List<Quest>> byBranch = new LinkedHashMap<>();
    private final List<Quest> order = new ArrayList<>();
    private final Document document;

    public static QuestCatalog read(Reader reader) { return new QuestCatalog(GSON.fromJson(reader, Document.class)); }
    public QuestCatalog(Document catalog) {
        if (catalog == null || catalog.schema != 1 || catalog.branches == null || catalog.branches.isEmpty()
                || catalog.branches.size() > BRANCH_LIMIT || catalog.quests == null || catalog.quests.size() > LIMIT)
            throw new IllegalArgumentException("Invalid catalogue size or schema");
        Map<String, String> groups = new HashMap<>();
        for (Branch b : catalog.branches) {
            validateBranch(b);
            if (branches.put(b.id, b) != null) throw new IllegalArgumentException("Duplicate branch: " + b.id);
            String labels = b.groupName + "\n" + b.groupNameRu;
            String old = groups.put(b.group, labels);
            if (old != null && !old.equals(labels)) throw new IllegalArgumentException("Conflicting group: " + b.group);
            byBranch.put(b.id, new ArrayList<>());
        }
        if (groups.size() > GROUP_LIMIT) throw new IllegalArgumentException("Too many groups");
        Map<String, Integer> incoming = new LinkedHashMap<>();
        Map<String,List<String>> out = new HashMap<>();
        for (Quest q : catalog.quests) {
            validateQuest(q);
            if (!branches.containsKey(q.branch) || byId.put(q.id, q) != null) throw new IllegalArgumentException("Unknown branch or duplicate quest: " + q.id);
            List<Quest> list = byBranch.get(q.branch); list.add(q);
            if (list.size() > PER_BRANCH_LIMIT) throw new IllegalArgumentException("Too many quests in " + q.branch);
            incoming.put(q.id, q.requires.length);
        }
        for (Quest q : catalog.quests) {
            Set<String> unique = new HashSet<>();
            for (String parent : q.requires) {
                if (!byId.containsKey(parent) || !unique.add(parent)) throw new IllegalArgumentException("Unknown or duplicate dependency: " + parent);
                out.computeIfAbsent(parent, k -> new ArrayList<>()).add(q.id);
            }
        }
        Deque<String> ready = new ArrayDeque<>();
        for (Map.Entry<String,Integer> e : incoming.entrySet()) if (e.getValue() == 0) ready.add(e.getKey());
        while (!ready.isEmpty()) {
            String id = ready.remove(); order.add(byId.get(id));
            for (String child : out.getOrDefault(id, Collections.emptyList())) if (incoming.compute(child, (k,v) -> v-1) == 0) ready.add(child);
        }
        if (order.size() != byId.size()) throw new IllegalArgumentException("Circular quest dependency");
        document = catalog;
    }
    static void validateBranch(Branch b) {
        if (b == null || !validId(b.id) || !validId(b.group) || !text(b.title, 64) || !text(b.titleRu, 64)
                || !text(b.groupName, 48) || !text(b.groupNameRu, 48) || !validStack(b.icon)) throw new IllegalArgumentException("Invalid branch");
    }
    static void validateQuest(Quest q) {
        if(q==null||!validId(q.id))throw new IllegalArgumentException("Invalid quest ID");
        if(!validId(q.branch))throw new IllegalArgumentException("Invalid branch ID");
        if(!text(q.title,64))throw new IllegalArgumentException("Enter an English quest name (1–64 characters)");
        if(!text(q.titleRu,64))throw new IllegalArgumentException("Enter a Russian quest name (1–64 characters)");
        if(q.description==null)q.description="";
        if(q.descriptionRu==null)q.descriptionRu="";
        if(!optionalText(q.description,240)||!optionalText(q.descriptionRu,240))throw new IllegalArgumentException("Description must be at most 240 characters");
        if(q.requires==null||q.requires.length>PREREQUISITE_LIMIT)throw new IllegalArgumentException("Select at most 12 prerequisite quests");
        if(Math.abs((long)q.x)>QuestLayout.POSITION_LIMIT||Math.abs((long)q.y)>QuestLayout.POSITION_LIMIT)throw new IllegalArgumentException("Quest coordinates must be within -32768 and 32768");
        if(q.icon!=null&&!validStack(q.icon))throw new IllegalArgumentException("Invalid quest icon");
        normalize(q);
        for (String parent : q.requires) if (!validId(parent)) throw new IllegalArgumentException("Invalid dependency id");
    }
    static void normalize(Quest q){
        if(q.objectives==null)throw new IllegalArgumentException("Missing objectives");
        if(q.objectives.isEmpty()&&q.item!=null){Objective o=new Objective();o.target=q.item;o.meta=q.meta;o.count=q.count;q.objectives.add(o);}
        if(q.objectives.isEmpty()||q.objectives.size()>16||q.rewards==null||q.rewards.size()>12)throw new IllegalArgumentException("Invalid objective or reward count");
        Set<String> objectiveIds=new HashSet<>();
        for(Objective o:q.objectives){if(o==null||!validId(o.id)||!objectiveIds.add(o.id)||!("collect".equals(o.type)||"craft".equals(o.type)||"break".equals(o.type))
                    || !("collect".equals(o.type)?validObjective(o.target):validItem(o.target))||o.meta< -1||o.meta>32767||o.count<1||o.count>4096)throw new IllegalArgumentException("Invalid objective");}
        for(Reward r:q.rewards)if(r==null||!validStack(r.stack)||r.count<1||r.count>4096)throw new IllegalArgumentException("Invalid reward");
        Objective primary=q.objectives.get(0);q.item=primary.target;q.meta=primary.meta;q.count=primary.count;
    }
    static boolean validStack(StackRef s) { return s != null && validItem(s.item) && s.meta >= 0 && s.meta <= 32767 && s.nbt != null && s.nbt.length() <= 2048; }
    static boolean validItem(String s) { return s != null && s.length() <= 100 && s.matches("[a-z0-9_]+:[a-z0-9_./-]+"); }
    static boolean validObjective(String s) { return s != null && s.length() <= 100 && (s.startsWith("ore:") ? s.matches("ore:[A-Za-z0-9_]+") : validItem(s)); }
    public static boolean validId(String id) { return id != null && id.matches("[a-z][a-z0-9_]{0,39}"); }
    private static boolean text(String s, int max) { return s != null && !s.trim().isEmpty() && s.length() <= max && !s.contains("\u00a7"); }
    private static boolean optionalText(String s,int max){return s.length()<=max&&!s.contains("\u00a7");}
    public List<Quest> ordered() { return Collections.unmodifiableList(order); }
    public Collection<Branch> branches() { return Collections.unmodifiableCollection(branches.values()); }
    public Branch branch(String id) { return branches.get(id); }
    public List<Quest> quests(String id) { return Collections.unmodifiableList(byBranch.getOrDefault(id, Collections.emptyList())); }
    public Quest find(String id) { return byId.get(id); }
    public Document copy() { return GSON.fromJson(GSON.toJson(document), Document.class); }
}
