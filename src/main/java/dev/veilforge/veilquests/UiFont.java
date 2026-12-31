package dev.veilforge.veilquests;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.*;

/** A local, anti-aliased system font matching the approved Segoe UI design. */
final class UiFont {
    private static final int ATLAS=1024,TILE=40,PIXELS=3;
    private static Face regular,bold;
    private static final class Glyph {final int x,y,advance;Glyph(int x,int y,int advance){this.x=x;this.y=y;this.advance=advance;}}
    private static final class Face {final ResourceLocation texture;final Map<Character,Glyph> glyphs;Face(ResourceLocation texture,Map<Character,Glyph> glyphs){this.texture=texture;this.glyphs=glyphs;}}
    private static Face face(boolean heavy){if(heavy){if(bold==null)bold=create(true);return bold;}if(regular==null)regular=create(false);return regular;}
    private static Face create(boolean heavy){
        String family="SansSerif";for(String installed:GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames())if(installed.equalsIgnoreCase("Segoe UI")){family=installed;break;}
        BufferedImage image=new BufferedImage(ATLAS,ATLAS,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_OFF);g.setFont(new Font(family,heavy?Font.BOLD:Font.PLAIN,30));g.setColor(Color.WHITE);FontMetrics fm=g.getFontMetrics();
        LinkedHashSet<Character> chars=new LinkedHashSet<>();for(char c=32;c<=126;c++)chars.add(c);for(char c=160;c<=255;c++)chars.add(c);for(char c=0x400;c<=0x4ff;c++)chars.add(c);for(char c:"…·›‹⌄✓−×▣↺№→←↑↓«»•‘’“”–—".toCharArray())chars.add(c);
        Map<Character,Glyph> glyphs=new HashMap<>();int i=0,cols=ATLAS/TILE;for(char c:chars){if(i>=cols*cols)break;int x=(i%cols)*TILE,y=(i/cols)*TILE;g.setClip(x,y,TILE,TILE);g.drawString(String.valueOf(c),x+1,y+fm.getAscent()+1);glyphs.put(c,new Glyph(x,y,Math.max(1,fm.charWidth(c))));i++;}g.dispose();
        ResourceLocation location=Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation(heavy?"veilquests_bold":"veilquests_regular",new DynamicTexture(image));Minecraft.getMinecraft().getTextureManager().bindTexture(location);GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);return new Face(location,glyphs);
    }
    private static Glyph glyph(Face face,char c){return face.glyphs.getOrDefault(c,face.glyphs.get('?'));}
    static float width(String text){return width(text,false);}
    static float width(String text,boolean heavy){Face face=face(heavy);float width=0;for(int i=0;i<text.length();i++)width+=glyph(face,text.charAt(i)).advance/(float)PIXELS;return width;}
    static String trim(String text,int width){return trim(text,width,false);}
    static String trim(String text,int width,boolean heavy){Face face=face(heavy);float total=0;int i=0;while(i<text.length()){float next=glyph(face,text.charAt(i)).advance/(float)PIXELS;if(total+next>width)break;total+=next;i++;}return text.substring(0,i);}
    static List<String> wrap(String text,int width){return wrap(text,width,false);}
    static List<String> wrap(String text,int width,boolean heavy){List<String> lines=new ArrayList<>();for(String paragraph:text.split("\n",-1)){String remaining=paragraph;if(remaining.isEmpty()){lines.add("");continue;}while(!remaining.isEmpty()){String line=trim(remaining,width,heavy);if(line.isEmpty())line=remaining.substring(0,1);if(line.length()<remaining.length()){int space=line.lastIndexOf(' ');if(space>0)line=line.substring(0,space);}lines.add(line);remaining=remaining.substring(line.length()).trim();}}return lines;}
    static void draw(String text,float x,float y,int color,boolean heavy,float size){
        if(text.isEmpty())return;Face face=face(heavy);Minecraft.getMinecraft().getTextureManager().bindTexture(face.texture);GlStateManager.enableTexture2D();GlStateManager.enableBlend();GlStateManager.tryBlendFuncSeparate(770,771,1,0);float a=((color>>>24)&255)/255f;GlStateManager.color(((color>>16)&255)/255f,((color>>8)&255)/255f,(color&255)/255f,a==0?1:a);
        Tessellator t=Tessellator.getInstance();BufferBuilder b=t.getBuffer();b.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_TEX);float unit=size/PIXELS;for(int i=0;i<text.length();i++){Glyph glyph=glyph(face,text.charAt(i));float x1=x-unit,y1=y-unit,x2=x1+TILE*unit,y2=y1+TILE*unit;float u1=glyph.x/(float)ATLAS,v1=glyph.y/(float)ATLAS,u2=(glyph.x+TILE)/(float)ATLAS,v2=(glyph.y+TILE)/(float)ATLAS;b.pos(x1,y2,0).tex(u1,v2).endVertex();b.pos(x2,y2,0).tex(u2,v2).endVertex();b.pos(x2,y1,0).tex(u2,v1).endVertex();b.pos(x1,y1,0).tex(u1,v1).endVertex();x+=glyph.advance*unit;}t.draw();GlStateManager.color(1,1,1,1);
    }
}
