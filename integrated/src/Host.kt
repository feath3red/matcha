package com.feath3red.matcha.hooks
import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.*
import android.os.Build
import android.view.*
import android.widget.*
import com.feath3red.matcha.*
import java.util.WeakHashMap
import kotlin.math.*

internal object Host {
    const val SETTINGS="com.ss.android.ugc.aweme.setting.ui.SettingContainerActivity"
    const val MAIN="com.ss.android.ugc.aweme.main.MainActivity"
    const val DOCK="matcha.settings.row"
    const val INTRO="matcha.intro"
    private var introStarted=false
    private var mode:Int?=null
    fun adapt(a:Activity){
        if(Build.VERSION.SDK_INT<31)return
        val c=Matcha.config
        val choice=when(if(c[Keys.materialTikTok])c[Keys.theme] else "system"){
            "dark"->UiModeManager.MODE_NIGHT_YES
            "light"->UiModeManager.MODE_NIGHT_NO
            else->UiModeManager.MODE_NIGHT_AUTO
        }
        if(mode!=choice){
            mode=choice
            runCatching{a.getSystemService(UiModeManager::class.java).setApplicationNightMode(choice)}
        }
    }
    fun splash(a:Activity){
        if(introStarted||a.isDestroyed||a.isFinishing||Matcha.prefs(a).getBoolean("intro_030",false))return
        val frame=a.findViewById<FrameLayout>(android.R.id.content)?:return
        introStarted=true
        val colors=tones(a)
        val card=LinearLayout(a).apply{
            tag=INTRO;orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER
            setBackgroundColor(colors.hero);elevation=a.d(18).toFloat();isClickable=true
        }
        val emblem=Bloom(a)
        val word=TextView(a).apply{
            text="MaTcha";setTextColor(colors.text);textSize=37f;setTypeface(Typeface.DEFAULT,1)
            gravity=Gravity.CENTER;setPadding(0,a.d(14),0,0)
        }
        card.addView(emblem,a.d(132),a.d(132));card.addView(word)
        frame.addView(card,-1,-1);emblem.arrive();word.arrive(80)
        fun end(){card.animate().alpha(0f).setDuration(260).withEndAction{frame.removeView(card)}.start()}
        card.setOnClickListener{end()}
        card.postDelayed({end()},1280)
        Matcha.prefs(a).edit().putBoolean("intro_030",true).apply()
    }
    fun dock(a:Activity):View{
        val t=tones(a)
        val row=LinearLayout(a).apply{
            tag=DOCK;gravity=Gravity.CENTER_VERTICAL
            setPadding(a.d(16),0,a.d(16),0);background=a.rounded(t.chip,24)
            elevation=a.d(3).toFloat()
        }
        row.addView(ImageView(a).apply{setImageBitmap(brand(a))},a.d(36),a.d(36))
        row.addView(TextView(a).apply{
            text="Настройки Мода";setTextColor(t.text);textSize=17f;typeface=Typeface.create("sans-serif-medium",0)
            setPadding(a.d(12),0,0,0)
        },LinearLayout.LayoutParams(0,-2,1f))
        row.addView(Symbol(a,0,t.hi),a.d(22),a.d(22))
        row.press{
            try{a.startActivity(Intent(a,ModScreen::class.java));a.overridePendingTransition(android.R.anim.fade_in,android.R.anim.fade_out)}
            catch(_:Exception){Toast.makeText(a,"Не удалось открыть MaTcha",Toast.LENGTH_SHORT).show()}
        }
        return row
    }
    fun mount(a:Activity,show:Boolean){
        val root=a.findViewById<ViewGroup>(android.R.id.content)?:return
        val prev=root.findViewWithTag<View>(DOCK)
        if(!show){
            if(prev!=null){
                root.removeView(prev)
                root.setPadding(root.paddingLeft,root.paddingTop,root.paddingRight,(root.paddingBottom-a.d(76)).coerceAtLeast(0))
            }
            return
        }
        if(prev!=null||a.isFinishing||a.isDestroyed||root !is FrameLayout)return
        val row=dock(a)
        // Reserve the entire bottom slot. The host continues to own the scroll container.
        root.setPadding(root.paddingLeft,root.paddingTop,root.paddingRight,root.paddingBottom+a.d(76))
        root.addView(row,FrameLayout.LayoutParams(-1,a.d(60),Gravity.BOTTOM).apply{
            leftMargin=a.d(12);rightMargin=a.d(12);bottomMargin=-a.d(68)
        })
        root.clipToPadding=false
        row.arrive()
    }
}

