// Renders map style previews with headless Chrome for the screenshot tests. Not part of the app.
import puppeteer from "puppeteer-core";
import { mkdirSync } from "fs";
import path from "path";

const out = process.argv[2];
mkdirSync(out, { recursive: true });
const here = path.dirname(new URL(import.meta.url).pathname);
// Same spot, zoom and anchors as ScreenshotTest and MapView (GL zoom = raster zoom - 1).
const spot = { lat: 32.06365, lng: 34.77410 };
const near = { lat: 32.06392, lng: 34.77375 };
const zf = Math.log2(40075016.686 * Math.cos(spot.lat * Math.PI / 180) / (256 * (300 / 125)));
const states = {
  active: { at: spot, h: 420, top: 0.04 * 420, bottom: 0 },
  idle: { at: near, h: 300, top: 0, bottom: 0.10 * 300 },
};
const styles = ["positron", "bright", "liberty", "dark", "fiord"];
const browser = await puppeteer.launch({
  executablePath: process.env.CHROME || "/usr/bin/google-chrome",
  args: ["--no-sandbox", "--use-angle=swiftshader", "--enable-unsafe-swiftshader", "--ignore-gpu-blocklist"],
});
for (const st of styles) for (const [name, s] of Object.entries(states)) {
  const page = await browser.newPage();
  await page.setUserAgent("ParkGuard-Android-previews/1.0");
  await page.setViewport({ width: 360, height: s.h, deviceScaleFactor: 2 });
  const url = `file://${here}/map.html?style=${st}&lat=${s.at.lat}&lng=${s.at.lng}&zoom=${zf - 1}&top=${s.top}&bottom=${s.bottom}`;
  try {
    await page.goto(url);
    await page.waitForFunction("window.done === true", { timeout: 90000 });
    const failed = await page.evaluate("window.failed");
    if (failed) { console.log(st, name, "failed", failed); continue; }
    await page.screenshot({ path: path.join(out, `${st}_${name}.png`) });
    console.log(st, name, "ok");
  } catch (e) { console.log(st, name, "error", String(e)); }
  await page.close();
}
await browser.close();
