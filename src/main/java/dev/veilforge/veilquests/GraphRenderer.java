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

/** Cached high-resolution graph layer. Java2D antialiases continuous curves and arrows. */
final class GraphRenderer {
    private static final int SCALE=3;
    private DynamicTexture texture;private ResourceLocation location;
    private BufferedImage image;private Graphics2D graphics;private long signature=Long.MIN_VALUE;private int x,y,w,h;
    boolean begin(long key,int x,int y,int w,int h){if(this.w!=w||this.h!=h)dispose();this.x=x;this.y=y;this.w=w;this.h=h;if(location!=null&&signature==key)return false;signature=key;
        image=new BufferedImage(w*SCALE,h*SCALE,BufferedImage.TYPE_INT_ARGB);graphics=image.createGraphics();graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);graphics.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);graphics.scale(SCALE,SCALE);graphics.translate(-x,-y);graphics.setStroke(new BasicStroke(1.6f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));return true;}
    void curve(float ax,float ay,float c1x,float c1y,float c2x,float c2y,float bx,float by,int color,boolean arrow,float stroke){if(graphics==null)return;graphics.setStroke(new BasicStroke(stroke,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));graphics.setColor(new Color(color|0xff000000,true));graphics.draw(new CubicCurve2D.Float(ax,ay,c1x,c1y,c2x,c2y,bx,by));if(arrow){float dx=bx-c2x,dy=by-c2y;float length=(float)Math.sqrt(dx*dx+dy*dy);if(length>.01f){dx/=length;dy/=length;float s=5;Path2D.Float path=new Path2D.Float();path.moveTo(bx,by);path.lineTo(bx-dx*s-dy*s*.55f,by-dy*s+dx*s*.55f);path.lineTo(bx-dx*s+dy*s*.55f,by-dy*s-dx*s*.55f);path.closePath();graphics.fill(path);}}}
    void finish(){if(graphics==null)return;graphics.dispose();graphics=null;Minecraft mc=Minecraft.getMinecraft();if(texture==null){texture=new DynamicTexture(w*SCALE,h*SCALE);location=mc.getTextureManager().getDynamicTextureLocation("veilquests_graph",texture);}image.getRGB(0,0,w*SCALE,h*SCALE,texture.getTextureData(),0,w*SCALE);texture.updateDynamicTexture();image.flush();image=null;mc.getTextureManager().bindTexture(location);GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);}
    void draw(){if(location==null)return;Minecraft.getMinecraft().getTextureManager().bindTexture(location);GlStateManager.enableBlend();GlStateManager.tryBlendFuncSeparate(770,771,1,0);GlStateManager.color(1,1,1,1);Tessellator t=Tessellator.getInstance();BufferBuilder b=t.getBuffer();b.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_TEX);b.pos(x,y+h,0).tex(0,1).endVertex();b.pos(x+w,y+h,0).tex(1,1).endVertex();b.pos(x+w,y,0).tex(1,0).endVertex();b.pos(x,y,0).tex(0,0).endVertex();t.draw();}
    void dispose(){if(location!=null)Minecraft.getMinecraft().getTextureManager().deleteTexture(location);location=null;texture=null;signature=Long.MIN_VALUE;}
}
