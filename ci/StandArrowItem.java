package br.astra.jojo.port.forge;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import java.util.ArrayList;
public final class StandArrowItem extends Item {
 StandArrowItem(){super(new Item.Properties().tab(PreviewItems.TAB).stacksTo(1));}
 @Override public ActionResult<ItemStack> use(World w,PlayerEntity player,Hand hand){
  ItemStack stack=player.getItemInHand(hand);
  if(!w.isClientSide&&player instanceof ServerPlayerEntity){
   ServerPlayerEntity p=(ServerPlayerEntity)player;
   if(p.isSpectator()||PreviewEvents.frozen((ServerWorld)w,p))return ActionResult.fail(stack);
   if(PreviewEvents.equipped(p)!=0){p.displayClientMessage(new StringTextComponent("Voce ja possui um Stand."),true);return ActionResult.fail(stack);}
   ArrayList<Integer> pool=new ArrayList<>();
   for(StandDefinitions.Definition d:StandDefinitions.ALL){
    // Base forms only. Requiem, advanced Acts and Heaven forms need their own progression.
    switch(d.id){case 4:case 5:case 13:case 25:case 26:case 27:case 29:case 30:case 67:case 68:case 69:case 71:case 72:case 75:continue;default:break;}
    if(d.renderReady())pool.add(d.id);
   }
   if(pool.isEmpty())return ActionResult.fail(stack);
   int id=pool.get(p.getRandom().nextInt(pool.size()));
   if(!PreviewEvents.acquireArrow(p,id))return ActionResult.fail(stack);
   if(!p.isCreative())stack.shrink(1);
   p.displayClientMessage(new StringTextComponent("Seu Stand: "+StandDefinitions.get(id).name),false);ControlSync.sync(p);
  }
  return ActionResult.sidedSuccess(stack,w.isClientSide);
 }
}
