package dev.veilforge.veilquests;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Local, deliberately limited phrase dictionary. Unrecognized text is preserved for editing. */
final class LocalQuestDictionary {
    private static final Pattern WORD=Pattern.compile("[\\p{L}\\p{N}_]+(?:[-'][\\p{L}\\p{N}_]+)*");
    private final Map<String,String> russianToEnglish=new HashMap<>(),englishToRussian=new HashMap<>();
    private final Set<String> ambiguousRussian=new HashSet<>(),ambiguousEnglish=new HashSet<>();
    private int longest=1;

    static final class Result {
        final String text;final boolean complete;
        Result(String text,boolean complete){this.text=text;this.complete=complete;}
    }

    void add(String en,String ru){add(en,ru,false);}

    void common(String en,String ru){add(en,ru,true);}

    private void add(String en,String ru,boolean prefer){
        if(!usable(en)||!usable(ru))return;
        en=en.trim();ru=ru.trim();
        if(en.equalsIgnoreCase(ru))return;
        insert(englishToRussian,ambiguousEnglish,en,ru,prefer);
        insert(russianToEnglish,ambiguousRussian,ru,en,prefer);
        longest=Math.max(longest,Math.min(12,Math.max(en.split("\\s+").length,ru.split("\\s+").length)));
    }

    private static boolean usable(String s){return s!=null&&!s.trim().isEmpty()&&s.length()<=240&&!s.contains("%")&&!s.contains("\u00a7")&&!s.contains("\n")&&!s.contains("\\n");}

    private static void insert(Map<String,String> map,Set<String> ambiguous,String source,String target,boolean prefer){
        String key=source.toLowerCase(Locale.ROOT);
        if(prefer){ambiguous.remove(key);map.put(key,target);return;}
        if(ambiguous.contains(key))return;
        String previous=map.putIfAbsent(key,target);
        if(previous!=null&&!previous.equalsIgnoreCase(target)){map.remove(key);ambiguous.add(key);}
    }

    Result translate(String text,boolean fromRussian){
        if(text.trim().isEmpty())return new Result("",true);
        Map<String,String> map=fromRussian?russianToEnglish:englishToRussian;
        String exact=map.get(text.trim().toLowerCase(Locale.ROOT));
        if(exact!=null)return new Result(exact,true);
        Matcher matcher=WORD.matcher(text);List<int[]> words=new ArrayList<>();
        while(matcher.find())words.add(new int[]{matcher.start(),matcher.end()});
        StringBuilder translated=new StringBuilder();int cursor=0;boolean complete=true;
        for(int i=0;i<words.size();){
            int begin=words.get(i)[0],end=words.get(i)[1],used=1;
            String replacement=null;
            for(int n=Math.min(longest,words.size()-i);n>=1;n--){
                int candidateEnd=words.get(i+n-1)[1];String candidate=text.substring(begin,candidateEnd);
                replacement=map.get(candidate.toLowerCase(Locale.ROOT));
                if(replacement!=null){end=candidateEnd;used=n;break;}
            }
            translated.append(text,cursor,begin);
            if(replacement==null){String original=text.substring(begin,end);translated.append(original);
                if(original.codePoints().anyMatch(c->fromRussian?Character.UnicodeScript.of(c)==Character.UnicodeScript.CYRILLIC:Character.UnicodeScript.of(c)==Character.UnicodeScript.LATIN))complete=false;
            }else translated.append(replacement);
            cursor=end;i+=used;
        }
        translated.append(text.substring(cursor));return new Result(translated.toString(),complete);
    }

    void addCommonQuestPhrases(){
        String[][] pairs={{"First steps","Первые шаги"},{"Starter resources","Стартовые ресурсы"},{"Quest book","Книга заданий"},
            {"Magic","Магия"},{"Technology","Технологии"},{"Resources","Ресурсы"},{"Energy","Энергия"},
            {"Craft","Скрафтить"},{"Create","Создать"},{"Obtain","Получить"},{"Collect","Собрать"},{"Mine","Добыть"},
            {"Break","Сломать"},{"Build","Построить"},{"Have","Иметь"},{"Find","Найти"},{"Discover","Открыть"},
            {"at a workbench","в верстаке"},{"Craft at a workbench","Скрафтить в верстаке"},
            {"Complete the quest","Выполните задание"},{"in the world","в мире"},{"reward","награда"},
            {"First","Первый"},{"New","Новый"},{"and","и"},{"or","или"},{"stone","камень"}};
        for(String[] pair:pairs)common(pair[0],pair[1]);
        // Frequent imperative forms are accepted in both languages; the preferred reverse form remains stable.
        add("Craft","Скрафтите");add("Obtain","Получите");add("Collect","Соберите");add("Break","Сломайте");add("Mine","Добудьте");
        for(String[] pair:pairs)common(pair[0],pair[1]);
    }
}
