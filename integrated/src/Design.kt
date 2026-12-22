package com.feath3red.matcha.hooks

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.*
import android.os.*
import android.view.*
import android.view.animation.*
import android.widget.*
import com.feath3red.matcha.*
import kotlin.math.*

internal fun Context.d(i:Int)=(resources.displayMetrics.density*i).roundToInt()
internal fun tone(a:Int,b:Int,t:Float):Int = Color.rgb(
    (Color.red(a)*(1-t)+Color.red(b)*t).roundToInt(),
    (Color.green(a)*(1-t)+Color.green(b)*t).roundToInt(),
    (Color.blue(a)*(1-t)+Color.blue(b)*t).roundToInt())
internal class Tones(val dark:Boolean,val accent:Int){
    val surface=if(dark)tone(0xff0c0f0e.toInt(),accent,.023f) else tone(Color.WHITE,accent,.04f)
    val tile=if(dark)tone(0xff171c1a.toInt(),accent,.055f) else Color.WHITE
    val hero=if(dark)tone(0xff121c15.toInt(),accent,.17f) else tone(Color.WHITE,accent,.18f)
    val chip=if(dark)tone(0xff171e18.toInt(),accent,.19f) else tone(Color.WHITE,accent,.19f)
    val text=if(dark)0xffe6efe4.toInt() else 0xff18251b.toInt()
    val sub=if(dark)0xffbcc8be.toInt() else 0xff48554a.toInt()
    val hi=if(dark)tone(accent,Color.WHITE,.36f) else tone(accent,Color.BLACK,.55f)
}
internal fun tones(c:Context):Tones{
    val cfg=Matcha.config
    val dark=when(cfg[Keys.theme]){"light"->false;"system"->c.resources.configuration.uiMode and 48!=16;else->true}
    val base=Color.parseColor(cfg[Keys.accent])
    val accent=if(Build.VERSION.SDK_INT>=31&&cfg[Keys.dynamicColor])
        runCatching{tone(c.getColor(android.R.color.system_accent1_200),base,.25f)}.getOrDefault(base) else base
    return Tones(dark,accent)
}
internal fun Context.rounded(color:Int,r:Int)=GradientDrawable().apply{
    setColor(color);cornerRadius=d(r).toFloat()
}
internal fun View.press(click:()->Unit){
    isFocusable=true
    foreground=RippleDrawable(ColorStateList.valueOf(0x28b3dc92),null,context.rounded(Color.WHITE,25))
    setOnClickListener{click()}
    setOnTouchListener { view,event->
        if(ValueAnimator.areAnimatorsEnabled())when(event.actionMasked){
            MotionEvent.ACTION_DOWN->view.animate().scaleX(.965f).scaleY(.965f).setInterpolator(DecelerateInterpolator()).setDuration(95).start()
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->view.animate().scaleX(1f).scaleY(1f).setInterpolator(OvershootInterpolator(1.45f)).setDuration(265).start()
        };false
    }
}
internal fun View.arrive(delay:Long=0,side:Int=0){
    if(!ValueAnimator.areAnimatorsEnabled())return
    alpha=0f;translationX=context.d(side).toFloat();translationY=if(side==0)context.d(14).toFloat()else 0f
    animate().alpha(1f).translationY(0f).translationX(0f).setDuration(320).setStartDelay(delay)
        .setInterpolator(PathInterpolator(.2f,0f,0f,1f)).withEndAction{animate().startDelay=0}.start()
}
private var logo:Bitmap?=null
internal fun brand(c:Context):Bitmap?{
    if(logo==null)logo=runCatching{c.assets.open("matcha/mark.png").use{
        BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=4})}}.getOrNull()
    return logo
}
internal class Bloom(c:Context):View(c){
    private val icon=brand(c)
    private val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val path=Path()
    private val dest=RectF()
    init{importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_NO}
    override fun onDraw(canvas:Canvas){
        val motion=ValueAnimator.areAnimatorsEnabled()
        val t=if(motion)(SystemClock.uptimeMillis()%10000)*PI/5000 else 0.0
        val r=width*.5f
        path.reset()
        for(i in 0..180){
            val a=i*PI/90;val length=r*(.966+.029*cos(a*12+t)*(.72+.28*cos(t))+.005*cos(4*a))
            val x=r+(length*cos(a)).toFloat();val y=r+(length*sin(a)).toFloat()
            if(i==0)path.moveTo(x,y) else path.lineTo(x,y)
        }
        path.close();p.color=0xff0c110f.toInt();canvas.drawPath(path,p)
        val pad=r*.11f;dest.set(pad,pad,width-pad,height-pad)
        if(icon!=null)canvas.drawBitmap(icon,null,dest,p)
        if(isShown&&motion&&hasWindowFocus())postInvalidateDelayed(42)
    }
}
internal class Symbol(c:Context,kind:Int,color:Int):View(c){
    private val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{this.color=color;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND;strokeWidth=2f}
    private val path=Path().apply {
        fillType=Path.FillType.EVEN_ODD
        fun dot(x:Float,y:Float,r:Float)=addCircle(x,y,r,Path.Direction.CW)
        fun line(x:Float,y:Float,a:Float,b:Float){moveTo(x,y);lineTo(a,b)}
        when(kind){
            1->{p.style=Paint.Style.STROKE;line(3f,6f,21f,6f);line(7f,12f,17f,12f);line(10.5f,18f,13.5f,18f)}
            2->{p.style=Paint.Style.STROKE;dot(12f,12f,9f);addOval(8f,3f,16f,21f,Path.Direction.CW);line(3f,12f,21f,12f)}
            3->{moveTo(12f,22f);cubicTo(-2f,22f,-1f,2f,12f,2f);cubicTo(24f,2f,26f,16f,16f,16f);cubicTo(10f,16f,18f,22f,12f,22f);close()
                dot(6f,11f,1.5f);dot(9f,7f,1.5f);dot(14f,6.5f,1.5f);dot(18f,10f,1.5f)}
            4->{moveTo(6f,4f);lineTo(20f,12f);lineTo(6f,20f);close()}
            5->{moveTo(12f,1f);cubicTo(26f,11f,21f,22f,12f,22f);cubicTo(3f,22f,1f,13f,7f,7f);cubicTo(9f,14f,16f,11f,12f,1f);close()}
            6->{moveTo(2f,9f);lineTo(22f,9f);lineTo(12f,21f);close();moveTo(2f,7f);lineTo(6f,3f);lineTo(18f,3f);lineTo(22f,7f);close()}
            7->{p.style=Paint.Style.STROKE;for(i in 0..2){val y=5f+i*7f;val x=if(i==1)8f else 16f;line(3f,y,x-2f,y);line(x+2f,y,21f,y);line(x,y-2f,x,y+2f)}}
            8->{moveTo(5f,21f);lineTo(5f,10f);cubicTo(5f,0f,19f,0f,19f,10f);lineTo(19f,21f);lineTo(15f,18f);lineTo(12f,21f);lineTo(9f,18f);close();dot(9.5f,11f,1.5f);dot(14.5f,11f,1.5f)}
            9->{moveTo(2f,3f);lineTo(23f,12f);lineTo(2f,21f);lineTo(2f,14f);lineTo(16f,12f);lineTo(2f,10f);close()}
            10->{p.style=Paint.Style.STROKE;moveTo(8f,6f);lineTo(2f,12f);lineTo(8f,18f);moveTo(16f,6f);lineTo(22f,12f);lineTo(16f,18f)}
            11->{p.style=Paint.Style.STROKE;dot(12f,12f,9f);moveTo(9.5f,9f);cubicTo(10f,4f,18f,8f,13f,11.5f);lineTo(12f,13f);line(12f,16f,12f,16.3f)}
            12->{p.style=Paint.Style.STROKE;arcTo(4f,4f,20f,20f,50f,270f,true);moveTo(19f,3f);lineTo(19f,8f);lineTo(14f,8f)}
            13->{p.style=Paint.Style.STROKE;moveTo(14f,5f);lineTo(7f,12f);lineTo(14f,19f);line(7f,12f,21f,12f)}
            else->{p.style=Paint.Style.STROKE;moveTo(9f,6f);lineTo(15f,12f);lineTo(9f,18f)}
        }
    }
    override fun onDraw(canvas:Canvas){
        canvas.save();canvas.scale(width/24f,height/24f);canvas.drawPath(path,p);canvas.restore()
    }
    init{importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_NO}
}
internal class PillSwitch(c:Context,initial:Boolean,val changed:(Boolean)->Unit):View(c){
    private val p=Paint(Paint.ANTI_ALIAS_FLAG)
    private val t=tones(c)
    private var fraction=if(initial)1f else 0f
    private var animator:ValueAnimator?=null
    init{isSelected=initial;isFocusable=true;setOnClickListener{toggle()}}
    fun toggle(){
        isSelected=!isSelected
        animator?.cancel()
        animator=ValueAnimator.ofFloat(fraction,if(isSelected)1f else 0f).apply{
            duration=230;interpolator=DecelerateInterpolator()
            addUpdateListener{fraction=it.animatedValue as Float;invalidate()};start()
        }
        changed(isSelected)
    }
    override fun onInitializeAccessibilityNodeInfo(info:android.view.accessibility.AccessibilityNodeInfo){
        super.onInitializeAccessibilityNodeInfo(info);info.className="android.widget.Switch";info.isCheckable=true;info.isChecked=isSelected
    }
    override fun onDraw(c:Canvas){
        val r=height/2f
        p.color=tone(t.sub,t.hi,fraction);c.drawRoundRect(0f,0f,width.toFloat(),height.toFloat(),r,r,p)
        val b=context.d(2)*(1f-fraction)
        p.color=tone(t.tile,t.hi,fraction);c.drawRoundRect(b,b,width-b,height-b,r,r,p)
        p.color=tone(t.sub,t.surface,fraction);c.drawCircle(r+(width-2*r)*fraction,r,r*(.5f+.25f*fraction),p)
    }
    override fun onDetachedFromWindow(){animator?.cancel();super.onDetachedFromWindow()}
}
