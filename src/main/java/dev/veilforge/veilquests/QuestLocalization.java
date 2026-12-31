package dev.veilforge.veilquests;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class QuestLocalization {
    private static LocalQuestDictionary dictionary;

    static LocalQuestDictionary dictionary(){
        if(dictionary!=null)return dictionary;
        LocalQuestDictionary result=new LocalQuestDictionary();
        IResourceManager resources=Minecraft.getMinecraft().getResourceManager();
        List<String> domains=new ArrayList<>(resources.getResourceDomains());Collections.sort(domains);
        int pairs=0;
        for(String domain:domains){
            Map<String,String> en=read(resources,domain,"en_us"),ru=read(resources,domain,"ru_ru");
            if(en.isEmpty())en=read(resources,domain,"en_US");
            if(ru.isEmpty())ru=read(resources,domain,"ru_RU");
            for(Map.Entry<String,String> entry:en.entrySet()){
                String translation=ru.get(entry.getKey());
                if(translation!=null){result.add(entry.getValue(),translation);pairs++;}
            }
        }
        result.addCommonQuestPhrases();dictionary=result;
        VeilQuests.LOG.info("Local quest dictionary loaded {} matched localization entries from {} resource domains",pairs,domains.size());
        return result;
    }

    private static Map<String,String> read(IResourceManager resources,String domain,String locale){
        Map<String,String> entries=new LinkedHashMap<>();
        try{
            for(IResource resource:resources.getAllResources(new ResourceLocation(domain,"lang/"+locale+".lang"))){
                try(BufferedReader reader=new BufferedReader(new InputStreamReader(resource.getInputStream(),StandardCharsets.UTF_8))){
                    String line;
                    while((line=reader.readLine())!=null){
                        if(line.isEmpty()||line.charAt(0)=='#')continue;
                        int equals=line.indexOf('=');
                        if(equals>0)entries.put(line.substring(0,equals).trim(),line.substring(equals+1).trim());
                    }
                }
            }
        }catch(IOException|IllegalArgumentException ignored){/* A locale may be absent from an installed mod. */}
        return entries;
    }

    static void clear(){dictionary=null;}
}
