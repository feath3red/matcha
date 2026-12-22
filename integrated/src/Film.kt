package com.feath3red.matcha.hooks

import android.animation.ValueAnimator
import android.graphics.*
import android.graphics.drawable.Drawable
import android.os.*
import android.view.*
import android.view.accessibility.AccessibilityNodeInfo
import com.feath3red.matcha.*
import java.lang.ref.WeakReference
import kotlin.math.*

internal class Ribbon(private val dp:Float) {
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND}
    private val path=Path()
    fun paint(c:Canvas,w:Int,h:Int,f:Float,waveTint:Int,now:Long):Boolean{
        val cfg=Matcha.config
        val velocity=if(ValueAnimator.areAnimatorsEnabled())cfg[Keys.waveSpeed] else 0
        val phase=now%8000L*velocity*2*PI/8000.0
        val start=12f*dp
        val last=w-start
        if(last<=start)return false
        val end=start+(last-start)*f.coerceIn(0f,1f)
        val mid=h/2f
        val amp=dp*cfg[Keys.waveHeight]
        val thickness=dp*cfg[Keys.waveThickness]
        val wave=dp*cfg[Keys.waveLength]
        var x=start
        path.rewind()
        path.moveTo(x,mid)
        while(x<last){
            x=min(last,x+dp*1.25f)
            val taper=min(1f,min(last-x,x-start)/(dp*6))
            path.lineTo(x,mid+amp*taper*sin((x-start)*2*PI/wave-phase).toFloat())
        }
        pen.strokeWidth=thickness+dp*2;pen.color=0x800a100a.toInt();c.drawPath(path,pen)
        pen.strokeWidth=thickness;pen.color=0x99e2f1d9.toInt();c.drawPath(path,pen)
        c.save();c.clipRect(0f,0f,end,h.toFloat());pen.color=waveTint;c.drawPath(path,pen);c.restore()
        pen.color=0xff172015.toInt();pen.strokeWidth=dp*7;c.drawLine(end,mid-amp-3*dp,end,mid+amp+3*dp,pen)
        pen.color=0xffe1f7ce.toInt();pen.strokeWidth=dp*4;c.drawLine(end,mid-amp-3*dp,end,mid+amp+3*dp,pen)
        return velocity>0
    }
}
internal class WavePreview(c:android.content.Context):View(c){
    private val ribbon=Ribbon(resources.displayMetrics.density)
    override fun onDraw(c:Canvas){
        if(ribbon.paint(c,width,height,.61f,tones(context).accent,SystemClock.uptimeMillis()) && isShown)postInvalidateDelayed(32)
    }
}

private class Strip(val host:View):Drawable(),View.OnLayoutChangeListener,View.OnAttachStateChangeListener{
    private val dp=host.resources.displayMetrics.density
    private val ribbon=Ribbon(dp)
    var progress=0f
    var waveTint=tones(host.context).accent
    fun place(){
        val y=IntArray(2);host.getLocationInWindow(y)
        val root=host.rootView
        val system=host.rootWindowInsets?.systemWindowInsetBottom?:0
        val nav=if(y[1]+host.height>=root.height-system-16*dp) (system+54*dp).toInt() else 0
        val bottom=host.height-nav
        setBounds(0,bottom-(36*dp).toInt(),host.width,bottom)
    }
    fun attach(){place();host.overlay.add(this);host.addOnLayoutChangeListener(this);host.addOnAttachStateChangeListener(this)}
    fun remove(){host.overlay.remove(this);host.removeOnLayoutChangeListener(this);host.removeOnAttachStateChangeListener(this)}
    override fun onViewAttachedToWindow(v:View){}
    override fun onViewDetachedFromWindow(v:View){Film.release(v)}
    override fun onLayoutChange(v:View,l:Int,t:Int,r:Int,b:Int,l0:Int,t0:Int,r0:Int,b0:Int){place()}
    private val frame=Runnable{invalidateSelf()}
    override fun draw(c:Canvas){
        if(!Matcha.config[Keys.wavyBar]||bounds.isEmpty)return
        c.save();c.translate(0f,bounds.top.toFloat())
        val motion=ribbon.paint(c,bounds.width(),bounds.height(),progress,waveTint,SystemClock.uptimeMillis())
        c.restore()
        if(motion && host.isShown && host.hasWindowFocus()) scheduleSelf(frame,SystemClock.uptimeMillis()+32)
    }
    override fun setAlpha(v:Int){}
    override fun setColorFilter(f:ColorFilter?){}
    override fun getOpacity()=PixelFormat.TRANSLUCENT
}

