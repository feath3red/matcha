import assert from "node:assert/strict";
import { chromium } from "playwright-core";
import { panel } from "./src/panel.js";

const browser = await chromium.launch({ channel:"chrome", headless:true });
try {
  for (const width of [320,390,1024]) {
    const page = await browser.newPage({viewport:{width,height:900}});
    page.setDefaultTimeout(6000);
    await page.route("https://matcha.test/admin", r=>r.fulfill({contentType:"text/html",body:panel("othergram")}));
    let sent;
    await page.route("https://matcha.test/v1/admin/badges/test", r=>{
      sent=r.request().postDataJSON();
      return r.fulfill({json:{ok:true}});
    });
    await page.goto("https://matcha.test/admin");
    await page.fill("#user","@test");
    await page.fill("#titleText","Донат");
    await page.fill("#hex","#E3D900");
    await page.click("[data-icon=gem]");
    assert.ok(await page.evaluate(()=>document.body.scrollWidth)<=width);
    await page.click("[type=submit]");
    await page.getByText("Значок сохранён").waitFor();
    assert.deepEqual(sent,{label:"Донат",icon:"gem",color:"#e3d900"});
    await page.screenshot({path:"panel-"+width+".png",fullPage:true});
    await page.close();
  }
} finally { await browser.close(); }
