package br.astra.jojo.port.forge;
import br.astra.jojo.port.PowerCatalog;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.LinkedHashMap;
import java.util.Map;

/** Player-facing test controls for the experimental port, not the legacy progression system. */
public final class PreviewItems {
 public static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,JoJoPort.ID);
 public static final ItemGroup TAB=new ItemGroup("jojo_port"){
  @Override public ItemStack makeIcon(){return new ItemStack(SELECTORS.get(15).get());}
 };
 public static final Map<Integer,RegistryObject<Item>> SELECTORS=new LinkedHashMap<>();
 public static final RegistryObject<Item> SUMMON=ITEMS.register("port_summon",()->new Control(0));
 public static final RegistryObject<Item> SKILL=ITEMS.register("port_skill",()->new Control(1));
 public static final RegistryObject<Item> CLEAR=ITEMS.register("port_clear",()->new Control(2));
 static {
  for(StandDefinitions.Definition d:StandDefinitions.ALL)
   SELECTORS.put(d.id,ITEMS.register("port_select_"+d.key(),()->new Selector(d.id)));
 }
 private static void tell(ServerPlayerEntity p,String message){p.sendMessage(new StringTextComponent(message),p.getUUID());}
 private static boolean allowed(ServerPlayerEntity p){
  if(!p.isCreative()){tell(p,"Controles de teste: use o modo criativo.");return false;}
  return !PreviewEvents.frozen((ServerWorld)p.level,p);
 }
 private static final class Selector extends Item {
  final int id;
  Selector(int id){super(new Item.Properties().tab(TAB).stacksTo(1));this.id=id;}
  @Override public ITextComponent getName(ItemStack s){return new StringTextComponent(StandDefinitions.get(id).name+" — selecionar Stand");}
  @Override public ActionResult<ItemStack> use(World w,PlayerEntity p,Hand h){
   ItemStack stack=p.getItemInHand(h);
   if(!w.isClientSide&&p instanceof ServerPlayerEntity){ServerPlayerEntity sp=(ServerPlayerEntity)p;if(allowed(sp)){PreviewEvents.selectForTest(sp,id);tell(sp,"Stand selecionado: "+StandDefinitions.get(id).name+". Use Invocar / recolher.");}}
   return ActionResult.sidedSuccess(stack,w.isClientSide);
  }
 }
 private static final class Control extends Item {
  final int type;
  Control(int type){super(new Item.Properties().tab(TAB).stacksTo(1));this.type=type;}
  @Override public ActionResult<ItemStack> use(World w,PlayerEntity p,Hand h){
   ItemStack stack=p.getItemInHand(h);
   if(!w.isClientSide&&p instanceof ServerPlayerEntity){
    ServerPlayerEntity sp=(ServerPlayerEntity)p;
    if(allowed(sp)){
     if(type==2){PreviewEvents.selectForTest(sp,0);tell(sp,"Stand removido.");}
     else if(type==0){if(PreviewEvents.summon(sp)==0)tell(sp,"Selecione um Stand primeiro.");}
     else {
      int id=PreviewEvents.equipped(sp);
      if(id==0)tell(sp,"Selecione um Stand primeiro.");
      else {
       int n=PowerCatalog.list(id).size();
       if(n<2)tell(sp,"Sem habilidades adicionais.");
       else {
        int slot=stack.getOrCreateTag().getInt("PortSlot");if(slot<1||slot>=n)slot=1;
        if(sp.isShiftKeyDown()){slot=slot+1>=n?1:slot+1;stack.getOrCreateTag().putInt("PortSlot",slot);tell(sp,"Habilidade "+slot+": "+PowerCatalog.get(id,slot).label);}
        else {
         net.minecraft.entity.Entity target=null;
         double best=64;
         for(net.minecraft.entity.MobEntity m:w.getEntitiesOfClass(net.minecraft.entity.MobEntity.class,sp.getBoundingBox().inflate(8),e->e.isAlive()&&sp.canSee(e))){
          net.minecraft.util.math.vector.Vector3d delta=m.getBoundingBox().getCenter().subtract(sp.getEyePosition(1f));
          double distance=delta.lengthSqr();if(distance<best&&delta.normalize().dot(sp.getLookAngle())>.96){best=distance;target=m;}
         }
         int ok=PreviewEvents.skill(sp,slot,target);tell(sp,PowerCatalog.get(id,slot).label+(ok==1?" ativada (experimental).":" indisponivel: invoque o Stand, mire em um mob ou aguarde a recarga."));
        }
       }
      }
     }
    }
   }
   return ActionResult.sidedSuccess(stack,w.isClientSide);
  }
 }
}
