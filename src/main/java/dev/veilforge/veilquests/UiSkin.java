package dev.veilforge.veilquests;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;

/** High-resolution anti-aliased nine-slice panels and vector status glyphs. */
final class UiSkin {
    private static final int SIZE=96,SLICE=24;
    private static final Map<Long,ResourceLocation> PANELS=new LinkedHashMap<>();
    private static final Map<Integer,ResourceLocation> GLYPHS=new HashMap<>();
    private static Color color(int argb){return new Color(argb,true);}
    private static int shift(int c,int amount){return (c&0xff000000)|(Math.max(0,Math.min(255,((c>>16)&255)+amount))<<16)|(Math.max(0,Math.min(255,((c>>8)&255)+amount))<<8)|Math.max(0,Math.min(255,(c&255)+amount));}
    private static Graphics2D graphics(BufferedImage img){Graphics2D g=img.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);g.setComposite(AlphaComposite.Src);return g;}
    private static ResourceLocation texture(BufferedImage image,String name){Minecraft mc=Minecraft.getMinecraft();ResourceLocation id=mc.getTextureManager().getDynamicTextureLocation(name,new DynamicTexture(image));mc.getTextureManager().bindTexture(id);GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);return id;}
    private static ResourceLocation panelTexture(int fill,int edge){long key=((long)fill<<32)|(edge&0xffffffffL);ResourceLocation existing=PANELS.get(key);if(existing!=null)return existing;
        BufferedImage image=new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_ARGB);Graphics2D g=graphics(image);float radius=28;
        g.setColor(color(edge));g.fill(new RoundRectangle2D.Float(.5f,.5f,SIZE-1,SIZE-1,radius,radius));g.setPaint(new GradientPaint(0,0,color(shift(fill,6)),0,SIZE,color(shift(fill,-5))));g.fill(new RoundRectangle2D.Float(3,3,SIZE-6,SIZE-6,radius-5,radius-5));g.dispose();
        ResourceLocation id=texture(image,"veilquests_panel");PANELS.put(key,id);if(PANELS.size()>160){Iterator<ResourceLocation> iterator=PANELS.values().iterator();ResourceLocation old=iterator.next();iterator.remove();Minecraft.getMinecraft().getTextureManager().deleteTexture(old);}return id;
    }
    private static void setup(ResourceLocation id){Minecraft.getMinecraft().getTextureManager().bindTexture(id);GlStateManager.enableTexture2D();GlStateManager.enableBlend();GlStateManager.tryBlendFuncSeparate(770,771,1,0);GlStateManager.color(1,1,1,1);}
    private static void quad(BufferBuilder b,float x1,float y1,float x2,float y2,float u1,float v1,float u2,float v2){if(x2<=x1||y2<=y1)return;b.pos(x1,y2,0).tex(u1,v2).endVertex();b.pos(x2,y2,0).tex(u2,v2).endVertex();b.pos(x2,y1,0).tex(u2,v1).endVertex();b.pos(x1,y1,0).tex(u1,v1).endVertex();}
    static void panel(float x,float y,float w,float h,int fill,int edge){if(w<=0||h<=0)return;setup(panelTexture(fill,edge));float c=Math.min(5.5f,Math.min(w,h)/2f);float[] xs={x,x+c,x+w-c,x+w},ys={y,y+c,y+h-c,y+h},uv={0,SLICE/(float)SIZE,1-SLICE/(float)SIZE,1};Tessellator t=Tessellator.getInstance();BufferBuilder b=t.getBuffer();b.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_TEX);for(int row=0;row<3;row++)for(int col=0;col<3;col++)quad(b,xs[col],ys[row],xs[col+1],ys[row+1],uv[col],uv[row],uv[col+1],uv[row+1]);t.draw();}
    static void fill(float x,float y,float w,float h,int fill){panel(x,y,w,h,fill,fill);}
    private static ResourceLocation glyphTexture(int state){ResourceLocation existing=GLYPHS.get(state);if(existing!=null)return existing;
        int[] colors={0xff80d8bc,0xff75d0ce,0xfff0c77c,0xffa4b3bd,0xffcbb0ed};int c=state==5?0xff9bb5c1:colors[Math.max(0,Math.min(4,state))];BufferedImage image=new BufferedImage(80,80,BufferedImage.TYPE_INT_ARGB);Graphics2D g=graphics(image);
        if(state!=5){g.setColor(color(0xff22313b));g.fill(new RoundRectangle2D.Float(2,2,76,76,18,18));g.setColor(color(c));g.setStroke(new BasicStroke(3.2f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(new RoundRectangle2D.Float(3,3,74,74,18,18));}g.setColor(color(c));g.setStroke(new BasicStroke(5.5f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));Path2D.Float path=new Path2D.Float();
        if(state==5){g.draw(new Ellipse2D.Float(14,14,39,39));g.draw(new Line2D.Float(48,48,66,66));}else if(state==0){path.moveTo(20,41);path.lineTo(34,54);path.lineTo(61,25);g.draw(path);}else if(state==3){g.draw(new Arc2D.Float(26,18,28,34,0,180,Arc2D.OPEN));g.fill(new RoundRectangle2D.Float(19,35,42,28,7,7));g.setColor(color(0xff26343e));g.fill(new Ellipse2D.Float(36,43,8,8));g.fill(new Rectangle2D.Float(38,49,4,8));}else if(state==4){path.moveTo(40,15);path.lineTo(46,34);path.lineTo(65,40);path.lineTo(46,46);path.lineTo(40,65);path.lineTo(34,46);path.lineTo(15,40);path.lineTo(34,34);path.closePath();g.fill(path);}else{path.moveTo(40,16);path.lineTo(58,40);path.lineTo(40,64);path.lineTo(22,40);path.closePath();g.draw(path);}
        g.dispose();ResourceLocation id=texture(image,"veilquests_glyph_"+state);GLYPHS.put(state,id);return id;
    }
    static void glyph(int state,float x,float y,float size){setup(glyphTexture(state));Tessellator t=Tessellator.getInstance();BufferBuilder b=t.getBuffer();b.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_TEX);quad(b,x,y,x+size,y+size,0,0,1,1);t.draw();}
}
