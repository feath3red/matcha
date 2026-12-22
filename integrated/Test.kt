import com.feath3red.matcha.*
import com.feath3red.matcha.hooks.*
data class Post(val desc:String, val createTime:Long, val isAd:Boolean=false)
fun main(){
 val now=System.currentTimeMillis()/1000
 val ad=Post("publicity",now,true)
 val good=Post("new",now)
 val stale=Post("old",now-4*86400)
 val words=Post("промокод",now)
 val field=Matcha::class.java.getDeclaredField("config")
 field.isAccessible=true
 field.set(null,Snapshot(mapOf("max_age_days" to 1,"stop_words" to "Промокод","region_code" to "JP")))
 check(Feed.filter(listOf(good,stale,ad,words))==listOf(good))
 check(Feed.filter(listOf(stale))==listOf(stale))
 check(RegionHooks.getDefault().country=="JP")
 check(isNewer("v0.2.1","0.2.0")&&!isNewer("v0.1.1","0.2.0"))
 println("Tested filters, fallback, region, update comparison")
}
