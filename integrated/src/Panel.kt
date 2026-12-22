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

internal class Panel(private val a: ModScreen) {
    private val prefs=Matcha.prefs(a)
    private val cfg get()=Matcha.config
    private var colors=tones(a)
    private val surface get()=colors.surface
    private val tile get()=colors.tile
    private val ink get()=colors.text
    private val subtle get()=colors.sub
    private fun builder()=AlertDialog.Builder(a,if(colors.dark)android.R.style.Theme_Material_Dialog_Alert else android.R.style.Theme_Material_Light_Dialog_Alert)
    private fun decorate(d:Dialog){
        d.window?.apply{
            setBackgroundDrawable(bg(tile,28))
            decorView.arrive()
        }
        if(d is AlertDialog)for(i in -3..-1)d.getButton(i)?.setTextColor(colors.hi)
    }
    private lateinit var body: LinearLayout
    var page=0; private set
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
        val col=box().apply{setPadding(0,0,dp(8),0)}
        col.addView(label(title,16,ink,true))
        if(sub.isNotBlank())col.addView(label(sub,13,subtle).apply{setPadding(0,dp(4),0,0)})
        v.addView(col,LinearLayout.LayoutParams(0,-2,1f))
        if(action!=null){v.addView(Symbol(a,0,subtle),dp(20),dp(20));v.press{try{action()}catch(_:Exception){msg("Не удалось выполнить действие")}}}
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
        val sw=PillSwitch(a,cfg[k]){b->write(k,b);after?.invoke(b)}.apply{contentDescription=t}
        r.addView(sw,dp(52),dp(32));r.press{sw.toggle()}
    }
    private fun pick(title:String,values:List<String>,index:Int,on:(Int)->Unit){
        builder().setTitle(title).setSingleChoiceItems(values.toTypedArray(),index){d,i->
            d.dismiss();on(i);render(page)
        }.setNegativeButton("Отмена",null).show().also{decorate(it)}
    }
    private fun choice(k:Choice,t:String,labels:List<String>){
        val i=k.options.indexOf(cfg[k])
        row(t,labels[i]){pick(t,labels,i){write(k,k.options[it])}}
    }
    private fun edit(t:String,old:String,numeric:Boolean=false,save:(String)->Boolean){
        val input=EditText(a).apply{setTextColor(ink);setPadding(dp(22),dp(15),dp(22),dp(15));setText(old);if(numeric)inputType=InputType.TYPE_CLASS_NUMBER;selectAll()}
        val d=builder().setTitle(t).setView(input).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null).show()
        decorate(d);d.getButton(-1).setOnClickListener{
            try {if(save(input.text.toString().trim())){d.dismiss();render(page)}else input.error="Проверьте значение"}
            catch(_:Exception){msg("Не удалось сохранить")}
        }
    }
    private fun num(k:Num,t:String){
        if(k===Keys.waveHeight||k===Keys.waveThickness||k===Keys.waveLength||k===Keys.waveSpeed){
            val current=cfg[k]
            val card=box().apply{background=bg(tile,22);setPadding(dp(16),dp(11),dp(16),dp(5))}
            val head=box(true)
            head.addView(label(t,16,ink,true),LinearLayout.LayoutParams(0,-2,1f))
            val value=label(current.toString(),15,colors.hi,true);head.addView(value)
            card.addView(head)
            val slider=SeekBar(a).apply{
                contentDescription=t
                max=k.range.last-k.range.first;progress=current-k.range.first
                thumbTintList=android.content.res.ColorStateList.valueOf(colors.hi)
                progressTintList=android.content.res.ColorStateList.valueOf(colors.hi)
                progressBackgroundTintList=android.content.res.ColorStateList.valueOf(colors.chip)
            }
            slider.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onStartTrackingTouch(v:SeekBar){}
                override fun onStopTrackingTouch(v:SeekBar){}
                override fun onProgressChanged(v:SeekBar,n:Int,fromUser:Boolean){
                    if(!fromUser)return
                    val result=n+k.range.first;write(k,result);value.text=result.toString()
                    body.findViewWithTag<View>("preview")?.invalidate()
                }
            })
            card.addView(slider,-1,dp(42))
            body.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(7)})
            return
        }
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
    private fun section(title:String){
        body.addView(label(title,14,colors.hi,true).apply{setPadding(dp(7),dp(19),0,dp(10))})
    }
    private fun icon(kind:Int):FrameLayout=FrameLayout(a).apply{
        background=bg(colors.chip,24)
        addView(Symbol(a,kind,ink),FrameLayout.LayoutParams(dp(21),dp(21),Gravity.CENTER))
    }
    private fun links(vararg ids:Int){
        val group=box().apply{background=bg(tile,29)}
        for(id in ids){
            val v=box(true).apply{setPadding(dp(16),dp(12),dp(18),dp(12))}
            v.addView(icon(id),dp(44),dp(44))
            val col=box().apply{setPadding(dp(14),0,dp(6),0)}
            col.addView(label(titles[id],16,ink,true))
            if(hints[id].isNotBlank())col.addView(label(hints[id],14,subtle).apply{setPadding(0,dp(3),0,0)})
            v.addView(col,LinearLayout.LayoutParams(0,-2,1f))
            v.addView(Symbol(a,0,subtle),dp(19),dp(19))
            v.press{
                when(id){9->url("https://t.me/matchamod");10->url(REPO_URL);else->render(id)}
            }
            group.addView(v,-1,-2)
        }
        body.addView(group,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(10)})
    }
    private fun grid(i:Int,j:Int){
        val pair=box(true)
        pair.isBaselineAligned=false
        for(id in listOf(i,j)){
            val v=box().apply{background=bg(tile,28);minimumHeight=dp(134);setPadding(dp(16),dp(15),dp(10),dp(15))}
            v.addView(icon(id),dp(43),dp(43))
            v.addView(label(titles[id],16,ink,true).apply{setPadding(0,dp(15),0,dp(2))})
            v.addView(label(hints[id],13,subtle))
            v.press{render(id)}
            pair.addView(v,LinearLayout.LayoutParams(0,-1,1f).apply{if(id==i)rightMargin=dp(5)else leftMargin=dp(5)})
        }
        body.addView(pair,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(10)})
    }
    private val titles=listOf("MaTcha","Лента","Регион SIM","Внешний вид","Плеер","Огоньки","Значки","Настройки","Режим призрака","Мы в Telegram","GitHub проекта","Частые вопросы")
    private val hints get()=listOf("","Фильтры и реклама",cfg[Keys.regionCode].ifEmpty{"Как в телефоне"},"Цвета и аватарки","Полоса и скорость",
        if(cfg[Keys.streakReminder])"Каждый день в "+time() else "Напоминание выключено","Каталог и частицы","Тема, экспорт и импорт","Недоступен в этой версии","@matchamod","feath3red/matcha","")
    private fun time()="%02d:%02d".format(Locale.ROOT,cfg[Keys.streakMinute]/60,cfg[Keys.streakMinute]%60)
    private fun checkUpdate(){
        msg("Проверяю обновления…")
        Thread{
            val result=try{fetchLatestRelease()?.takeIf{isNewer(it.version,"0.3.0")}}catch(_:Exception){a.runOnUiThread{msg("GitHub недоступен")};return@Thread}
            a.runOnUiThread{if(!a.isDestroyed){if(result==null)msg("Обновлений MaTcha нет")else url(result.url)}}
        }.start()
    }
    private fun home(parent:LinearLayout){
        val hero=box().apply{
            gravity=Gravity.CENTER_HORIZONTAL
            setPadding(dp(12),dp(46),dp(12),dp(29))
        }
        hero.addView(Bloom(a),dp(116),dp(116))
        hero.addView(label("MaTcha",36,ink,true).apply{gravity=Gravity.CENTER;setPadding(0,dp(12),0,0)})
        hero.addView(label("v0.3.0  •  TikTok 48.3.3",14,ink).apply{gravity=Gravity.CENTER;setPadding(0,dp(3),0,dp(20))})
        val update=box(true).apply{
            background=bg(surface,28)
            setPadding(dp(20),0,dp(22),0)
            addView(Symbol(a,12,ink),dp(20),dp(20))
            addView(label("Проверить обновления",15,ink,true).apply{setPadding(dp(9),0,0,0)})
            press{checkUpdate()}
        }
        hero.addView(update,-2,dp(44));parent.addView(hero,-1,-2)
        body.background=bg(surface,32).apply{cornerRadii=FloatArray(8){if(it<4)dp(32).toFloat()else 0f}}
        body.setPadding(dp(16),dp(27),dp(16),dp(38))
        grid(1,3);grid(4,5)
        links(8,7)
        links(2,6)
        section("Сообщество");links(9,10,11)
    }
    private var scroll:ScrollView?=null
    private var homeOffset=0
    fun back():Boolean{if(page==0)return false;render(0);return true}
    fun render(target:Int){
        val previous=page
        val lastY=scroll?.scrollY?:0
        if(previous==0)homeOffset=lastY
        page=target
        colors=tones(a)
        val wrap=box()
        val home=page==0
        val cover=if(home)colors.hero else surface
        wrap.setBackgroundColor(cover)
        a.window.apply{
            statusBarColor=cover;navigationBarColor=surface
            decorView.systemUiVisibility=if(colors.dark)0 else View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        if(Build.VERSION.SDK_INT>=30)wrap.setOnApplyWindowInsetsListener{v,ins->
            val b=ins.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
            v.setPadding(b.left,b.top,b.right,b.bottom);ins
        }
        if(!home){
            val head=box(true).apply{setPadding(dp(8),dp(10),dp(14),dp(10))}
            val back=FrameLayout(a).apply{
                addView(Symbol(a,13,ink),FrameLayout.LayoutParams(dp(26),dp(26),Gravity.CENTER))
                contentDescription="Назад";press{render(0)}
            }
            head.addView(back,dp(48),dp(48))
            head.addView(label(titles[page],23,ink,true).apply{setPadding(dp(6),0,0,0)},LinearLayout.LayoutParams(0,-2,1f))
            wrap.addView(head,-1,-2)
        }
        val sc=ScrollView(a).apply{isVerticalScrollBarEnabled=false;isFillViewport=true}
        val column=box().apply{gravity=Gravity.TOP}
        body=box()
        body.setPadding(dp(16),dp(8),dp(16),dp(40))
        sc.addView(column,-1,-2)
        wrap.addView(sc,LinearLayout.LayoutParams(-1,0,1f))
        when(page){
            0->home(column)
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
                note("Для полного применения перезапустите TikTok. Некоторые экраны могут сохранить своё оформление.")
                flag(Keys.materialTikTok,"Стиль Material You","Тёмные поверхности и акценты MaTcha")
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
                section("Шкала воспроизведения")
                body.addView(WavePreview(a).apply{tag="preview";background=bg(tile,26);contentDescription="Предпросмотр волны"},LinearLayout.LayoutParams(-1,dp(70)).apply{bottomMargin=dp(10)})
                flag(Keys.wavyBar,"Волнистая шкала","Видна на видео даже при паузе")

                num(Keys.waveHeight,"Высота")
                num(Keys.waveLength,"Длина волны")
                num(Keys.waveSpeed,"Скорость")
                num(Keys.waveThickness,"Толщина")
                section("Воспроизведение")
                choice(Keys.holdSpeed,"Скорость при удержании края",listOf("1,5×","2×","2,5×","3×"))
                num(Keys.breakMinutes,"Интервал перерывов в минутах")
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
                choice(Keys.theme,"Тема MaTcha",listOf("Системная","Светлая","Тёмная"))
                if(Build.VERSION.SDK_INT>=31)flag(Keys.dynamicColor,"Цвета Material You","Палитра обоев с оттенком матчи"){render(7)}
                row("Экспорт настроек","Сохранить файл JSON"){a.choose(1)}
                row("Импорт настроек","Заменить параметры из файла JSON"){a.choose(2)}
                note("Чаты, стикеры, автоответ и сервер значков в файл не попадают.")
                row("Проверить обновления","MaTcha 0.3.0"){checkUpdate()}
                section("За этот запуск")
                row("Плеер",if(Film.events>0)"Событий воспроизведения — ${Film.events}" else "Событий пока нет")
                row("Лента","Подборок — ${Feed.batches.get()} · скрыто — ${Feed.removed.get()}")
            }
            8->{
                note("В этой версии нет защиты от отметок о прочтении и просмотрах. Другие пользователи могут видеть вашу активность.")
                row("Параметры TikTok","Откройте раздел «Конфиденциальность» в настройках TikTok, чтобы управлять статусом активности и историей просмотров.")
            }
            11->{
                row("Где теперь меню?","Откройте «Настройки и конфиденциальность» и нажмите «Настройки Мода».")
                row("Почему видны старые видео?","Фильтр меняет полученную подборку. Когда ни один ролик не проходит фильтры, остаётся исходная лента.")
                row("Как проверить волну?","Откройте обычный видеоролик в ленте, затем проверьте число событий в разделе «Настройки».")
                row("Почему нет чата?","Нужно свежее уведомление TikTok с кнопкой быстрого ответа. Для файла нужен ответ с поддержкой картинок.")
            }
        }
        column.addView(body,-1,-2)
        a.setContentView(wrap)
        val y=when{previous==page->lastY;home->homeOffset;else->0}
        if(y>0)sc.post{sc.scrollTo(0,y)}
        if(scroll==null||previous!=page){
            if(home)column.getChildAt(0).arrive()
            body.arrive(0,if(home)-18 else 24)
            for(i in 0 until minOf(body.childCount,7))body.getChildAt(i).arrive(28L*i)
        }
        scroll=sc
    }
    private fun streaks(){
        val store=ReplyStore(a)
        val plan=store.plan()
        val minute=cfg[Keys.streakMinute]
        flag(Keys.streakReminder,"Ежедневное напоминание","Разрешите TikTok показывать уведомления"){on->
            if(!on)store.disable()
            Daily.schedule(a);render(5)
        }
        row("Время отправки",time()+" · ежедневно"){
            TimePickerDialog(a,if(colors.dark)android.R.style.Theme_Material_Dialog_Alert else android.R.style.Theme_Material_Light_Dialog_Alert,{_,h,m->store.disable();write(Keys.streakMinute,h*60+m);Daily.schedule(a);render(5)},minute/60,minute%60,true).also{it.show();decorate(it)}
        }
        note("Автоответ возможен при наличии свежего личного уведомления с быстрым ответом. При отсутствии остаётся напоминание. Доставка и продление не гарантируются.")
        if(Build.VERSION.SDK_INT<30){note("Автоответ требует Android 11 или новее.");return}
        if(Build.VERSION.SDK_INT>=31&&!Daily.precise(a)){
            row("Разрешить точное время","Без разрешения Android может задержать сигнал"){
                a.startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+a.packageName)))
            }
        }
        if(!a.getSystemService(NotificationManager::class.java).areNotificationsEnabled()){
            row("Открыть уведомления","Разрешите уведомления TikTok"){a.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,a.packageName))}
        }
        val targets=StreakReplies.targets(a)
        val media=plan.sticker.isNotEmpty()
        row("Стикер из файла",if(media)"Выбран · "+plan.mime else "Выбрать PNG, WebP или GIF"){a.choose(3)}
        if(media){
            val iv=ImageView(a)
            body.addView(iv,-1,dp(96))
            Thread{
                try{
                    val bitmap=a.contentResolver.openInputStream(Uri.parse(plan.sticker))?.use{
                        BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=4})
                    }
                    a.runOnUiThread{if(bitmap!=null)iv.setImageBitmap(bitmap)}
                }catch(_:Exception){}
            }.start()
            row("Вернуться к тексту",plan.message){
                store.configure(plan.copy(sticker="",mime="",enabled=false))
                runCatching{a.contentResolver.releasePersistableUriPermission(Uri.parse(plan.sticker),Intent.FLAG_GRANT_READ_URI_PERMISSION)}
                render(5)
            }
            note("Файл передаётся как картинка, только если TikTok разрешает такой ответ. Здесь нет доступа к избранным стикерам TikTok.")
        }
        val chats=targets.filter{!media||it.accepts(plan.mime)}.associate{it.id to it.name}
        if(media && chats.isEmpty())note("Сейчас ни один быстрый ответ не принимает этот формат. Отправка файла недоступна.")

        row("Обновить список","Доступно чатов: "+chats.size){render(5)}
        for((id,name) in chats+plan.selected){
            val on=id in plan.selected
            row((if(on)"✓  " else "")+name,store.status(id).ifEmpty{if(on)"Убрать" else "Выбрать"}){
                store.configure(plan.copy(selected=if(on)plan.selected-id else plan.selected+(id to name),enabled=false));render(5)
            }
        }
        if(!media)row("Сообщение",plan.message){edit("Сообщение",plan.message){
            if(it.isBlank()||it.length>100)false else{store.configure(plan.copy(message=it,enabled=false));true}
        }}
        if(plan.enabled)row("Отключить автоответ"){store.disable();render(5)}
        else if(cfg[Keys.streakReminder] && plan.selected.isNotEmpty() && plan.selected.all{chats[it.key]==it.value}){
            row("Включить автоответ"){
                builder().setTitle("Ежедневная отправка")
                    .setMessage("Разрешить отправку ${if(media)"выбранной картинки" else "«${plan.message}»"} в ${time()} ежедневно при новом уведомлении? Чаты: ${plan.selected.values.joinToString()}. Ручные ответы не учитываются.")
                    .setNegativeButton("Отмена",null).setPositiveButton("Разрешить"){_,_->store.configure(plan.copy(enabled=true,minute=minute));Daily.schedule(a);render(5)}.show().also{decorate(it)}
            }
        }
        note("↗ передано TikTok · × ошибка · — нет уведомления · ? результат неизвестен")
    }
}
