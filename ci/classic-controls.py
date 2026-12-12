import sys,json
from pathlib import Path
root=Path(sys.argv[1]);base=root/'forge-1.16.5/src/main/java/br/astra/jojo/port/forge'
def replace(p,a,b):
 s=p.read_text();assert s.count(a)==1,(p,a,s.count(a));p.write_text(s.replace(a,b))
p=base/'ClientRegistration.java'
replace(p,'setup(FMLClientSetupEvent event){event.enqueueWork(()->{','setup(FMLClientSetupEvent event){')
replace(p,' });}', '  event.enqueueWork(ClassicControls::registerKeys);\n }')
p=base/'JoJoPort.java'
replace(p,'public JoJoPort(){TemporalSync.register();','public JoJoPort(){TemporalSync.register();ControlSync.register();')
p=base/'PreviewItems.java'
replace(p,' public static final RegistryObject<Item> SUMMON=', ' public static final RegistryObject<Item> ARROW=ITEMS.register("stand_arrow",StandArrowItem::new);\n public static final RegistryObject<Item> SUMMON=')
p=base/'PreviewEvents.java'
replace(p,' static void selectForTest(ServerPlayerEntity p,int id){',''' static boolean acquireArrow(ServerPlayerEntity p,int id){
  if(equipped(p)!=0||id<1||id>75||!(p.level instanceof ServerWorld)||frozen((ServerWorld)p.level,p))return false;
  p.getPersistentData().putInt(KEY,id);p.getPersistentData().putInt(CEILING,id);return true;
 }
 @SubscribeEvent public void keepStand(net.minecraftforge.event.entity.player.PlayerEvent.Clone e){
  int id=equipped(e.getOriginal());if(id>=1&&id<=75){
   e.getPlayer().getPersistentData().putInt(KEY,id);
   e.getPlayer().getPersistentData().putInt(CEILING,e.getOriginal().getPersistentData().getInt(CEILING));
  }
 }
 static void selectForTest(ServerPlayerEntity p,int id){''')
for name in ['ControlSync.java','ClassicControls.java','StandArrowItem.java']:
 (base/name).write_text((Path('ci')/name).read_text())
assets=root/'forge-1.16.5/src/main/resources/assets/jojomod'
(assets/'models/item/stand_arrow.json').write_text(json.dumps({'parent':'item/generated','textures':{'layer0':'jojomod:items/stand_arrow'}}))
for lang in ['pt_br','en_us']:
 p=assets/'lang'/ (lang+'.json');s=json.loads(p.read_text())
 s.update({'item.jojomod.stand_arrow':'Flecha de Stand','key.jojomod.abilities':'Menu de habilidades','key.jojomod.powerbar':'Alternar hotbar de poderes','key.categories.jojomod':'JoJo Bizarre Survival'})
 p.write_text(json.dumps(s,ensure_ascii=False,indent=2))
p=root/'forge-1.16.5/src/main/resources/META-INF/mods.toml'
s=p.read_text();p.write_text(s.replace('version="18.12-dev"','version="18.12-R4"'))
p=root/'forge-1.16.5/build.gradle';s=p.read_text();p.write_text(s.replace("version = '18.12-dev'","version = '18.12-R4'"))
print('Applied early renderer registration, classic R/Alt controls, server-authoritative arrow and state sync.')
