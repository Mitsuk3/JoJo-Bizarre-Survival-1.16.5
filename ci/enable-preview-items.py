import json,sys,re
from pathlib import Path
root=Path(sys.argv[1])
base=root/'forge-1.16.5/src/main/java/br/astra/jojo/port/forge'
p=base/'JoJoPort.java';s=p.read_text()
needle='public JoJoPort(){TemporalSync.register();'
assert s.count(needle)==1
p.write_text(s.replace(needle,needle+'PreviewItems.ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());'))
p=base/'PreviewEvents.java';s=p.read_text()
assert s.count('private static int summon(')==1 and s.count('private static int skill(')==1
s=s.replace('private static int summon(','static int summon(').replace('private static int skill(','static int skill(')
marker=' static boolean stopped(ServerWorld w)'
assert s.count(marker)==1
s=s.replace(marker,''' static void selectForTest(ServerPlayerEntity p,int id){
  if(!p.isCreative()||id<0||id>75||!(p.level instanceof ServerWorld))return;
  ServerWorld w=(ServerWorld)p.level;State st=state(w.getServer());
  st.stop.stop(p.getUUID());dismiss(w,st,p.getUUID());st.cooldowns.clear(p.getUUID());
  p.getPersistentData().putInt(KEY,id);p.getPersistentData().putInt(CEILING,id);
 }
'''+marker)
p.write_text(s)
(base/'PreviewItems.java').write_text(Path('ci/PreviewItems.java').read_text())
assets=root/'forge-1.16.5/src/main/resources/assets/jojomod'
models=assets/'models/item';models.mkdir(parents=True,exist_ok=True)
lang=assets/'lang';lang.mkdir(parents=True,exist_ok=True)
for id in range(1,76):
 (models/f'port_select_stand_{id:02d}.json').write_text(json.dumps({'parent':'item/generated','textures':{'layer0':'jojomod:items/stand_disc'}}))
for name,tex in [('port_summon','items/stand_arrow'),('port_skill','items/memory_disc'),('port_clear','item/stand_remover')]:
 (models/(name+'.json')).write_text(json.dumps({'parent':'item/generated','textures':{'layer0':'jojomod:'+tex}}))
for locale in ['pt_br','en_us']:
 p=lang/(locale+'.json')
 data=json.loads(p.read_text()) if p.exists() else {}
 data.update({'itemGroup.jojo_port':'JoJo — Stands (experimental)','item.jojomod.port_summon':'Invocar / recolher Stand','item.jojomod.port_skill':'Habilidade (agachar para alternar)','item.jojomod.port_clear':'Remover Stand'})
 p.write_text(json.dumps(data,ensure_ascii=False,indent=2))
print('Added 75 creative selectors and 3 control items, models and translations.')
