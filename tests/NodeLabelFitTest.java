package dev.veilforge.veilquests;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Exercises the actual quest-card label layout with the same Segoe UI metrics. */
public final class NodeLabelFitTest {
    public static void main(String[] args) throws Exception {
        Class<?> glyphType=Class.forName("dev.veilforge.veilquests.UiFont$Glyph");
        Constructor<?> glyph=glyphType.getDeclaredConstructor(int.class,int.class,int.class);
        glyph.setAccessible(true);
        Map<Character,Object> glyphs=new HashMap<>();
        BufferedImage image=new BufferedImage(10,10,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=image.createGraphics();
        g.setFont(new Font("Segoe UI",Font.BOLD,30));
        FontMetrics metrics=g.getFontMetrics();
        for(char ch=32;ch<127;ch++)glyphs.put(ch,glyph.newInstance(0,0,Math.max(1,metrics.charWidth(ch))));
        for(char ch=0x400;ch<=0x4ff;ch++)glyphs.put(ch,glyph.newInstance(0,0,Math.max(1,metrics.charWidth(ch))));
        for(char ch:"‘’“”–—".toCharArray())glyphs.put(ch,glyph.newInstance(0,0,Math.max(1,metrics.charWidth(ch))));
        g.dispose();
        Class<?> faceType=Class.forName("dev.veilforge.veilquests.UiFont$Face");
        Constructor<?> face=faceType.getDeclaredConstructor(net.minecraft.util.ResourceLocation.class,Map.class);
        face.setAccessible(true);
        Field bold=UiFont.class.getDeclaredField("bold");bold.setAccessible(true);bold.set(null,face.newInstance(null,glyphs));
        Class<?> labelType=Class.forName("dev.veilforge.veilquests.QuestScreen$NodeLabel");
        Constructor<?> ctor=labelType.getDeclaredConstructor(String.class);ctor.setAccessible(true);
        Field lines=labelType.getDeclaredField("lines"),size=labelType.getDeclaredField("size");lines.setAccessible(true);size.setAccessible(true);
        List<String> titles=new ArrayList<>();
        titles.add("Термическая переработка");titles.add("Thermal Expansion");titles.add("Tinkers’ Construct");titles.add("Industrial Upgrade");titles.add("Draconic Evolution");titles.add("Армированная нано-кираса");titles.add("Сконструируйте усовершенствованную систему переработки руды");titles.add("WWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWW");
        for(String title:titles){
            Object label=ctor.newInstance(title);
            List<?> wrapped=(List<?>)lines.get(label);float font=size.getFloat(label);StringBuilder full=new StringBuilder();
            for(Object line:wrapped){String text=(String)line;full.append(text);if(UiFont.width(text,true)*font>74.01f)throw new AssertionError("Width overflow: "+title);}
            if(wrapped.size()*12*font>26.01f)throw new AssertionError("Height overflow: "+title);
            if(!full.toString().replace(" ","").equals(title.replace(" ","")))throw new AssertionError("Truncated: "+title);
            System.out.printf("PASS %s: %d lines, %.2f scale%n",title,wrapped.size(),font);
        }
        System.out.println("NODE LABEL FIT PASS "+titles.size()+" titles");
    }
}
