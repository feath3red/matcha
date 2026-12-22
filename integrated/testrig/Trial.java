import org.robolectric.annotation.Config;
import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;
import org.robolectric.*;import org.robolectric.annotation.*;
import android.app.*;import android.view.*;import android.widget.*;import android.graphics.*;import android.os.*;
import java.io.*;import java.time.Duration;import java.util.*;
import com.feath3red.matcha.hooks.*;import com.feath3red.matcha.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,manifest=Config.NONE,qualifiers="ru-rRU-w392dp-h856dp-xhdpi") @GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Trial{
 void settle(){org.robolectric.shadows.ShadowLooper.idleMainLooper(850,java.util.concurrent.TimeUnit.MILLISECONDS);}
 void frame(View v,String name)throws Exception{
   int w=784,h=1712;
   v.measure(View.MeasureSpec.makeMeasureSpec(w,1073741824),View.MeasureSpec.makeMeasureSpec(h,1073741824));
   v.layout(0,0,w,h);
   settle();
   v.measure(View.MeasureSpec.makeMeasureSpec(w,1073741824),View.MeasureSpec.makeMeasureSpec(h,1073741824));v.layout(0,0,w,h);
   Bitmap bmp=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
   v.draw(new Canvas(bmp));
   try(var out=new FileOutputStream(name+".png")){bmp.compress(Bitmap.CompressFormat.PNG,100,out);}
 }
 View find(View v,String text){
   if(v instanceof TextView t&&t.getText().toString().equals(text))return t;
   if(v instanceof ViewGroup g)for(int i=0;i<g.getChildCount();i++){var res=find(g.getChildAt(i),text);if(res!=null)return res;}
   return null;
 }
 void click(View v,String text){
    View x=find(v,text);assertNotNull(text,x);while(!x.isClickable())x=(View)x.getParent();assertTrue(x.performClick());
 }
 public static class Video { private View view; Video(View v){view=v;} public View getRootView(){return view;} }
 @Test public void schedule()throws Exception{
   Activity host=Robolectric.buildActivity(Activity.class).setup().get();
   ReplyStore store=new ReplyStore(host);
   long now=System.currentTimeMillis();
   int[] count={0};
   ReplyTarget target=new ReplyTarget("chat","Friend",now-4000L,Set.of("image/webp"),(ctx,plan)->{count[0]++;return kotlin.Unit.INSTANCE;});
   ReplyPlan p=new ReplyPlan(Map.of("chat","Friend"),"🔥",true,1291,"content://local/selected","image/png");
   store.configure(p);
   assertEquals(0,store.run(host,1291,List.of(target),now));
   store.configure(new ReplyPlan(Map.of("chat","Friend"),"🔥",true,1291,"content://local/selected","image/webp"));
   assertEquals(0,store.run(host,1290,List.of(target),now));
   assertEquals(1,store.run(host,1291,List.of(target),now));
   assertEquals(0,store.run(host,1291,List.of(target),now));
   assertEquals(1,count[0]);
   store.disable();assertFalse(store.plan().getEnabled());
 }
 @Test public void skin()throws Exception{
   var a=Robolectric.buildActivity(Activity.class).setup().get();
   var text=new TextView(a);text.setBackgroundColor(Color.WHITE);text.setTextColor(Color.BLACK);
   text.setText("Настройки и конфиденциальность");a.setContentView(text);
   HostSkin skin=new HostSkin(a);skin.begin();skin.inspect(text);skin.finish();settle();
   assertNotNull(find(a.getWindow().getDecorView(),"Настройки Мода"));
   assertTrue(Color.red(text.getCurrentTextColor())>200);
   Host.INSTANCE.splash(a);
   assertNotNull(find(a.getWindow().getDecorView(),"MaTcha"));
   org.robolectric.shadows.ShadowLooper.idleMainLooper(2000,java.util.concurrent.TimeUnit.MILLISECONDS);
   assertNull(find(a.getWindow().getDecorView(),"MaTcha"));
 }
 @Test public void test()throws Exception{
 var f=DesignKt.class.getDeclaredField("logo");f.setAccessible(true);
 f.set(null,BitmapFactory.decodeFile("../assets/mark.png"));
 var a=Robolectric.buildActivity(ModScreen.class).setup().get();
 View root=a.findViewById(android.R.id.content);
 frame(root,"home");
 click(root,"Плеер");frame(root,"player");
 click(root,"Волнистая шкала");assertFalse(Matcha.INSTANCE.getConfig().get(Keys.INSTANCE.getWavyBar()));
 click(root,"Волнистая шкала");assertTrue(Matcha.INSTANCE.getConfig().get(Keys.INSTANCE.getWavyBar()));
 a.onBackPressed();click(root,"Огоньки");frame(root,"streak");
 click(root,"Время отправки");assertTrue(org.robolectric.shadows.ShadowDialog.getLatestDialog().isShowing());
 org.robolectric.shadows.ShadowDialog.getLatestDialog().dismiss();
 a.onBackPressed();
 for(String name:List.of("Лента","Внешний вид","Настройки","Регион SIM","Значки","Частые вопросы","Режим призрака")){click(root,name);settle();a.onBackPressed();}
 var host=Robolectric.buildActivity(Activity.class).setup().get();
 var video=new FrameLayout(host);video.setBackgroundColor(Color.BLACK);host.setContentView(video);
 View base=host.findViewById(android.R.id.content);
 Host.INSTANCE.mount(host,true);Host.INSTANCE.mount(host,true);
 frame(base,"dock");View row=find(base,"Настройки Мода");assertNotNull(row);assertTrue(row.getGlobalVisibleRect(new Rect()));
 Host.INSTANCE.mount(host,false);assertNull(find(base,"Настройки Мода"));
 Video cell=new Video(video);Film.first(cell);Film.advance(cell,"a",5500,10000);
 frame(base,"wave");settle();settle();assertTrue(Film.INSTANCE.getAttached());
 Film.stop(cell,"a");assertFalse(Film.INSTANCE.getAttached());
 assertEquals(2f,Film.hold(2f),0f);
 Matcha.INSTANCE.prefs(host).edit().putString("hold_speed","2.5").apply();Matcha.INSTANCE.sync(host);assertEquals(2.5f,Film.hold(2f),0f);
 assertEquals(1f,Film.hold(1f),0f);
 }
}
