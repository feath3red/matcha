package com.feath3red.matcha.hooks

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.text.InputType
import android.view.*
import android.widget.*
import com.feath3red.matcha.*
import java.util.Locale
import kotlin.math.abs

internal class Panel(private val a: Activity) {
    private val prefs=Matcha.prefs(a)
    private val cfg get()=Matcha.config
    private val dark get()=cfg[Keys.theme]!="light"
    private val surface get()=if(dark) 0xff111813.toInt() else 0xfff3f8ee.toInt()
    private val tile get()=if(dark) 0xff222d24.toInt() else Color.WHITE
    private val ink get()=if(dark) 0xffe3eee0.toInt() else 0xff1b291e.toInt()
    private val subtle get()=if(dark) 0xffbbc9bb.toInt() else 0xff465848.toInt()
    private val dialog=Dialog(a,android.R.style.Theme_Material_NoActionBar)
    private lateinit var body: LinearLayout
    private var page=0
    private fun dp(n:Int)=(n*a.resources.displayMetrics.density).toInt()
    private fun bg(c:Int,r:Int)=GradientDrawable().apply{setColor(c);cornerRadius=dp(r).toFloat()}
    private fun label(s:String,size:Int=16,c:Int=ink,b:Boolean=false)=TextView(a).apply{
        text=s; textSize=size.toFloat();setTextColor(c)
        if(b)setTypeface(Typeface.DEFAULT,Typeface.BOLD)
    }
    private fun box(horizontal:Boolean=false)=LinearLayout(a).apply{
        orientation=if(horizontal) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        gravity=Gravity.CENTER_VERTICAL
    }
    private fun msg(s:String)=Toast.makeText(a,s,Toast.LENGTH_SHORT).show()
    private fun row(title:String,sub:String="",action:(()->Unit)?=null):LinearLayout{
        val v=box(true)
        v.background=bg(tile,21)
        v.setPadding(dp(17),dp(15),dp(15),dp(15))
        val col=box()
        col.addView(label(title,16,ink,true))
        if(sub.isNotBlank())col.addView(label(sub,13,subtle).apply{setPadding(0,dp(4),0,0)})
        v.addView(col,LinearLayout.LayoutParams(0,-2,1f))
        if(action!=null){v.addView(label(" ›",24,subtle));v.setOnClickListener{try{action()}catch(_:Exception){msg("Не удалось выполнить действие")}}}
        body.addView(v,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(7)})
        return v
    }
    private fun note(s:String){body.addView(label(s,13,subtle).apply{setPadding(dp(6),dp(8),dp(6),dp(16))})}
    private fun write(key:com.feath3red.matcha.Key<*>,value:Any) {
        val e=prefs.edit()
        when(value){is Boolean->e.putBoolean(key.id,value); is Int->e.putInt(key.id,value);else->e.putString(key.id,value.toString())}
        e.apply();Matcha.sync(a)
    }
    private fun flag(k:Flag,t:String,sub:String="",after:((Boolean)->Unit)?=null) {
        val r=row(t,sub)
        val sw=Switch(a).apply{isChecked=cfg[k];contentDescription=t}
        sw.setOnCheckedChangeListener{_,b->write(k,b);after?.invoke(b)}
        r.addView(sw);r.setOnClickListener{sw.toggle()}
    }
    private fun pick(title:String,values:List<String>,index:Int,on:(Int)->Unit){
        AlertDialog.Builder(a).setTitle(title).setSingleChoiceItems(values.toTypedArray(),index){d,i->
            d.dismiss();on(i);render(page)
        }.setNegativeButton("Отмена",null).show()
    }
    private fun choice(k:Choice,t:String,labels:List<String>){
        val i=k.options.indexOf(cfg[k])
        row(t,labels[i]){pick(t,labels,i){write(k,k.options[it])}}
    }
    private fun edit(t:String,old:String,numeric:Boolean=false,save:(String)->Boolean){
        val input=EditText(a).apply{setText(old);if(numeric)inputType=InputType.TYPE_CLASS_NUMBER;selectAll()}
        val d=AlertDialog.Builder(a).setTitle(t).setView(input).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null).show()
        d.getButton(-1).setOnClickListener{
            try {if(save(input.text.toString().trim())){d.dismiss();render(page)}else input.error="Проверьте значение"}
            catch(_:Exception){msg("Не удалось сохранить")}
        }
    }
    private fun num(k:Num,t:String){
        row(t,cfg[k].toString()){ edit("$t · ${k.range.first}–${k.range.last}",cfg[k].toString(),true){
            val n=it.toIntOrNull()
            if(n!=null && n in k.range){write(k,n);true}else false
        }}
    }
    private fun words(k:Words,t:String) {
        row(t,cfg[k].ifBlank{"Не заданы"}){edit(t,cfg[k]){
            if(it.length>4000 || (k===Keys.badgeServer && it.isNotBlank() && badgeOrigin(it)==null))false
            else{write(k,it);true}
        }}
    }
    private fun hex(k:Hex,t:String) {
        row(t,cfg[k]){edit(t,cfg[k]){val color=k.parse(it);if(color!=null){write(k,color);true}else false}}
    }
    private fun url(s:String){try{a.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(s)))}catch(_:Exception){msg("Браузер недоступен")}}
    private fun render(target:Int){
        page=target
        val wrap=box()
        wrap.setBackgroundColor(surface)
        val title=listOf("MaTcha","Лента","Регион SIM","Внешний вид","Плеер","Огоньки","Значки","Настройки")
        val head=box(true)
        head.setPadding(dp(18),dp(16),dp(18),dp(12))
        head.addView(label(if(page==0)"MaTcha" else "‹  "+title[page],24,ink,true).apply{setOnClickListener{render(0)}},LinearLayout.LayoutParams(0,-2,1f))
        head.addView(label("  Готово  ",15,if(dark)0xffc2eca2.toInt() else ink,true).apply{
            setPadding(0,dp(10),0,dp(10));setOnClickListener{dialog.dismiss()}
        })
        wrap.addView(head)
        val scroll=ScrollView(a)
        body=box()
        body.setPadding(dp(14),dp(8),dp(14),dp(48))
        scroll.addView(body)
        wrap.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        dialog.setContentView(wrap)
        when(page){
            0->{
                val hero=box(true)
                hero.setPadding(dp(14),dp(18),dp(12),dp(18))
                hero.background=bg(0xff30472e.toInt(),26)
                hero.addView(ImageView(a).apply{setImageDrawable(a.applicationInfo.loadIcon(a.packageManager))},LinearLayout.LayoutParams(dp(62),dp(62)))
                val info=box()
                info.setPadding(dp(16),0,0,0)
                info.addView(label("TikTok 48.3.3",19,Color.WHITE,true))
                info.addView(label("MaTcha 0.2.0  ·  встроено",13,0xffcce7bf.toInt()))
                hero.addView(info)
                body.addView(hero,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(16)})
                val hints=listOf("","Фильтры и ограничения",cfg[Keys.regionCode].ifEmpty{"Как в телефоне"},"Цвета, аватары и панель","Волна и таймер перерывов","Напоминание и автоответ","Каталог и частицы","Тема и обновления")
                for(i in 1..7)row(title[i],hints[i]){render(i)}
                note("Режим призрака недоступен в этой сборке. Просмотры и прочтения могут быть видны другим.")
            }
            1->{
                note("Ноль отключает ограничение. Если скрыта вся подборка, оставляем оригинал.")
                flag(Keys.hideAds,"Скрыть рекламу")
                flag(Keys.hideLive,"Скрыть прямые эфиры")
                flag(Keys.hidePhotos,"Скрыть фотопосты")
                flag(Keys.hideStories,"Скрыть истории")
                num(Keys.maxAgeDays,"Максимальный возраст, дни")
                num(Keys.minLikes,"Минимум лайков")
                num(Keys.minViews,"Минимум просмотров")
                num(Keys.minSeconds,"Минимум секунд")
                num(Keys.maxSeconds,"Максимум секунд")
                words(Keys.stopWords,"Стоп-слова через запятую")
            }
            2->{
                note("Перезапустите TikTok после выбора. Меняются ответы Android о регионе. IP и страна аккаунта не меняются.")
                val names=listOf("Как в телефоне")+REGIONS.map { Locale("",it.code).getDisplayCountry(Locale("ru"))+" · "+it.code }
                val codes=listOf("")+REGIONS.map{it.code}
                val selected=codes.indexOf(cfg[Keys.regionCode])
                row("Страна",names.getOrNull(selected)?:cfg[Keys.regionCode]){pick("Страна",names,selected){write(Keys.regionCode,codes[it])}}
                flag(Keys.regionLanguage,"Язык выбранной страны")
                row("Свой регион","Двухбуквенный код страны"){edit("Код страны",cfg[Keys.regionCode]){val code=Keys.regionCode.parse(it);if(code==null)false else{write(Keys.regionCode,code);true}}}
                row("Свой оператор",cfg[Keys.regionOperator].ifEmpty{"MCC + MNC для стран вне списка"}){edit("MCC + MNC",cfg[Keys.regionOperator],true){val op=Keys.regionOperator.parse(it);if(op==null)false else{write(Keys.regionOperator,op);true}}}
            }
            3->{
                note("Экспериментально. Только для распознанных элементов TikTok. Перезапустите приложение после изменения.")
                flag(Keys.materialTikTok,"Стиль Material")
                flag(Keys.fluentTikTokBar,"Скруглённая панель")
                hex(Keys.accent,"Акцент")
                hex(Keys.likeColor,"Цвет лайка")
                choice(Keys.avatarShape,"Форма аватара",listOf("Круг","Скругление","Цветок","Шестиугольник","Сердце","Звезда","Ромб"))
                flag(Keys.avatarSpin,"Вращать аватары")
                num(Keys.avatarRpm,"Оборотов в минуту")
                flag(Keys.hideShop,"Скрыть магазин")
                flag(Keys.hideFriends,"Скрыть вкладку «Друзья»")
                flag(Keys.hidePromos,"Скрыть баннеры")
            }
            4->{
                num(Keys.breakMinutes,"Перерыв через минут")
                note("Функции ниже требуют стандартной шкалы Android. В собственном плеере TikTok могут не работать.")
                flag(Keys.wavyBar,"Волнистая шкала")
                num(Keys.waveHeight,"Высота")
                num(Keys.waveLength,"Длина волны")
                num(Keys.waveSpeed,"Скорость")
                num(Keys.waveThickness,"Толщина")
                flag(Keys.autoScroll,"Автопрокрутка")
                flag(Keys.skipSponsors,"Перемотка по субтитрам","+4 секунды по ключевым словам")
                words(Keys.sponsorWords,"Слова в субтитрах")
            }
            5->streaks()
            6->{
                note("Укажите адрес доверенного каталога workers.dev и перезапустите TikTok. Ник и значок в каталоге публичны.")
                words(Keys.badgeServer,"Адрес сервера")
                flag(Keys.particles,"Частицы")
                badgeOrigin(cfg[Keys.badgeServer])?.let{origin->row("Управление значками","Cloudflare Access"){url("$origin/admin")}}
            }
            7->{
                choice(Keys.theme,"Тема меню",listOf("По умолчанию","Светлая","Тёмная"))
                row("Проверить обновления","GitHub Releases"){
                    Thread{
                        val result=try {fetchLatestRelease()?.takeIf{isNewer(it.version,"0.2.0")} }catch(_:Exception){a.runOnUiThread{msg("Не удалось проверить обновления")};return@Thread}
                        a.runOnUiThread{if(result==null)msg("Установлена последняя версия")else url(result.url)}
                    }.start()
                }
                row("Исходный проект","feath3red/matcha"){url(REPO_URL)}
                note("Настройки сохраняются в этом приложении. При переустановке они могут быть потеряны.")
            }
        }
    }
    private fun streaks(){
        val store=ReplyStore(a)
        val plan=store.plan()
        val minute=cfg[Keys.streakMinute]
        flag(Keys.streakReminder,"Ежедневное напоминание","Разрешите TikTok показывать уведомления"){on->
            if(!on)store.disable()
            Daily.schedule(a);render(5)
        }
        row("Время","%02d:%02d".format(minute/60,minute%60)){
            TimePickerDialog(a,{_,h,m->store.disable();write(Keys.streakMinute,h*60+m);Daily.schedule(a);render(5)},minute/60,minute%60,true).show()
        }
        note("Автоответ возможен при наличии свежего личного уведомления с быстрым ответом. При отсутствии остаётся напоминание. Доставка и продление не гарантируются.")
        if(Build.VERSION.SDK_INT<30){note("Автоответ требует Android 11 или новее.");return}
        val chats=StreakReplies.targets(a).associate{it.id to it.name}
        row("Обновить список","Доступно чатов: "+chats.size){render(5)}
        for((id,name) in chats+plan.selected){
            val on=id in plan.selected
            row((if(on)"✓  " else "")+name,store.status(id).ifEmpty{if(on)"Убрать" else "Выбрать"}){
                store.configure(plan.copy(selected=if(on)plan.selected-id else plan.selected+(id to name),enabled=false));render(5)
            }
        }
        row("Сообщение",plan.message){edit("Сообщение",plan.message){
            if(it.isBlank()||it.length>100)false else{store.configure(plan.copy(message=it,enabled=false));true}
        }}
        if(plan.enabled)row("Отключить автоответ"){store.disable();render(5)}
        else if(cfg[Keys.streakReminder] && plan.selected.isNotEmpty() && plan.selected.all{chats[it.key]==it.value}){
            row("Включить автоответ"){
                AlertDialog.Builder(a).setTitle("Ежедневная отправка")
                    .setMessage("Разрешить отправку «${plan.message}» раз в день при новом уведомлении? Чаты: ${plan.selected.values.joinToString()}. Ручные ответы не учитываются.")
                    .setNegativeButton("Отмена",null).setPositiveButton("Разрешить"){_,_->store.configure(plan.copy(enabled=true,minute=minute));Daily.schedule(a);render(5)}.show()
            }
        }
        note("↗ передано TikTok · × ошибка · — нет уведомления · ? результат неизвестен")
    }
    fun open(){
        dialog.setOnKeyListener{_,key,event->if(key==KeyEvent.KEYCODE_BACK && page!=0){if(event.action==KeyEvent.ACTION_UP)render(0);true}else false}
        render(0)
        dialog.show()
        dialog.window?.apply {
            setLayout(-1,-1)
            statusBarColor=surface;navigationBarColor=surface
            if(Build.VERSION.SDK_INT>=30)decorView.setOnApplyWindowInsetsListener{v,insets->
                val pads=insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(pads.left,pads.top,pads.right,pads.bottom);insets
            }
        }
    }
    companion object {
        fun mount(a:Activity){
            if(a.isFinishing || a.isDestroyed)return
            val root=a.findViewById<FrameLayout>(android.R.id.content) ?: return
            val tag="com.feath3red.matcha.bubble"
            if(root.findViewWithTag<View>(tag)!=null)return
            val p=Panel(a)
            val size=p.dp(44)
            val icon=ImageView(a).apply{
                this.tag=tag
                contentDescription="Настройки MaTcha"
                elevation=p.dp(10).toFloat()
                setImageDrawable(a.applicationInfo.loadIcon(a.packageManager))
                background=p.bg(0xff213422.toInt(),22)
                clipToOutline=true
                alpha=.91f
                setOnClickListener{try{Panel(a).open()}catch(_:Exception){p.msg("Не удалось открыть MaTcha")}}
            }
            val position=p.prefs.getInt("bubble_top",p.dp(115))
            root.addView(icon,FrameLayout.LayoutParams(size,size,Gravity.TOP or Gravity.START).apply{
                leftMargin=p.dp(10);topMargin=position.coerceIn(p.dp(34),maxOf(p.dp(120),root.height-size-p.dp(80)))
            })
            var down=0f
            var start=0
            var moved=false
            icon.setOnTouchListener{v,e->
                val params=v.layoutParams as ViewGroup.MarginLayoutParams
                when(e.actionMasked){
                    MotionEvent.ACTION_DOWN->{down=e.rawY;start=params.topMargin;moved=false}
                    MotionEvent.ACTION_MOVE->{
                        if(abs(e.rawY-down)>p.dp(6))moved=true
                        if(moved){params.topMargin=(start+e.rawY-down).toInt().coerceIn(p.dp(34),maxOf(p.dp(120),root.height-size-p.dp(80)));v.layoutParams=params}
                    }
                    MotionEvent.ACTION_UP->if(moved)p.prefs.edit().putInt("bubble_top",params.topMargin).apply()else v.performClick()
                };true
            }
        }
    }
}
