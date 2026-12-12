#!/usr/bin/env python3
"""Stage original assets, structures and inactive legacy data; verify final JAR bytes."""
import hashlib, json, sys, shutil, zipfile
from pathlib import Path
root=Path(sys.argv[1]).resolve()
stage=root/'packaged-resources'
manifest=root/'packaged-resource-manifest.json'
def digest(p): return hashlib.sha256(p.read_bytes()).hexdigest()
if len(sys.argv)>2 and sys.argv[2]=='verify':
    entries=json.loads(manifest.read_text())
    jars=list((root/'forge-1.16.5/build/libs').glob('*.jar'))
    jars=[j for j in jars if not j.name.endswith(('-sources.jar','-javadoc.jar'))]
    assert len(jars)==1, jars
    with zipfile.ZipFile(jars[0]) as z:
        assert z.testzip() is None
        assert len(z.namelist())==len(set(z.namelist())), 'duplicate JAR paths'
        for name,expected in entries['files'].items():
            assert hashlib.sha256(z.read(name)).hexdigest()==expected, name
        assert 'META-INF/mods.toml' in z.namelist()
        assert 'br/astra/jojo/port/forge/JoJoPort.class' in z.namelist()
    print('Verified',len(entries['files']),'resource entries in',jars[0].name,jars[0].stat().st_size,'bytes')
    sys.exit()
if stage.exists(): shutil.rmtree(stage)
stage.mkdir()
def copy(src,relative):
    dst=stage/relative
    dst.parent.mkdir(parents=True,exist_ok=True)
    shutil.copyfile(src,dst)
def files(base):
    return sorted(p for p in base.rglob('*') if p.is_file())
legacy=root/'base_v18_0/recursos_preservados'
original=files(legacy)
assert len(original)==4346, len(original)
mapping={}
for p in original:
    rel=p.relative_to(legacy).as_posix()
    # Old recipes/advancements/loot/tags reference items not yet registered.
    # Keep bytes, but do not activate those data packs in the preview.
    dest=rel if not rel.startswith('data/') or rel.startswith('data/jojomod/structures/') else 'META-INF/jojo-legacy-data/'+rel
    copy(p,dest);mapping[rel]=dest
for base in (root/'src/main/resources',root/'rigs',root/'forge-1.16.5/src/main/resources'):
    for p in files(base):
        rel=p.relative_to(base).as_posix()
        dst=stage/rel
        if rel in mapping and dst.exists() and digest(dst)!=digest(p):
            old=legacy/rel
            backup='META-INF/jojo-legacy-overrides/'+rel
            copy(old,backup);mapping[rel]=backup
        copy(p,rel)
for p in files(root/'base_v18_0/creditos_originais'):
    copy(p,p.relative_to(root/'base_v18_0/creditos_originais').as_posix())
for p in files(root/'historico_auditorias'):
    copy(p,'META-INF/jojo-historico/'+p.relative_to(root/'historico_auditorias').as_posix())
for p in sorted(root.glob('progresso-*.json')):
    copy(p,'META-INF/jojo-historico/'+p.name)
for rel,dest in mapping.items():
    assert digest(legacy/rel)==digest(stage/dest),(rel,dest)
copy_source={'original_count':len(mapping),'original_paths':mapping,'note':'Assets and structures retained. Unported legacy gameplay data is archived and inactive. Not a complete gameplay port.'}
index=stage/'META-INF/jojo-resource-preservation.json'
index.parent.mkdir(parents=True,exist_ok=True)
index.write_text(json.dumps(copy_source,ensure_ascii=False,indent=2))
manifest.write_text(json.dumps({'files':{p.relative_to(stage).as_posix():digest(p) for p in files(stage)},'original_count':len(mapping)},indent=2))
with (root/'forge-1.16.5/build.gradle').open('a') as f:
    f.write("\n// V18.12 resource-preserving build overlay\nsourceSets.main.resources.setSrcDirs(['../packaged-resources'])\n")
print('Staged',len(files(stage)),'resources;',len(mapping),'original files byte-identical.')
