const chromium = require('@sparticuz/chromium').default || require('@sparticuz/chromium');
const { chromium: pw } = require('playwright-core');
const fs = require('fs');
(async () => {
  const [,, outdir, ...files] = process.argv;
  const browser = await pw.launch({ executablePath: await chromium.executablePath(), args: chromium.args, headless: true });
  const page = await browser.newPage({ viewport: { width: 1920, height: 1080 } });
  for (const f of files) {
    await page.goto('file://' + f, { waitUntil: 'networkidle' });
    await page.evaluate(() => document.getAnimations().forEach(a => { a.pause(); a.currentTime = 0; }));
    const runs = await page.evaluate(() => {
      const out = []; const w = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
      while (w.nextNode()) { const n = w.currentNode; if (!n.textContent.trim()) continue;
        const el = n.parentElement; if (el.closest('.pin')) continue;
        let hid = false; for (let a = el; a; a = a.parentElement) { if (getComputedStyle(a).opacity === '0') { hid = true; break; } } if (hid) continue;
        const r = document.createRange(); r.selectNodeContents(n); const b = r.getBoundingClientRect();
        if (b.width < 2 || b.bottom < 0 || b.top > 1080) continue;
        const cs = getComputedStyle(el);
        out.push({ t: n.textContent.trim().slice(0, 40), x: b.left, y: b.top, w: b.width, h: b.height, c: cs.color, fs: parseFloat(cs.fontSize), fw: +cs.fontWeight });
      } return out; });
    await page.addStyleTag({ content: '*{color:transparent !important;-webkit-text-fill-color:transparent !important}.pin{display:none !important}svg text{fill:transparent !important}' });
    await page.waitForTimeout(200);
    const base = f.split('/').pop().replace('.html', '');
    await page.screenshot({ path: `${outdir}/${base}-notext.png` });
    fs.writeFileSync(`${outdir}/${base}.json`, JSON.stringify(runs));
    console.log('ok', base, runs.length);
  }
  await browser.close();
})().catch(e => { console.error(e); process.exit(1); });
