import { chromium } from 'playwright-core';
import assert from 'node:assert/strict';

const browser = await chromium.launch({
    channel: 'chrome',
    args: ['--enable-unsafe-swiftshader']
});
try {
    const page = await browser.newPage({ viewport: { width: 1280, height: 720 } });
    const scenes = new Set();
    let currentLevel;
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
        if (/^Level [0-9]+$/.test(text)) currentLevel = Number(text.slice(6));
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
    assert.equal(currentLevel, 1);

    // Exercise the actual map loader. Each iteration also verifies pausing
    // and returning to the selector without reloading or clearing the game.
    for (let level = 2; level <= 19; level++) {
        scenes.clear();
        await page.mouse.click(1238, 42, { delay: 100 });
        await page.waitForTimeout(500);
        await page.mouse.click(674, 425, { delay: 100 });
        await waitForScene('LevelSelectScene');
        if (level === 19) {
            await page.mouse.move(1137, 324);
            await page.mouse.down();
            await page.mouse.move(1137, 594, { steps: 12 });
            await page.mouse.up();
            await page.waitForTimeout(500);
        }
        const x = 234 + ((level - 1) % 6) * 156;
        const y = level === 19 ? 545 : Math.min(570, 290 + Math.floor((level - 1) / 6) * 156);
        console.log('Opening level ' + level);
        await page.mouse.click(x, y, { delay: 100 });
        await waitForScene('GameScene');
        if (errors.length) throw errors[0];
        assert.equal(currentLevel, level);
    }
    console.log('All 19 levels opened successfully.');
} finally {
    await browser.close();
}
