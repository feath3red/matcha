package com.feath3red.matcha.hooks
import android.app.*
import android.content.*
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import com.feath3red.matcha.*
import org.json.JSONObject

class ModScreen:Activity(){
    internal lateinit var panel:Panel
    override fun onCreate(state:Bundle?){
        setTheme(android.R.style.Theme_Material_NoActionBar)
        super.onCreate(state)
        Matcha.sync(this)
        panel=Panel(this)
        panel.render(state?.getInt("screen")?:0)
        if(Build.VERSION.SDK_INT>=33)onBackInvokedDispatcher.registerOnBackInvokedCallback(0){back()}
    }
    private fun back(){if(!panel.back())finish()}
    override fun onBackPressed(){back()}
    override fun onSaveInstanceState(out:Bundle){out.putInt("screen",panel.page);super.onSaveInstanceState(out)}
    override fun onResume(){super.onResume();if(panel.page==5){Daily.schedule(this);panel.render(5)}}
    fun choose(code:Int){
        val i=Intent(if(code==1)Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(if(code==3)"image/*" else "application/json")
        if(code==1)i.putExtra(Intent.EXTRA_TITLE,"MaTcha.json")
        if(code==3)i.putExtra(Intent.EXTRA_MIME_TYPES,arrayOf("image/webp","image/png","image/gif"))
        startActivityForResult(i,code)
    }
    private fun tell(s:String){Toast.makeText(this,s,Toast.LENGTH_LONG).show()}
    override fun onActivityResult(request:Int,result:Int,data:Intent?){
        super.onActivityResult(request,result,data)
        if(result!=RESULT_OK)return
        val uri=data?.data?:return
        if(uri.scheme!="content")return
        try{
            if(request==3){
                val mime=contentResolver.getType(uri)?:return
                require(mime in listOf("image/webp","image/png","image/gif"))
                requireNotNull(contentResolver.openFileDescriptor(uri,"r")).use{require(it.statSize in 1L..8_388_608L)}
                val bounds=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
                requireNotNull(contentResolver.openInputStream(uri)).use{android.graphics.BitmapFactory.decodeStream(it,null,bounds)}
                require(bounds.outWidth in 1..4096 && bounds.outHeight in 1..4096 && bounds.outMimeType==mime)
                contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val store=ReplyStore(this)
                val old=store.plan()
                store.configure(old.copy(sticker=uri.toString(),mime=mime,enabled=false))
                if(old.sticker.isNotEmpty()&&old.sticker!=uri.toString())runCatching{
                    contentResolver.releasePersistableUriPermission(Uri.parse(old.sticker),Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                panel.render(5);return
            }
            val prefs=Matcha.prefs(this)
            val keys=Keys.all.filter{it!==Keys.streakReminder&&it!==Keys.badgeServer&&it !in Keys.ghost}
            if(request==1){
                val json=JSONObject()
                for(k in keys)json.put(k.id,Matcha.config[k])
                requireNotNull(contentResolver.openOutputStream(uri,"wt")).use{it.write(json.toString(2).toByteArray())}
                tell("Настройки сохранены");return
            }
            if(request==2){
                val raw=requireNotNull(contentResolver.openInputStream(uri)).bufferedReader().use { r->
                    val block=CharArray(4096)
                    buildString{while(true){val n=r.read(block);if(n<0)break;append(block,0,n);require(length<=65536)}}
                }
                val json=JSONObject(raw)
                val e=prefs.edit()
                var count=0
                for(k in keys)if(json.has(k.id)){
                    val v=requireNotNull(k.parse(json.get(k.id)))
                    when(v){is Boolean->e.putBoolean(k.id,v);is Int->e.putInt(k.id,v);else->e.putString(k.id,v.toString())}
                    count++
                }
                require(count>0)
                ReplyStore(this).disable();e.apply();Matcha.sync(this);Daily.schedule(this)
                panel.render(7);tell("Восстановлено настроек — $count. Автоответ отключён.")
            }
        }catch(_:Exception){tell("Не удалось обработать файл. Проверьте формат и доступ.")}
    }
}
