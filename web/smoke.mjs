import {chromium} from 'playwright-core';
const browser = await chromium.launch({channel:'chrome',args:['--enable-unsafe-swiftshader']});
try {
    const page = await browser.newPage({viewport:{width:1280,height:720}});
    const errors = [];
    page.on('console', msg => console.log(msg.type(), msg.text().slice(0,1000)));
    page.on('pageerror', e => {errors.push(e); console.error(e.stack);});
    page.on('response', res => {if (res.status() >= 400) console.error(res.status(),res.url());});
    await page.goto('http://localhost:8080/');
    await page.mouse.click(20,20);
    for (let i = 0; i < 30 && !errors.length; i++) await page.waitForTimeout(1000);
    console.log(await page.locator("body").innerText());
    if (errors.length) throw errors[0];
} finally {
    await browser.close();
}