internal class HostSkin(private val a:Activity){
    private val name=a.javaClass.name
    private val settings=name==Host.SETTINGS
    private val account=".account." in name||".login." in name
    private val main=name==Host.MAIN
    private var title=false
    private var evidence=0
    private val originals=WeakHashMap<View,Boolean>()
    private val t=tones(a)
    private val enabled=Matcha.config[Keys.materialTikTok]&&t.dark
    private val accent=t.hi
    private val chrome=account||settings||".setting." in name||".settings." in name
    fun begin(){
        title=false;evidence=0
        if(enabled&&chrome&&originals.put(a.window.decorView,true)==null) {
            a.window.statusBarColor=t.surface;a.window.navigationBarColor=t.surface
            a.window.setBackgroundDrawable(ColorDrawable(t.surface))
            val d=a.window.decorView
            d.systemUiVisibility=d.systemUiVisibility and (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR).inv()
        }
    }
    fun finish(){
        if(account)return
        if(settings||title||evidence>=2||a.window.decorView.findViewWithTag<View>(Host.DOCK)!=null)
            Host.mount(a,settings||title||evidence>=2)
    }
    private fun neutral(c:Int,light:Boolean):Boolean{
        if(Color.alpha(c)<230)return false
        val r=Color.red(c);val g=Color.green(c);val b=Color.blue(c)
        return maxOf(r,g,b)-minOf(r,g,b)<24 && if(light)r>207 else r<115
    }
    fun inspect(v:View){
        if(v is ViewGroup&&v.javaClass.simpleName=="VerticalViewPager")Film.pager(v)
        if(v is TextView && v !is EditText && !account && v.length() in 7..48 && v.isShown){
            when(v.text.toString().trim().lowercase().replace('\n',' ')){
                "настройки и конфиденциальность","settings and privacy","settings & privacy"->title=true
                "управление публикациями","предпочитаемый контент","время и благополучие","семейные настройки","content preferences","family pairing","time and well-being"->evidence++
            }
        }
        if(!enabled||v===a.window.decorView||v.visibility!=View.VISIBLE)return
        val bg=v.background
        val color=when(bg){is ColorDrawable->bg.color;is GradientDrawable->bg.color?.defaultColor;else->null}
        if(color!=null && neutral(color,true)){
            val flat=v.width>=a.resources.displayMetrics.widthPixels*.975 && v.height>a.d(270)
            val fill=if(flat)t.surface else t.tile
            val pads=intArrayOf(v.paddingLeft,v.paddingTop,v.paddingRight,v.paddingBottom)
            if(bg is GradientDrawable && bg.shape==GradientDrawable.RECTANGLE){
                val g=bg.mutate() as GradientDrawable;g.setColor(fill);if(!flat)g.cornerRadius=a.d(18).toFloat()
            }else if(bg is ColorDrawable){
                v.background=if(flat)ColorDrawable(fill) else a.rounded(fill,if(v is EditText)14 else 21)
                v.setPadding(pads[0],pads[1],pads[2],pads[3])
            }
        }
        if(chrome||main||title||color!=null||v.javaClass.simpleName=="TuxTextView"){
            if(v is TextView){
                val c=v.currentTextColor
                if(neutral(c,false) && !v.textColors.isStateful)v.setTextColor(if(Color.red(c)>70)t.sub else t.text)
                else if(chrome&&neutral(c,false)&&v !is EditText)v.setTextColor(t.text)
                if(v is EditText && chrome){
                    if(neutral(v.currentTextColor,false))v.setTextColor(t.text)
                    if(neutral(v.currentHintTextColor,false))v.setHintTextColor(t.sub)
                    v.highlightColor=(accent and 0xffffff) or 0x55000000
                }
                if(chrome&&v is Button&&Color.red(c)>190&&Color.green(c)<100)v.setTextColor(accent)
            }else if(chrome&&v is ImageView&&v.javaClass.simpleName=="TuxIconView"&&v.width in 1..a.d(42)){
                if(originals.put(v,true)==null)v.setColorFilter(t.sub,PorterDuff.Mode.SRC_IN)
            }
        }
    }
}
