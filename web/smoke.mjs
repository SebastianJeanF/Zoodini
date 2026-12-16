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
    // The menu loads sprites over several frames before showing its buttons.
    await page.waitForTimeout(2500);
    await page.mouse.click(170, 465, {delay:100});
    await waitForScene('LevelSelectScene');
    await page.mouse.click(250, 290, {delay:100});
    await waitForScene('StoryboardScene');
    await page.mouse.click(1160, 666, {delay:100});
    await waitForScene('GameScene');
    // A moving minimap and camera alone don't prove that actors rendered.
    // Check Gar's orange sprite in the starting area, outside the HUD and portrait.
    const crop = await page.screenshot({ clip: { x: 430, y: 225, width: 320, height: 230 } });
    const pixels = await page.evaluate(async data => {
        const image = new Image();
        image.src = 'data:image/png;base64,' + data;
        await image.decode();
        const canvas = document.createElement('canvas');
        canvas.width = image.width;
        canvas.height = image.height;
        const ctx = canvas.getContext('2d');
        ctx.drawImage(image, 0, 0);
        const rgba = ctx.getImageData(0, 0, image.width, image.height).data;
        let orange = 0;
        for (let i = 0; i < rgba.length; i += 4) {
            if (rgba[i] > 225 && rgba[i+1] > 90 && rgba[i+1] < 195 && rgba[i+2] < 90) orange++;
        }
        return orange;
    }, crop.toString('base64'));
    assert(pixels > 150, 'Gar is missing from the first level');
    const start = await page.screenshot({clip: {x: 22, y: 22, width: 200, height: 200}});
    await page.keyboard.down('d');
    await page.waitForTimeout(1200);
    await page.keyboard.up('d');
    const end = await page.screenshot({clip: {x: 22, y: 22, width: 200, height: 200}});
    if (errors.length) throw errors[0];
    assert(!start.equals(end), 'Game did not redraw during movement');
    console.log('Loaded the first level and rendered gameplay.');
} finally {
    await browser.close();
}
