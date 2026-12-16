import {chromium} from 'playwright-core';
const browser = await chromium.launch({channel:'chrome',args:['--enable-unsafe-swiftshader']});
try {
    const page = await browser.newPage({viewport:{width:1280,height:720}});
    const errors = [];
    page.on('console', msg => {
        console.log(msg.type(), msg.text().slice(0,3500));
        if (msg.text().includes('Fatal Error')) errors.push(new Error(msg.text()));
    });
    page.on('pageerror', e => {errors.push(e); console.error(e.stack);});
    page.on('response', res => {if (res.status() >= 400) console.error(res.status(),res.url());});
    await page.addInitScript(() => {
        const original = Image.prototype.decode;
        document.addEventListener('load', event => {
            const t = event.target;
            if (t.naturalWidth>4096 || t.naturalHeight>4096) console.log('Large texture', t.naturalWidth, t.naturalHeight, t.src.slice(0,100));
        },true);
    });
    await page.goto('http://localhost:8080/');
    await page.mouse.click(20,20);
    const frame = async (name) => {
        const shot=await page.screenshot({type:'jpeg',quality:50});
        const b64=shot.toString('base64');
        for (let i=0; i < b64.length; i+=6000) console.log('FRAME '+name+' '+b64.slice(i,i+6000));
    };
    for (let i = 0; i < 14 && !errors.length; i++) await page.waitForTimeout(1000);
    if (!errors.length) {
        await frame('menu');
        for (const [name,x,y] of [['select',120,455],['story',260,275],['game',1160,640]]) {
            await page.mouse.click(x,y,{delay:100});
            await page.waitForTimeout(1800);
            if (errors.length) break;
            await frame(name);
        }
    }
    console.log(await page.locator("body").innerText());
    if (errors.length) throw errors[0];
} finally {
    await browser.close();
}
