import { chromium } from 'playwright-core';
import assert from 'node:assert/strict';

const browser = await chromium.launch({
    channel: 'chrome',
    args: ['--enable-unsafe-swiftshader']
});
try {
    const page = await browser.newPage({ viewport: { width: 1280, height: 720 } });
    const scenes = new Set();
    const errors = [];
    page.on('pageerror', error => errors.push(error));
    page.on('response', response => {
        if (!response.ok() && response.status() >= 400) {
            errors.push(new Error(response.status() + ' ' + response.url()));
        }
    });
    page.on('console', message => {
        const text = message.text();
        if (text.includes('Fatal Error') || text.includes('WebGL: INVALID')) {
            errors.push(new Error(text));
        }
        if (text.startsWith('Scene ')) scenes.add(text.slice(6));
        if (message.type() !== 'warning' || errors.length) console.log(text);
    });

    async function waitForScene(name) {
        for (let i = 0; i < 150 && !scenes.has(name) && !errors.length; i++) {
            await page.waitForTimeout(200);
        }
        if (errors.length) throw errors[0];
        assert(scenes.has(name), 'Did not reach ' + name);
        await page.waitForTimeout(600);
    }
    await page.goto(process.argv[2] ?? 'http://localhost:8080/Zoodini/');
    await waitForScene('MenuScene');
    await page.mouse.click(170, 465, {delay:100});
    await waitForScene('LevelSelectScene');
    await page.mouse.click(250, 290, {delay:100});
    await waitForScene('StoryboardScene');
    await page.mouse.click(1160, 666, {delay:100});
    await waitForScene('GameScene');
    const frame = async (name) => {
        const shot=await page.screenshot({type:'jpeg',quality:50});
        const b64=shot.toString('base64');
        for (let i=0; i < b64.length; i+=6000) console.log('FRAME '+name+' '+b64.slice(i,i+6000));
    };
    await frame('start');
    const start = await page.screenshot();
    await page.keyboard.down('d');
    await page.waitForTimeout(1200);
    await page.keyboard.up('d');
    await frame('end');
    const end = await page.screenshot();
    if (errors.length) throw errors[0];
    assert(!start.equals(end), 'Game did not redraw during movement');
    console.log('Loaded the first level and rendered gameplay.');
} finally {
    await browser.close();
}
