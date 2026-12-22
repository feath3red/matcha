import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.file.*;
import com.android.tools.smali.dexlib2.*;
import com.android.tools.smali.dexlib2.dexbacked.*;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.reference.*;
import com.android.tools.smali.dexlib2.iface.instruction.formats.*;
import com.android.tools.smali.dexlib2.builder.*;
import com.android.tools.smali.dexlib2.builder.instruction.*;
import com.android.tools.smali.dexlib2.immutable.*;
import com.android.tools.smali.dexlib2.immutable.reference.*;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import com.android.tools.smali.dexlib2.writer.io.FileDataStore;
public class Merge {
 static String root="Lcom/feath3red/matcha/hooks/", text="Ljava/lang/String;", list="Ljava/util/List;";
 static ImmutableMethodReference call(String owner,String name,String result,String... args){
 return new ImmutableMethodReference(root+owner+";",name,List.of(args),result);
 }
 static Map<String,Integer> counts=new TreeMap<>();
 static void hit(String s){counts.merge(s,1,Integer::sum);}
 static MethodReference change(Instruction i){
 Opcode op=i.getOpcode();
 if(op!=Opcode.INVOKE_VIRTUAL&&op!=Opcode.INVOKE_VIRTUAL_RANGE&&op!=Opcode.INVOKE_STATIC&&op!=Opcode.INVOKE_STATIC_RANGE)return null;
 MethodReference ref=(MethodReference)((ReferenceInstruction)i).getReference();
 String c=ref.getDefiningClass(), n=ref.getName();
 switch(c){
 case "Landroid/telephony/TelephonyManager;":
 if(ref.getReturnType().equals(text)&&ref.getParameterTypes().isEmpty()&&Set.of("getSimCountryIso","getNetworkCountryIso","getSimOperator","getNetworkOperator").contains(n))return call("RegionHooks",n,text,c);
 if(n.equals("getNetworkCountryIso")&&ref.getParameterTypes().equals(List.of("I")))return call("RegionHooks",n,text,c,"I");
 break;
 case "Landroid/telephony/SubscriptionInfo;":
 if(n.equals("getCountryIso")&&ref.getParameterTypes().isEmpty())return call("RegionHooks",n,text,c);break;
 case "Ljava/util/Locale;":
 if(n.equals("getDefault")&&ref.getParameterTypes().isEmpty())return call("RegionHooks",n,c);
 if(n.equals("getDefault")&&ref.getParameterTypes().equals(List.of("Ljava/util/Locale$Category;")))return call("RegionHooks",n,c,"Ljava/util/Locale$Category;");break;
 case "Landroid/widget/TextView;":
 if(n.equals("setText")&&ref.getParameterTypes().equals(List.of("Ljava/lang/CharSequence;")))return call("Badges","bind","V",c,"Ljava/lang/CharSequence;");break;
 case "Landroid/widget/SeekBar;":
 if(n.equals("setProgress")&&ref.getParameterTypes().equals(List.of("I")))return call("Player","progress","V",c,"I");break;
 }
 return null;
 }
 static Method modify(Method m){
 MethodImplementation orig=m.getImplementation();if(orig==null)return m;
 String owner=m.getDefiningClass();
 boolean boot=owner.endsWith("/aweme/app/host/AwemeHostApplication;")&&m.getName().equals("attachBaseContext");
 boolean feed=owner.endsWith("/aweme/feed/model/FeedItemList;")&&Set.of("getItems","getAwemeList").contains(m.getName())&&m.getReturnType().equals(list);
 MutableMethodImplementation code=null;
 int idx=0;
 List<Integer> returns=new ArrayList<>();
 for(Instruction i:orig.getInstructions()){
 MethodReference ref=change(i);
 if(ref!=null){
 if(code==null)code=new MutableMethodImplementation(orig);
 if(i instanceof Instruction35c x)code.replaceInstruction(idx,new BuilderInstruction35c(Opcode.INVOKE_STATIC,x.getRegisterCount(),x.getRegisterC(),x.getRegisterD(),x.getRegisterE(),x.getRegisterF(),x.getRegisterG(),ref));
 else if(i instanceof Instruction3rc x)code.replaceInstruction(idx,new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,x.getStartRegister(),x.getRegisterCount(),ref));
 hit(ref.getName());
 }
 if(feed&&i.getOpcode()==Opcode.RETURN_OBJECT)returns.add(idx);
 idx++;
 }
 boolean cell=owner.endsWith("/aweme/feed/adapter/VideoViewCell;");
 boolean controller=owner.endsWith("/aweme/feed/controller/PlayerController;");
 if(cell||controller){
 String sig=m.getName()+m.getParameterTypes().toString();
 MethodReference hook=null;int args=0;
 if(sig.equals("onPlayProgressChange[Ljava/lang/String;, J, J]")){
   hook=call("Film",cell?"advance":"clock","V","Ljava/lang/Object;",text,"J","J");args=6;
 }else if(cell&&m.getName().equals("onRenderFirstFrame")){hook=call("Film","first","V","Ljava/lang/Object;");args=1;}
 else if(cell&&sig.equals("onResumePlay[Ljava/lang/String;]")){hook=call("Film","resume","V","Ljava/lang/Object;",text);args=2;}
 else if(cell&&sig.equals("onPlayCompletedFirstTime[Ljava/lang/String;]")){hook=call("Film","complete","V","Ljava/lang/Object;",text);args=2;}
 else if(cell&&sig.equals("onPlayStop[Ljava/lang/String;]")){hook=call("Film","stop","V","Ljava/lang/Object;",text);args=2;}
 if(hook!=null){
 if(code==null)code=new MutableMethodImplementation(orig);
 int first=orig.getRegisterCount()-1;
 for(CharSequence p:m.getParameterTypes())first-=Set.of("D","J").contains(p.toString())?2:1;
 code.addInstruction(0,new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,first,args,hook));
 hit(hook.getName());}
 }
 if(owner.endsWith("/aweme/feed/longvideo/edgespeedup/EdgeSpeedupAssem;")&&m.getName().equals("zu")&&m.getParameterTypes().equals(List.of("F"))){
 if(code==null)code=new MutableMethodImplementation(orig);
 int r=orig.getRegisterCount()-1;
 code.addInstruction(0,new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,r,1,call("Film","hold","F","F")));
 code.addInstruction(1,new BuilderInstruction11x(Opcode.MOVE_RESULT,r));hit("hold");
 }
 if(boot){
 if(code==null)code=new MutableMethodImplementation(orig);
 code.addInstruction(0,new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,orig.getRegisterCount()-2,2,call("Matcha","boot","V","Landroid/app/Application;","Landroid/content/Context;")));hit("boot");
 }
 if(feed){
 if(code==null)code=new MutableMethodImplementation(orig);
 Collections.reverse(returns);
 for(int index:returns){
 int r=((OneRegisterInstruction)code.getInstructions().get(index)).getRegisterA();
 code.replaceInstruction(index,new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,r,1,call("Feed","filter",list,list)));
 code.addInstruction(index+1,new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT,r));
 code.addInstruction(index+2,new BuilderInstruction11x(Opcode.RETURN_OBJECT,r));hit("filter");
 }}
 if(code==null)return m;
 return new ImmutableMethod(owner,m.getName(),m.getParameters(),m.getReturnType(),m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),code);
 }
 public static void main(String[]args)throws Exception{
 ZipFile z=new ZipFile("input.apk");
 Files.createDirectories(Path.of("out"));
 for(int n=1;n<=57;n++){
 String name="classes"+(n==1?"":n)+".dex";
 if(Files.exists(Path.of("out",name)))continue;
 DexBackedDexFile d=new DexBackedDexFile(null,z.getInputStream(z.getEntry(name)).readAllBytes());
 DexPool pool=new DexPool(d.getOpcodes());counts.clear();
 List<ClassDef> all=new ArrayList<>();
 for(ClassDef c:d.getClasses()){
 List<Method> methods=new ArrayList<>(); boolean changed=false;
 for(Method m:c.getMethods()){Method y=modify(m);methods.add(y);changed|=m!=y;}
 all.add(changed?new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),c.getInterfaces(),c.getSourceFile(),c.getAnnotations(),c.getFields(),methods):c);
 }
 if(counts.isEmpty())continue;
 System.out.println(name+" "+counts);
 for(ClassDef c:all)pool.internClass(c);
 String path="out/"+name;
 FileDataStore file=new FileDataStore(new File(path+".part"));
 try{pool.writeTo(file);}finally{file.close();}
 Files.move(Path.of(path+".part"),Path.of(path));
 }
 }
}