/** 48.3.3 supplies position and duration as two longs. No dependence on native scrubber visibility. */
object Film{
    private val main by lazy { Handler(Looper.getMainLooper()) }
    private var layer:Strip?=null
    private var fallback=WeakReference<View>(null)
    private var current=WeakReference<View>(null)
    private var cell=WeakReference<Any>(null)
    private var method:java.lang.reflect.Method?=null
    private var clip:String?=null
    private var ratio=0f
    private var advanced=false
    @Volatile var events=0
    @Volatile var attached=false
    private fun ui(block:()->Unit){
        val safe=Runnable{try{block()}catch(_:Exception){}}
        if(Looper.myLooper()==Looper.getMainLooper())safe.run() else main.post(safe)
    }
    private fun view(source:Any):View?{
        if(source===cell.get())current.get()?.let{return it}
        if(method?.declaringClass?.isInstance(source)!=true)method=source.javaClass.getMethod("getRootView")
        return method?.invoke(source) as? View
    }
    fun pager(v:View){if(v.isShown)fallback=WeakReference(v)}
    fun release(v:View){
        if(layer?.host===v){layer?.remove();layer=null;attached=false}
        if(current.get()===v){current.clear();cell.clear()}
    }
    private fun present(v:View){
        if(!Matcha.config[Keys.wavyBar]){layer?.remove();layer=null;attached=false;return}
        if(!v.isAttachedToWindow || !v.isShown)return
        if(layer?.host!==v){layer?.remove();layer=Strip(v).also{it.attach()};attached=true}
        layer?.apply{progress=ratio;invalidateSelf()}
    }
    fun refresh(){current.get()?.let{v->layer?.waveTint=tones(v.context).accent;present(v);layer?.place()}}
    private fun display(source:Any,id:String?,time:Long?,total:Long?){
        val v=view(source)?:return
        if(!v.isShown||!v.isAttachedToWindow)return
        if(current.get()!==v || (id!=null&&id!=clip)){ratio=0f;advanced=false}
        cell=WeakReference(source);current=WeakReference(v)
        if(id!=null)clip=id
        if(time!=null&&total!=null&&total>0){events++;ratio=fraction(time,total)}
        present(v)
    }
    internal fun fraction(time:Long,total:Long)=if(total>0)(time.toDouble()/total).toFloat().coerceIn(0f,1f) else 0f
    @JvmStatic fun advance(src:Any?,id:String?,time:Long,total:Long){if(src!=null)ui{display(src,id,time,total)}}
    @JvmStatic fun clock(src:Any?,id:String?,time:Long,total:Long)=ui{
        if(total>0){
            events++
            val v=current.get()?.takeIf{it.isShown && (clip==null||id==clip)} ?: fallback.get()?.takeIf{it.isShown && it.hasWindowFocus()}
            if(v!=null){ratio=fraction(time,total);present(v)}
        }
    }
    @JvmStatic fun first(src:Any?){if(src!=null)ui{display(src,null,null,null)}}
    @JvmStatic fun resume(src:Any?,id:String?){if(src!=null)ui{display(src,id,null,null)}}
    @JvmStatic fun stop(src:Any?,id:String?)=ui{
        if(src===cell.get()&&(id==null||id==clip))current.get()?.let{release(it)}
    }
    @JvmStatic fun hold(request:Float):Float=if(request==2f) Matcha.config[Keys.holdSpeed].toFloatOrNull()?:request else request
    @JvmStatic fun complete(src:Any?,id:String?)=ui{
        val v=current.get()
        if(v!=null&&src===cell.get()&&!advanced&&(id==null||clip==null||clip==id)&&Matcha.config[Keys.autoScroll]){
            val pager=generateSequence(v){it.parent as? View}.firstOrNull{it.javaClass.simpleName=="VerticalViewPager"}
            if(pager!=null&&pager.hasWindowFocus()&&v.isShown){
                val index=pager.javaClass.getMethod("getCurrentItem")
                val n=index.invoke(pager) as Int
                advanced=true
                pager.post{runCatching{
                    if(src===cell.get()&&v.isShown&&v.hasWindowFocus()&&index.invoke(pager)==n&&Matcha.config[Keys.autoScroll])
                        pager.javaClass.getMethod("setCurrentItem",Integer.TYPE).invoke(pager,n+1)
                }}
            }
        }
    }
}
