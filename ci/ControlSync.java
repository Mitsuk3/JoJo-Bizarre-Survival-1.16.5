package br.astra.jojo.port.forge;
import br.astra.jojo.port.PowerCatalog;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.*;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import java.util.*;
import java.util.function.Supplier;

/** Server-authoritative selection and ability requests. Client cannot grant itself a Stand. */
public final class ControlSync {
 private static final String VERSION="2";
 private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(new ResourceLocation(JoJoPort.ID,"controls1812"),()->VERSION,VERSION::equals,VERSION::equals);
 static volatile int clientStand=0;
 static final class Request {final int slot;Request(int s){slot=s;}}
 static final class State {final int id;State(int i){id=i;}}
 public static void register(){
  CHANNEL.registerMessage(0,Request.class,(m,b)->b.writeInt(m.slot),b->new Request(b.readInt()),ControlSync::handle,Optional.of(NetworkDirection.PLAY_TO_SERVER));
  CHANNEL.registerMessage(1,State.class,(m,b)->b.writeInt(m.id),b->new State(b.readInt()),(m,c)->{NetworkEvent.Context ctx=c.get();ctx.enqueueWork(()->clientStand=m.id>=1&&m.id<=75?m.id:0);ctx.setPacketHandled(true);},Optional.of(NetworkDirection.PLAY_TO_CLIENT));
 }
 static void ask(int slot){CHANNEL.sendToServer(new Request(slot));}
 static void sync(ServerPlayerEntity p){CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new State(PreviewEvents.equipped(p)));}
 private static final Map<ServerPlayerEntity,Long> LAST=new WeakHashMap<>();
 private static void handle(Request m,Supplier<NetworkEvent.Context> c){
  NetworkEvent.Context ctx=c.get();ServerPlayerEntity p=ctx.getSender();
  if(p!=null)ctx.enqueueWork(()->{
   if(!(p.level instanceof ServerWorld)||!p.isAlive())return;
   ServerWorld w=(ServerWorld)p.level;
   long tick=PreviewEvents.powerTick(w);Long last=LAST.get(p);if(last!=null&&tick>=last&&tick-last<2)return;LAST.put(p,tick);
   if(m.slot==-1){sync(p);return;}
   int id=PreviewEvents.equipped(p);
   if(PowerCatalog.get(id,m.slot)==null||p.isSpectator()||PreviewEvents.frozen(w,p))return;
   Entity target=null;double best=64;
   for(MobEntity mob:w.getEntitiesOfClass(MobEntity.class,p.getBoundingBox().inflate(8),e->e.isAlive()&&p.canSee(e))){
    Vector3d delta=mob.getBoundingBox().getCenter().subtract(p.getEyePosition(1f));double distance=delta.lengthSqr();
    if(distance<best&&delta.normalize().dot(p.getLookAngle())>.95){target=mob;best=distance;}
   }
   int ok=PreviewEvents.skill(p,m.slot,target);
   if(ok==0)p.displayClientMessage(new net.minecraft.util.text.StringTextComponent("Habilidade indisponivel: invoque o Stand, mire no alvo ou aguarde a recarga."),true);
   sync(p);
  });
  ctx.setPacketHandled(true);
 }
 private ControlSync(){}
}
