package br.astra.jojo.port.forge;
import br.astra.jojo.port.PowerCatalog;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Hand;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import java.util.List;

@Mod.EventBusSubscriber(modid=JoJoPort.ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class ClassicControls {
 private static final KeyBinding MENU=new KeyBinding("key.jojomod.abilities",GLFW.GLFW_KEY_R,"key.categories.jojomod");
 private static final KeyBinding TOGGLE=new KeyBinding("key.jojomod.powerbar",GLFW.GLFW_KEY_LEFT_ALT,"key.categories.jojomod");
 private static boolean powers=false,registered=false;private static int tick,offset;
 private static Object lastWorld;
 static void registerKeys(){if(!registered){ClientRegistry.registerKeyBinding(MENU);ClientRegistry.registerKeyBinding(TOGGLE);registered=true;}}
 // Last-resort registration for the observed missing-renderer crash. Only the mod's entity type is touched.
 @SubscribeEvent public static void join(EntityJoinWorldEvent event){
  if(!event.getWorld().isClientSide()||!(event.getEntity() instanceof StandPreview))return;
  StandPreview e=(StandPreview)event.getEntity();
  EntityRendererManager m=Minecraft.getInstance().getEntityRenderDispatcher();
  if(m.getRenderer(e)==null){
   m.register(JoJoPort.TYPES.get(e.standId()).get(),new PreviewRenderer(m,StandDefinitions.get(e.standId())));
   org.apache.logging.log4j.LogManager.getLogger().warn("JoJo repaired missing renderer for "+e.standId());
  }
 }
 @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
  if(e.phase!=TickEvent.Phase.END)return;Minecraft mc=Minecraft.getInstance();
  if(mc.level==null||mc.player==null){powers=false;ControlSync.clientStand=0;lastWorld=null;return;}
  if(lastWorld!=mc.level){lastWorld=mc.level;powers=false;offset=0;ControlSync.clientStand=0;ControlSync.ask(-1);}
  if(++tick%20==0)ControlSync.ask(-1);
  if(ControlSync.clientStand==0){powers=false;offset=0;}
  if(mc.screen==null){
   while(MENU.consumeClick()){ControlSync.ask(-1);mc.setScreen(new Skills());}
   while(TOGGLE.consumeClick()){if(ControlSync.clientStand!=0){powers=!powers;offset=0;}}
  }
 }
 @SubscribeEvent public static void click(InputEvent.ClickInputEvent e){
  Minecraft mc=Minecraft.getInstance();
  if(!powers||mc.player==null||mc.screen!=null||ControlSync.clientStand==0)return;
  if(e.getHand()!=Hand.MAIN_HAND||(!e.isAttack()&&!e.isUseItem()))return;
  e.setCanceled(true);e.setSwingHand(false);
  if(TemporalClient.frozenEntity(mc.player))return;
  int slot=offset+mc.player.inventory.selected;if(PowerCatalog.get(ControlSync.clientStand,slot)!=null)ControlSync.ask(slot);
 }
 @SubscribeEvent public static void beforeHud(RenderGameOverlayEvent.Pre e){
  if(powers&&ControlSync.clientStand>0&&e.getType()==RenderGameOverlayEvent.ElementType.HOTBAR)e.setCanceled(true);
 }
 @SubscribeEvent public static void afterHud(RenderGameOverlayEvent.Post e){
  if(e.getType()!=RenderGameOverlayEvent.ElementType.ALL||!powers||ControlSync.clientStand==0)return;
  Minecraft mc=Minecraft.getInstance();if(mc.player==null)return;
  MatrixStack m=e.getMatrixStack();int x=mc.getWindow().getGuiScaledWidth()/2-91,y=mc.getWindow().getGuiScaledHeight()-22;
  int selected=mc.player.inventory.selected;
  for(int i=0;i<9;i++){
   int xx=x+i*20;AbstractGui.fill(m,xx,y,xx+20,y+22,i==selected?0xFFE6C65A:0xFF505050);
   AbstractGui.fill(m,xx+1,y+1,xx+19,y+21,0xDD161620);
   if(PowerCatalog.get(ControlSync.clientStand,offset+i)!=null)icon(m,ControlSync.clientStand,offset+i,xx+2,y+3);
  }
  PowerCatalog.Power p=PowerCatalog.get(ControlSync.clientStand,offset+selected);
  String label=p==null?"Alt: inventario":p.label+"  |  Alt: inventario";
  mc.font.drawShadow(m,label,mc.getWindow().getGuiScaledWidth()/2-mc.font.width(label)/2f,y-12,0xFFFFFF);
 }
 private static void icon(MatrixStack m,int id,int slot,int x,int y){
  Minecraft mc=Minecraft.getInstance();
  ResourceLocation loc=new ResourceLocation(JoJoPort.ID,"textures/gui/abilities/"+id+"_"+slot+".png");
  mc.getTextureManager().bind(loc);AbstractGui.blit(m,x,y,0,0,16,16,16,16);
 }
 private static final class Skills extends Screen {
  private int page=0;private int renderedId=-1;
  Skills(){super(new StringTextComponent("Habilidades"));}
  @Override protected void init(){
   renderedId=ControlSync.clientStand;
   List<PowerCatalog.Power> list=PowerCatalog.list(renderedId);
   int visible=Math.max(1,(height-80)/22);int pages=Math.max(1,(list.size()+visible-1)/visible);page=Math.min(page,pages-1);
   int w=Math.min(width-24,310),x=(width-w)/2;
   for(int i=page*visible;i<Math.min(list.size(),(page+1)*visible);i++){
    PowerCatalog.Power p=list.get(i);int slot=p.slot;
    addButton(new Button(x,32+(i-page*visible)*22,w,20,new StringTextComponent(p.slot+" - "+p.label),b->{
     offset=(slot/9)*9;powers=true;minecraft.player.inventory.selected=slot%9;minecraft.setScreen(null);ControlSync.ask(slot);
    }));
   }
   if(pages>1){addButton(new Button(x,height-45,65,20,new StringTextComponent("<"),b->{page=Math.max(0,page-1);rebuild();}));addButton(new Button(x+w-65,height-45,65,20,new StringTextComponent(">"),b->{page=Math.min(pages-1,page+1);rebuild();}));}
   addButton(new Button(width/2-45,height-23,90,20,new StringTextComponent("Fechar"),b->minecraft.setScreen(null)));
  }
  private void rebuild(){minecraft.setScreen(this);}
  @Override public void tick(){if(renderedId!=ControlSync.clientStand)rebuild();}
  @Override public boolean isPauseScreen(){return false;}
  @Override public void render(MatrixStack m,int mx,int my,float partial){
   renderBackground(m);String name=renderedId==0?"Sem Stand - use a Flecha de Stand":StandDefinitions.get(renderedId).name;
   drawCenteredString(m,font,name,width/2,12,0xE8CA66);super.render(m,mx,my,partial);
   drawCenteredString(m,font,"R: habilidades | Alt esquerdo: hotbar de poderes",width/2,height-58,0xEEEEEE);
  }
 }
 private ClassicControls(){}
}
