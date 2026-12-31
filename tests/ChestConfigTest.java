package dev.veilforge.veilquests;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.util.Arrays;

public final class ChestConfigTest {
    private static void reject(Path dir,String json) throws IOException {
        Path custom=dir.resolve("custom_chests.json");
        byte[] bytes=json.getBytes(StandardCharsets.UTF_8);
        Files.write(custom,bytes);
        try {
            LootChest.configure(dir);
            throw new AssertionError("Invalid chest config accepted");
        } catch(IOException expected) {
            if(!expected.getMessage().contains("custom_chests.json")||
                !Arrays.equals(bytes,Files.readAllBytes(custom)))throw expected;
        }
    }
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("questloom-config");
        Path custom=dir.resolve("custom_chests.json");
        try {
            LootChest.configure(dir);
            if(!new String(Files.readAllBytes(custom),StandardCharsets.UTF_8).trim().equals("[]"))
                throw new AssertionError("Default file");
            String sample=new String(Files.readAllBytes(Paths.get("examples","custom_chests.json")),StandardCharsets.UTF_8);
            Files.write(custom,sample.getBytes(StandardCharsets.UTF_8));
            LootChest.configure(dir);
            reject(dir,sample.replace("prospector","aurora"));
            reject(dir,sample.replace("prospector","tinkers"));
            reject(dir,sample.replace("custom/aurora","custom/../aurora"));
            reject(dir,sample.replace("Prospector",""));
            reject(dir,sample.replace("minecraft:torch","other:torch"));
            reject(dir,sample.replace("minecraft:dye","veilquests:loot_aurora"));
            reject(dir,sample.replace("tinkers","unknown_model"));
            reject(dir,sample.replace("prospector","123 invalid"));
            reject(dir,"[");
            System.out.println("CHEST CONFIG PASS default + 2 custom chests + 9 invalid files rejected without replacement");
        }finally{
            Files.deleteIfExists(dir.resolve("loot.json"));
            Files.deleteIfExists(custom);
            Files.deleteIfExists(dir);
        }
    }
}
