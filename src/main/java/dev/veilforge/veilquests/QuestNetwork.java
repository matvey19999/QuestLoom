package dev.veilforge.veilquests;
import com.google.gson.Gson;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraftforge.fml.relauncher.Side;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

public final class QuestNetwork {
    private static final Gson GSON=new Gson();
    private static final int REQUEST_LIMIT=16384, RAW_LIMIT=2097152, PACKET_LIMIT=850000;
    static final SimpleNetworkWrapper CHANNEL=NetworkRegistry.INSTANCE.newSimpleChannel("veilquests");
    private static final Map<EntityPlayerMP,Integer> last=new WeakHashMap<>();
    private static final Map<EntityPlayerMP,String> sent=new WeakHashMap<>();
    static void register(){CHANNEL.registerMessage(RequestHandler.class,Request.class,0,Side.SERVER);CHANNEL.registerMessage(ResponseHandler.class,Response.class,1,Side.CLIENT);}
    public static void view(String branch,boolean refresh){Command c=new Command();c.branch=branch;c.refresh=refresh;CHANNEL.sendToServer(new Request(c));}
    public static void browse(String branch){Command c=new Command();c.branch=branch;c.browse=true;CHANNEL.sendToServer(new Request(c));}
    public static void edit(String branch,CatalogStore.Edit edit){Command c=new Command();c.branch=branch;c.action="edit";c.edit=edit;CHANNEL.sendToServer(new Request(c));}
    public static void track(String branch,String id){Command c=new Command();c.branch=branch;c.action="track";c.id=id;CHANNEL.sendToServer(new Request(c));}
    public static void claim(String branch,String id){Command c=new Command();c.branch=branch;c.action="claim";c.id=id;CHANNEL.sendToServer(new Request(c));}
    static void open(EntityPlayerMP p){answer(p,"","",false,false,false,null);}
    static void clear(){last.clear();sent.clear();}
    private static void answer(EntityPlayerMP p,String branch,String message,boolean refresh,boolean browse,boolean editorResponse,CatalogStore.Edit edit){
        QuestSnapshot snapshot=VeilQuests.service.snapshot(p,branch,message);snapshot.show=!refresh;snapshot.browse=browse;snapshot.editorResponse=editorResponse;
        if(editorResponse&&edit!=null){snapshot.editorAction=edit.action==null?"":edit.action;snapshot.editedId=edit.id==null?"":edit.id;}
        String json=GSON.toJson(snapshot);
        if(browse){CHANNEL.sendTo(new Response(json),p);return;}
        if(!refresh||!json.equals(sent.get(p))){sent.put(p,json);CHANNEL.sendTo(new Response(json),p);}
    }
    private static final class Command { String action="view",branch="",id=""; boolean refresh,browse; CatalogStore.Edit edit; }
    private static void write(ByteBuf b,byte[] bytes,int limit){if(bytes.length>limit)throw new IllegalArgumentException("Quest packet too large");b.writeInt(bytes.length);b.writeBytes(bytes);}
    private static byte[] read(ByteBuf b,int limit){if(b.readableBytes()<4)return null;int n=b.readInt();if(n<1||n>limit||n!=b.readableBytes())return null;byte[] data=new byte[n];b.readBytes(data);return data;}
    public static final class Request implements IMessage {
        private Command command;public Request(){}private Request(Command c){command=c;}
        public void toBytes(ByteBuf b){write(b,GSON.toJson(command).getBytes(StandardCharsets.UTF_8),REQUEST_LIMIT);}
        public void fromBytes(ByteBuf b){byte[] data=read(b,REQUEST_LIMIT);if(data!=null)try{command=GSON.fromJson(new String(data,StandardCharsets.UTF_8),Command.class);}catch(RuntimeException ignored){}}
    }
    public static final class RequestHandler implements IMessageHandler<Request,IMessage>{
        public IMessage onMessage(Request r,MessageContext ctx){EntityPlayerMP p=ctx.getServerHandler().player;Command c=r.command;
            if(c==null||c.branch==null||!c.branch.isEmpty()&&!QuestCatalog.validId(c.branch))return null;
            p.getServerWorld().addScheduledTask(()->{
                String message="";
                try{
                    if("view".equals(c.action)){Integer time=last.get(p);if(c.refresh&&time!=null&&p.ticksExisted-time<10)return;last.put(p,p.ticksExisted);}
                    else if("track".equals(c.action)&&c.id!=null)VeilQuests.service.track(p,c.id);
                    else if("claim".equals(c.action)&&c.id!=null){VeilQuests.service.claim(p,c.id);message="Reward claimed";}
                    else if("edit".equals(c.action)){if(!VeilQuests.service.editor(p))throw new IllegalArgumentException("Editor permission required");VeilQuests.service.store.edit(c.edit);message="Saved";}
                    else return;
                }catch(IllegalArgumentException ex){message=ex.getMessage()==null?"Edit rejected":ex.getMessage();if(message.length()>160)message=message.substring(0,160);}
                catch(IOException ex){VeilQuests.LOG.error("Could not save quest catalogue",ex);message="Save failed";}
                answer(p,c.branch,message,c.refresh&&message.isEmpty(),c.browse&&"view".equals(c.action),"edit".equals(c.action),c.edit);
            });return null;}
    }
    public static final class Response implements IMessage {
        private String json;private QuestSnapshot snapshot;public Response(){}private Response(String json){this.json=json;}
        public void toBytes(ByteBuf b){try{byte[] raw=json.getBytes(StandardCharsets.UTF_8);if(raw.length>RAW_LIMIT)throw new IOException("Catalogue page too large");ByteArrayOutputStream out=new ByteArrayOutputStream();try(GZIPOutputStream gzip=new GZIPOutputStream(out)){gzip.write(raw);}write(b,out.toByteArray(),PACKET_LIMIT);}catch(IOException e){throw new IllegalStateException(e);}}
        public void fromBytes(ByteBuf b){byte[] bytes=read(b,PACKET_LIMIT);if(bytes==null)return;try(GZIPInputStream in=new GZIPInputStream(new ByteArrayInputStream(bytes));ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1){if(out.size()+n>RAW_LIMIT)return;out.write(buffer,0,n);}QuestSnapshot s=GSON.fromJson(new String(out.toByteArray(),StandardCharsets.UTF_8),QuestSnapshot.class);if(s!=null&&s.valid())snapshot=s;}catch(IOException|RuntimeException ignored){}}
    }
    public static final class ResponseHandler implements IMessageHandler<Response,IMessage>{public IMessage onMessage(Response r,MessageContext c){if(r.snapshot!=null)VeilQuests.proxy.open(r.snapshot);return null;}}
}

