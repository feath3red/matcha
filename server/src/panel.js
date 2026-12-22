export const shapes = {
  leaf: "M2 19Q-1 5 21 1Q23 21 7 21L16 7Z",
  star: "M12 0L15 9L24 12L15 15L12 24L9 15L0 12L9 9Z",
  gem: "M1 9L6 2H18L23 9L12 23Z",
};

export const panel = role => `<!doctype html>
<html lang=ru><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1">
<title>MaTcha · Значки</title>
<style>
*{box-sizing:border-box}body{margin:0;background:#101510;color:#ebf1e6;font:16px system-ui,sans-serif}
main{width:min(100%,510px);margin:auto;padding:24px 18px}
header,section,.line,nav{display:flex;align-items:center;justify-content:space-between;gap:10px}
header{color:#c1e9a0;font-weight:650}small{color:#bbc8b3;font-weight:400}
h1{font-size:2rem;font-weight:520;letter-spacing:-1px;margin:28px 0 16px}
section{height:142px;justify-content:center;flex-direction:column;background:radial-gradient(ellipse at top,#34462b,#1e281d);border-radius:34px;margin-bottom:18px}
#pill{position:relative;padding:6px 16px;display:flex;gap:7px;align-items:center;font-weight:700;border-radius:50px;overflow-wrap:anywhere;max-width:95%}
svg{width:22px;height:22px;fill:currentColor;flex:none}
i{position:absolute;top:50%;left:50%;width:5px;height:5px;background:var(--spark);border-radius:50%;opacity:0;animation:drift 2s ease-out infinite}
@keyframes drift{10%{opacity:1}100%{transform:translate(var(--x),var(--y)) scale(.25);opacity:0}}
@media(prefers-reduced-motion:reduce){i{display:none}}
form{background:#1b221b;border-radius:30px;padding:20px}
label,legend{font-size:.85rem;color:#c7d7bf}
input,button{font:inherit;border:0;border-radius:16px;min-height:48px;padding:12px;color:inherit;background:#303a2f}
input{display:block;width:100%;margin:6px 0 16px;min-width:0}
input[type=color]{width:80px;padding:5px;cursor:pointer}
fieldset{border:0;margin:0 0 20px;padding:0}
legend{margin-bottom:8px}
button{flex:1;cursor:pointer;display:flex;align-items:center;justify-content:center;gap:4px}
button[aria-pressed=true]{background:#405937;color:#c4f1ac}
button[type=submit]{color:#16310d;background:#b5e496;font-weight:650;border-radius:30px;flex:2}
button:disabled{opacity:.55}
#remove{color:#ffc8c2;background:#422925;border-radius:30px}
output{display:block;margin:14px 4px 0;font-size:.9rem;line-height:1.5}
@media(max-width:430px){nav button{font-size:0;gap:0}.line button{font-size:.87rem}}
</style>
<main><header>MaTcha <small>@${role}</small></header>
<h1>Значки сообщества</h1>
<section><span id=nick>@ник</span><div id=pill><svg viewBox="0 0 24 24"><path id="mark"/></svg><span id=caption></span></div></section>
<form>
<label>Ник TikTok<input id=user autocomplete=off placeholder="@ник" required maxlength=25 pattern="@?[a-zA-Z0-9_.]{2,24}"></label>
<label>Название значка<input id=titleText maxlength=24 value="Меценат" required></label>
<label>Цвет значка</label><div class=line><input aria-label="Выбрать цвет" type=color id=tint value="#b5e496"><input id=hex aria-label="Код цвета" required pattern="#[a-fA-F0-9]{6}" value="#B5E496" maxlength=7></div>
<fieldset><legend>Форма</legend><nav>${Object.entries(shapes).map(([key,path],i)=>
  '<button type=button data-icon="'+key+'" aria-pressed="'+(i===0)+'"><svg viewBox="0 0 24 24"><path d="'+path+'"/></svg>'+['Лист','Искра','Кристалл'][i]+'</button>').join("")}</nav></fieldset>
<div class=line><button id=remove type=button>Отозвать</button><button type=submit>Сохранить</button></div>
<output>Ник и значок будут видны всем. Повторное сохранение заменит значок.</output>
</form></main>
<script>
const $=id=>document.getElementById(id), form=document.querySelector("form"), statusLine=document.querySelector("output");
let icon="leaf";
for(let n=0;n<18;n++){
 const p=document.createElement("i"), a=n*Math.PI/9;
 p.style.cssText="--x:"+Math.cos(a)*93+"px;--y:"+Math.sin(a)*50+"px;animation-delay:"+(-n*.37)+"s";
 $("pill").append(p);
}
function render(){
 $("nick").textContent="@"+($("user").value.replace(/^@/,"")||"ник");
 $("caption").textContent=$("titleText").value||"Значок";
 const color=$("tint").value;
 const rgb=color.slice(1).match(/../g).map(v=>parseInt(v,16)/255).map(v=>v<=.04045?v/12.92:((v+.055)/1.055)**2.4);
 $("pill").style.background=color;
 $("pill").style.color=rgb[0]*.2126+rgb[1]*.7152+rgb[2]*.0722>.179?"black":"white";
 $("pill").style.setProperty("--spark",color);
 for(const b of document.querySelectorAll("[data-icon]")){
   const chosen=b.dataset.icon===icon;
   b.setAttribute("aria-pressed",String(chosen));
   if(chosen)$("mark").setAttribute("d",b.querySelector("path").getAttribute("d"));
 }
}
for(const b of document.querySelectorAll("[data-icon]"))b.onclick=()=>{icon=b.dataset.icon;render()};
$("tint").oninput=()=>$("hex").value=$("tint").value.toUpperCase();
$("hex").oninput=()=>{if($("hex").validity.valid)$("tint").value=$("hex").value};
form.oninput=render;
render();
async function save(remove){
 if(!$("user").reportValidity())return;
 const name=$("user").value.replace(/^@/,"").toLowerCase();
 if(remove&&!confirm("Отозвать значок у @"+name+"?"))return;
 const buttons=form.querySelectorAll("button");
 buttons.forEach(b=>b.disabled=true);
 statusLine.textContent="Отправляем…";
 try{
  const r=await fetch("/v1/admin/badges/"+encodeURIComponent(name),{method:remove?"DELETE":"PUT",redirect:"error",
    headers:{"Content-Type":"application/json"},
    body:remove?undefined:JSON.stringify({label:$("titleText").value,color:$("tint").value,icon})});
  statusLine.textContent=r.ok?(remove?"Значок отозван у @":"Значок сохранён для @")+name+". Обновление займёт несколько минут.":
    r.status===429?"Слишком часто. Подожди минуту.":r.status===401?"Войди в Cloudflare Access заново.":r.status===409?"Каталог заполнен.":"Не удалось сохранить. Проверь поля.";
 }catch{statusLine.textContent="Проверь подключение и обнови страницу для входа."}
 finally{buttons.forEach(b=>b.disabled=false)}
}
form.onsubmit=e=>{e.preventDefault();save(false)};
$("remove").onclick=()=>save(true);
</script></html>`;
