"""Build/test the synthetic island without launching Paper or fetching anything."""
import argparse
import os
from pathlib import Path
import subprocess
import zipfile

HERE=Path(__file__).resolve().parent
G5=Path('jp/japanearth/g5')
EXPECTED='326b1a5834519e9dae553e25cdb4a1d0dc24ca793e0b2a802be29ae66b78df55'

def main():
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument('--jdk',type=Path,required=True,help='Java 21 home')
    ap.add_argument('--out',type=Path,required=True,help='a new output directory')
    ap.add_argument('--paper-api-libs',type=Path,help='directory with resolved Paper API dependency JARs only; appends plugin build')
    args=ap.parse_args()
    out=args.out.resolve()
    if out.exists(): ap.error('--out must be a new directory')
    jdk=args.jdk.resolve()/'bin'
    out.mkdir(parents=True)
    win = os.name=='nt'
    exe='.exe' if win else ''
    env=dict(os.environ,TEMP=str(out),TMP=str(out),TMPDIR=str(out))
    for n in ['JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS','JDK_JAVAC_OPTIONS','CLASSPATH']:
        env.pop(n,None)
    vm=['-XX:-UsePerfData','-XX:ActiveProcessorCount=2','-Xmx256m','-Djava.io.tmpdir='+str(out)]
    def run(what,*opts):
        subprocess.run([jdk/(what+exe),*opts],cwd=out,env=env,check=True)
    def cc(target, sources, libs=()):
        argfile=out/(target+'.args')
        arg=['--release','21','-proc:none','-encoding','UTF-8','-sourcepath','empty','-classpath',
             os.pathsep.join(str(p) for p in libs) if libs else 'empty','-d',target,*sources]
        def quote(x):return '"'+str(x).replace('\\','/').replace('"','\\"')+'"'
        argfile.write_text('\n'.join(quote(x) for x in arg),encoding='utf-8')
        run('javac',*['-J'+x for x in vm],'@'+argfile.name)
    source=HERE/'src/main/java'/G5
    test=HERE/'src/test/java'/G5
    core=[source/(n+'.java') for n in ['NoiseColumns','SurfaceBiomePolicy','SyntheticIsland']]
    cc('test-classes',[*core,test/'TerrainSmoke.java',test/'IslandSmoke.java'])
    run('java',*vm,'-cp','test-classes','jp.japanearth.g5.TerrainSmoke')
    run('java',*vm,'-cp','test-classes','jp.japanearth.g5.IslandSmoke',*([EXPECTED] if EXPECTED!='PLACEHOLDER' else []))
    if args.paper_api_libs:
        libs=sorted(args.paper_api_libs.resolve().rglob('*.jar'))
        paper=[x for x in libs if x.name.startswith('paper-api-1.21.11-')]
        if len(paper)!=1 or any(x.name.startswith('paper-1.') for x in libs):
            ap.error('--paper-api-libs must contain exactly one Paper API 1.21.11 and no Paper server JAR')
        cc('main-classes',[*core,source/'SyntheticIslandPlugin.java'],libs)
        with zipfile.ZipFile(out/'JapanEarthGeneratorDemo-0.1.0.jar','x',zipfile.ZIP_DEFLATED) as z:
            z.write(HERE/'src/main/resources/plugin.yml','plugin.yml')
            for p in sorted((out/'main-classes').rglob('*.class')):
                z.write(p,p.relative_to(out/'main-classes').as_posix())
        print('Built JapanEarthGeneratorDemo-0.1.0.jar (dependency JARs not bundled)')

if __name__=='__main__': main()
