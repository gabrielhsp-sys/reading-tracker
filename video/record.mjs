// Records the Reading Tracker demo: every click with a visible cursor, scene captions,
// and a timing file for the voice-over. MODE=real starts/stops the Spring Boot app itself.
import { chromium } from 'playwright';
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

const MODE = process.env.MODE || 'mock';
const APP_DIR = process.env.APP_DIR || '.';
const OUT = process.env.OUT || 'out';
const BASE = 'http://localhost:8080';
const REPO = 'https://github.com/gabrielhsp-sys/reading-tracker/blob/main';
const JAVA = 'src/main/java/br/edu/unifalmg/readingtracker';
fs.mkdirSync(OUT, { recursive: true });

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

// ---------------------------------------------------------------- server control
let server = null;
let lastLog = '';
async function waitUp(up) {
  for (let i = 0; i < 180; i++) {
    let ok = false;
    try { ok = (await fetch(`${BASE}/api/countries`)).ok; } catch { ok = false; }
    if (ok === up) return;
    await sleep(1000);
  }
  throw new Error(`server did not become ${up ? 'up' : 'down'}`);
}
async function startServer() {
  if (MODE === 'mock') { await fetch(`${BASE}/__up`); lastLog = fakeLog(); return; }
  let log = '';
  server = spawn('./mvnw', ['-B', '-ntp', '-q', 'spring-boot:run'], { cwd: APP_DIR, detached: true });
  server.stdout.on('data', (d) => { log += d; });
  server.stderr.on('data', (d) => { log += d; });
  await waitUp(true);
  await sleep(1500);
  lastLog = log;
}
async function stopServer() {
  if (MODE === 'mock') { await fetch(`${BASE}/__down`); return; }
  try { process.kill(-server.pid, 'SIGINT'); } catch { /* already gone */ }
  await waitUp(false);
  await sleep(1500);
}
function fakeLog() {
  return 'Started ReadingTrackerApplication in 3.1 seconds (process running for 3.4)\n';
}

// ---------------------------------------------------------------- page helpers
const CURSOR = `
(() => {
  if (window.__cursor) return; window.__cursor = true;
  const add = () => {
    if (document.getElementById('__cur')) return;
    const c = document.createElement('div'); c.id = '__cur';
    c.innerHTML = '<svg width="22" height="30" viewBox="0 0 22 30"><path d="M2 2 L2 24 L8 18 L12 28 L16 26 L12 16 L20 16 Z" fill="#111" stroke="#fff" stroke-width="2" stroke-linejoin="round"/></svg>';
    Object.assign(c.style, { position: 'fixed', left: '0', top: '0', zIndex: 2147483647, pointerEvents: 'none', transform: 'translate(-2px,-2px)', transition: 'none' });
    document.documentElement.appendChild(c);
    const s = document.createElement('style');
    s.textContent = '.__ripple{position:fixed;z-index:2147483646;pointer-events:none;width:34px;height:34px;margin:-17px 0 0 -17px;border-radius:50%;border:3px solid #e0782e;animation:__r .5s ease-out forwards}@keyframes __r{from{transform:scale(.3);opacity:1}to{transform:scale(1.4);opacity:0}}#__cap{position:fixed;right:16px;bottom:16px;z-index:2147483645;pointer-events:none;background:rgba(32,24,16,.88);color:#fff;font:600 15px/1.3 system-ui,sans-serif;padding:8px 14px;border-radius:8px;box-shadow:0 2px 10px rgba(0,0,0,.25);max-width:520px}';
    document.documentElement.appendChild(s);
    const pos = JSON.parse(sessionStorage.getItem('__pos') || '[640,360]');
    c.style.left = pos[0] + 'px'; c.style.top = pos[1] + 'px';
    const cap = sessionStorage.getItem('__capText');
    if (cap) window.__setCap(cap);
  };
  window.__setCap = (t) => {
    let el = document.getElementById('__cap');
    if (!t) { el && el.remove(); sessionStorage.removeItem('__capText'); return; }
    if (!el) { el = document.createElement('div'); el.id = '__cap'; document.documentElement.appendChild(el); }
    el.textContent = t; sessionStorage.setItem('__capText', t);
  };
  document.addEventListener('mousemove', (e) => {
    const c = document.getElementById('__cur'); if (!c) return;
    c.style.left = e.clientX + 'px'; c.style.top = e.clientY + 'px';
    try { sessionStorage.setItem('__pos', JSON.stringify([e.clientX, e.clientY])); } catch {}
  }, true);
  document.addEventListener('mousedown', (e) => {
    const r = document.createElement('div'); r.className = '__ripple';
    r.style.left = e.clientX + 'px'; r.style.top = e.clientY + 'px';
    document.documentElement.appendChild(r); setTimeout(() => r.remove(), 600);
  }, true);
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', add); else add();
})();`;

await startServer();
const startLogRaw = lastLog;

const browser = await chromium.launch({
  ...(MODE === 'mock' ? { executablePath: '/usr/bin/google-chrome' } : {}),
  args: ['--no-sandbox', '--font-render-hinting=none', '--lang=en-US'],
});
const context = await browser.newContext({
  viewport: { width: 1280, height: 720 },
  locale: 'en-US',
  recordVideo: { dir: path.join(OUT, 'raw'), size: { width: 1280, height: 720 } },
});
await context.addInitScript(CURSOR);
const page = await context.newPage();
page.setDefaultTimeout(20000);
const t0 = Date.now();
const marks = [];
let mouse = [640, 360];

function mark(id, caption) {
  marks.push({ id, t: (Date.now() - t0) / 1000, caption });
}
async function cap(text) {
  await page.evaluate((t) => window.__setCap && window.__setCap(t), text).catch(() => {});
}
async function scene(id, caption) {
  mark(id, caption);
  await cap(caption);
}
async function moveTo(locator) {
  await locator.scrollIntoViewIfNeeded();
  const box = await locator.boundingBox();
  const x = box.x + Math.min(box.width / 2, 60);
  const y = box.y + box.height / 2;
  const dist = Math.hypot(x - mouse[0], y - mouse[1]);
  await page.mouse.move(x, y, { steps: Math.max(12, Math.round(dist / 18)) });
  mouse = [x, y];
  await sleep(250);
}
async function click(locator, after = 900) {
  await moveTo(locator);
  await page.mouse.down(); await sleep(60); await page.mouse.up();
  await sleep(after);
}
async function type(locator, text, after = 500) {
  await click(locator, 200);
  await locator.press('ControlOrMeta+a');
  await page.keyboard.type(text, { delay: 65 });
  await sleep(after);
}
async function choose(locator, value, after = 700) {
  // A real click would open the native dropdown (not rendered in the recording); show a ripple instead.
  await moveTo(locator);
  await page.evaluate(([x, y]) => {
    const r = document.createElement('div'); r.className = '__ripple';
    r.style.left = x + 'px'; r.style.top = y + 'px';
    document.documentElement.appendChild(r); setTimeout(() => r.remove(), 600);
  }, mouse);
  await sleep(350);
  await locator.selectOption(value);
  await sleep(after);
}
const dialog = () => page.locator('#form-dialog');
const confirmBox = () => page.locator('#confirm-dialog');
async function confirmYes(after = 1200) { await sleep(1800); await click(confirmBox().locator('[data-answer="yes"]'), after); }

async function card(html, ms) {
  await page.goto('about:blank');
  await page.setContent(`<!doctype html><html><body style="margin:0;height:100vh;display:grid;place-items:center;background:#f6f1ea;font-family:Georgia,serif;color:#2b2116">${html}</body></html>`);
  await page.addScriptTag({ content: CURSOR });
  await sleep(ms);
}
function escapeHtml(s) { return s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;'); }
/** A terminal window drawn over the current page, so the app underneath stays alive. */
async function terminal(title, lines, ms) {
  const body = lines.map((l) => `<div>${escapeHtml(l)}</div>`).join('');
  await page.evaluate(([t, b]) => {
    document.getElementById('__term')?.remove();
    const d = document.createElement('div'); d.id = '__term';
    d.style.cssText = "position:fixed;inset:0;z-index:2147483640;background:#1b1b1f;display:flex;flex-direction:column;font:14px/1.5 'DejaVu Sans Mono',monospace;color:#d8d8d8";
    d.innerHTML = `<div style="background:#2d2d33;color:#bbb;padding:8px 14px;font:13px system-ui,sans-serif">${t}</div><div id="__termbody" style="padding:14px 18px;white-space:pre;overflow:hidden">${b}<span style="background:#ccc">&nbsp;</span></div>`;
    document.documentElement.appendChild(d);
  }, [escapeHtml(title), body]);
  await sleep(ms);
}
async function hideTerminal() {
  await page.evaluate(() => document.getElementById('__term')?.remove());
  await sleep(500);
}
function tidy(line) {
  // "2026-12-09T13:08:34Z  INFO 3421 --- [app] [main] b.e.u.r.ReadingTrackerApplication : Started ..." -> "INFO  ReadingTrackerApplication : Started ..."
  const m = line.match(/^\S+\s+(\w+)\s+\d+\s+---\s+\[[^\]]*\]\s+\[[^\]]*\]\s+(\S+)\s+:\s+(.*)$/);
  if (!m) return line;
  const logger = m[2].split('.').pop();
  return `${m[1].padEnd(5)} ${logger.padEnd(30)} : ${m[3]}`;
}
function logTail(log, n) {
  const lines = log.split('\n').map((l) => tidy(l.replace(/\s+$/, ''))).filter(Boolean);
  const i = lines.findIndex((l) => l.includes('Started ReadingTrackerApplication'));
  const end = i >= 0 ? i + 1 : lines.length;
  return lines.slice(Math.max(0, end - n), end).map((l) => (l.length > 136 ? l.slice(0, 133) + '…' : l));
}
let loads = 0;
async function app(hash) {
  // A fresh query string forces a real page load even when only the hash would differ.
  await page.goto(`${BASE}/?v=${++loads}${hash}`);
  await page.waitForSelector('#view h1, #view .notice');
  await sleep(600);
}
async function scrollBy(px, ms = 1200) {
  const steps = 20;
  for (let i = 0; i < steps; i++) { await page.mouse.wheel(0, px / steps); await sleep(ms / steps); }
}
/** Shows a source file in an editor-like view (big, readable), with the lines being explained highlighted. */
async function code(file, range, caption, readMs, scrollLines = 0) {
  await scene(`code:${file}`, caption);
  const text = fs.readFileSync(path.join(APP_DIR, file), 'utf8').replace(/\s+$/, '');
  const total = text.split('\n').length;
  const [from, to] = range;
  const lang = file.endsWith('.java') ? 'java' : file.endsWith('.js') ? 'javascript' : 'properties';
  const LH = 23;
  await page.goto('about:blank');
  await page.setContent(`<!doctype html><html><head>
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.9.0/styles/github.min.css">
    <script src="https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.9.0/highlight.min.js"></script>
    <script src="https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.9.0/languages/properties.min.js"></script>
    <style>
      html,body{margin:0;height:100%;background:#fff;font-family:system-ui,sans-serif}
      .bar{height:44px;display:flex;align-items:center;gap:10px;padding:0 18px;background:#f6f8fa;border-bottom:1px solid #d0d7de;font-size:15px;color:#57606a}
      .bar b{color:#1f2328}
      .wrap{position:absolute;top:45px;bottom:0;left:0;right:0;overflow:hidden}
      .inner{position:relative;display:flex;font:15px/${LH}px 'DejaVu Sans Mono',monospace;padding:10px 0}
      .nums{width:56px;text-align:right;padding-right:14px;color:#8c959f;user-select:none}
      .band{position:absolute;left:0;right:0;background:#fff8c5;border-left:4px solid #d4a72c;z-index:0}
      .nums,pre{position:relative;z-index:1}
      pre{margin:0}
      code.hljs{padding:0;background:transparent;font:inherit}
    </style></head><body>
    <div class="bar">reading-tracker&nbsp;/&nbsp;<b id="f"></b><span style="margin-left:auto;font-size:13px">linhas ${from}–${to}</span></div>
    <div class="wrap" id="wrap"><div class="inner">
      <div class="band" style="top:${10 + (from - 1) * LH}px;height:${(to - from + 1) * LH}px"></div>
      <div class="nums">${Array.from({ length: total }, (_, i) => i + 1).join('<br>')}</div>
      <pre><code id="c" class="language-${lang}"></code></pre>
    </div></div></body></html>`);
  await page.evaluate(([t, f]) => {
    document.getElementById('f').textContent = f;
    const c = document.getElementById('c');
    c.textContent = t;
    try { window.hljs && window.hljs.highlightElement(c); } catch (e) { /* plain text is fine */ }
  }, [text, file]);
  const top = Math.max(0, (from - 4) * LH);
  await page.evaluate((y) => { document.getElementById('wrap').scrollTop = y; }, top);
  await cap(caption);
  await page.mouse.move(700, 300, { steps: 10 }); mouse = [700, 300];
  await sleep(readMs / 2);
  if (scrollLines) {
    for (let i = 1; i <= 30; i++) {
      await page.evaluate((y) => { document.getElementById('wrap').scrollTop = y; }, top + (scrollLines * LH * i) / 30);
      await sleep(80);
    }
  }
  await sleep(readMs / 2);
}

// ================================================================ the demo
try {
  const startLog = logTail(startLogRaw, 16);

  await scene('intro', 'Reading Tracker · Entrega 2');
  await card(`<div style="text-align:center">
      <div style="font-size:54px;font-weight:600">Reading Tracker</div>
      <div style="font:20px system-ui,sans-serif;margin-top:14px;color:#6b5f52">Full Stack Web Development · UNIFAL-MG · Entrega 2</div>
      <div style="font:18px system-ui,sans-serif;margin-top:28px">Gabriel Henrique Silva Pereira · Pedro Gustavo da S. Fernandes</div>
      <div style="font:16px system-ui,sans-serif;margin-top:10px;color:#8a4b1c">Spring Boot 4 · H2 · HTML, CSS e JavaScript</div></div>`, 9000);

  await scene('run', 'Rodando o app: ./mvnw spring-boot:run');
  await terminal('Terminal — reading-tracker', ['$ ./mvnw spring-boot:run', '', ...startLog], 11000);
  await hideTerminal();

  // ---- FR-05 reading log
  await app('#/log');
  await scene('log', 'FR-05 · Reading log');
  await sleep(4000);
  await click(page.locator('th').filter({ hasText: /^Title/ }).locator('button').first(), 2500);
  await click(page.locator('th').filter({ hasText: /^Grade/ }).locator('button').first(), 2500);
  await click(page.locator('th').filter({ hasText: /^Grade/ }).locator('button').first(), 2500);
  await scrollBy(1400, 2500);
  await sleep(2500);
  await scrollBy(-1400, 1200);
  await click(page.locator('th').filter({ hasText: /^Year read/ }).locator('button').first(), 2500);

  // ---- FR-01 authors
  await click(page.locator('.site-nav a[data-nav="authors"]'), 1500);
  await scene('authors', 'FR-01 · Authors: criar autor');
  await sleep(1500);
  await click(page.getByRole('button', { name: 'New author' }), 1200);
  await type(dialog().locator('#f-name'), 'Ursula K. Le Guin');
  await choose(dialog().locator('#f-countryId'), { label: 'United States' });
  await moveTo(dialog().locator('#f-birthDate')); await dialog().locator('#f-birthDate').fill('1929-10-21'); await sleep(700);
  await click(dialog().getByRole('button', { name: 'Save' }), 2200);

  await scene('author-edit', 'FR-01 · Authors: ver e editar');
  await click(page.getByRole('link', { name: 'Ursula K. Le Guin' }), 2200);
  await click(page.locator('.page-head__actions').getByRole('button', { name: 'Edit' }), 1200);
  await moveTo(dialog().locator('#f-deathDate')); await dialog().locator('#f-deathDate').fill('2018-01-22'); await sleep(800);
  await click(dialog().getByRole('button', { name: 'Save' }), 2500);

  await scene('author-validation', 'FR-06 · Validação: nome repetido');
  await click(page.locator('.site-nav a[data-nav="authors"]'), 1500);
  await click(page.getByRole('button', { name: 'New author' }), 1200);
  await type(dialog().locator('#f-name'), 'fyodor dostoevsky');
  await moveTo(dialog().locator('#f-birthDate')); await dialog().locator('#f-birthDate').fill('1990-01-01'); await sleep(400);
  await moveTo(dialog().locator('#f-deathDate')); await dialog().locator('#f-deathDate').fill('1980-01-01'); await sleep(600);
  await click(dialog().getByRole('button', { name: 'Save' }), 4500);
  await click(dialog().getByRole('button', { name: 'Cancel' }), 1200);

  await scene('author-delete', 'FR-01 · Autor ligado a livros não pode ser excluído');
  const dRow = page.locator('tr').filter({ hasText: 'Fyodor Dostoevsky' });
  await click(dRow.getByRole('button', { name: /^Delete/ }), 4500);
  await click(confirmBox().locator('[data-answer="yes"]'), 1200);

  await scene('author-delete-ok', 'FR-01 · Excluir autor sem livros');
  await click(page.getByRole('button', { name: 'New author' }), 1200);
  await type(dialog().locator('#f-name'), 'Autor Teste');
  await click(dialog().getByRole('button', { name: 'Save' }), 2000);
  const tRow = page.locator('tr').filter({ hasText: 'Autor Teste' });
  await click(tRow.getByRole('button', { name: /^Delete/ }), 1000);
  await confirmYes(2200);

  // ---- FR-02 + FR-03 book with first reading
  await click(page.locator('.site-nav a[data-nav="books"]'), 1500);
  await scene('book-new', 'FR-02 / FR-03 · Novo livro com a primeira leitura');
  await sleep(1500);
  await click(page.getByRole('button', { name: 'New book' }), 1200);
  await type(dialog().locator('#f-title'), 'The Left Hand of Darkness');
  await choose(dialog().locator('#f-authorIds'), { label: 'Ursula K. Le Guin' }, 400);
  await click(dialog().locator('[data-field="authorIds"]').getByRole('button', { name: 'Add author' }), 900);
  await type(dialog().locator('#f-publicationYear'), '1969');
  await choose(dialog().locator('#f-form'), 'Novel', 400);
  await choose(dialog().locator('#f-mode'), 'Prose', 400);
  await choose(dialog().locator('#f-content'), 'Fiction', 600);
  await choose(dialog().locator('#f-themeIds'), { label: 'Science Fiction' }, 400);
  await click(dialog().locator('[data-field="themeIds"]').getByRole('button', { name: 'Add theme' }), 900);
  await scene('theme-new', 'FR-02 · Tema criado na hora');
  await type(dialog().locator('#f-newTheme'), 'Gender and society');
  await click(dialog().getByRole('button', { name: 'Create theme' }), 2000);
  await scene('first-reading', 'FR-03 · Primeira leitura: Want to read');
  await click(dialog().locator('#f-add-first-reading'), 1200);
  await dialog().locator('#f-r-status').scrollIntoViewIfNeeded();
  await choose(dialog().locator('#f-r-status'), 'Want to read', 400);
  await choose(dialog().locator('#f-r-priority'), 'High', 400);
  await type(dialog().locator('#f-r-recommendedBy'), 'Pedro');
  await click(dialog().getByRole('button', { name: 'Save' }), 3000);

  // ---- FR-04 / FR-06 on the reading
  await scene('wishlist', 'FR-09 · Wishlist (opcional)');
  await click(page.locator('.site-nav a[data-nav="wishlist"]'), 4000);
  await page.goBack(); await page.waitForSelector('#view h1'); await sleep(1500);

  await scene('reading-validation', 'FR-04 / FR-06 · Status Read exige o ano');
  await click(page.locator('.reading').first().getByRole('button', { name: 'Edit' }), 1500);
  await choose(dialog().locator('#f-status'), 'Read', 1500);
  await click(dialog().getByRole('button', { name: 'Save' }), 4000);
  await scene('grade-validation', 'FR-06 · Nota de 0 a 10, de meio em meio');
  await type(dialog().locator('#f-yearRead'), '2026');
  await type(dialog().locator('#f-grade'), '7.3');
  await click(dialog().getByRole('button', { name: 'Save' }), 4000);
  await type(dialog().locator('#f-grade'), '8.5');
  await click(dialog().getByRole('button', { name: 'Save' }), 3000);

  await scene('status-confirm', 'FR-04 · Read → Paused pede confirmação');
  await click(page.locator('.reading').first().getByRole('button', { name: 'Edit' }), 1500);
  await choose(dialog().locator('#f-status'), 'Paused', 0);
  await sleep(4500);
  await click(confirmBox().locator('[data-answer="yes"]'), 2000);
  await click(dialog().getByRole('button', { name: 'Save' }), 3000);

  await scene('second-reading', 'FR-03 · Segunda leitura do mesmo livro');
  await click(page.getByRole('button', { name: 'Add reading' }), 1500);
  await choose(dialog().locator('#f-status'), 'Read', 600);
  await type(dialog().locator('#f-yearRead'), '2025');
  await type(dialog().locator('#f-grade'), '9');
  await click(dialog().getByRole('button', { name: 'Save' }), 3000);

  await scene('book-delete', 'FR-03 · Excluir livro avisa quantas leituras vão junto');
  await click(page.locator('.page-head__actions').getByRole('button', { name: 'Delete' }), 4500);
  await click(confirmBox().locator('[data-answer="no"]'), 1500);

  // ---- FR-07 persistence across a restart
  await scene('restart-1', 'FR-07 · Os dados ficam salvos: desligando o servidor');
  await click(page.locator('.site-nav a[data-nav="authors"]'), 2500);
  await moveTo(page.getByRole('link', { name: 'Ursula K. Le Guin' }));
  await sleep(2500);
  const tail = startLog.slice(-5);
  await terminal('Terminal — reading-tracker', ['$ ./mvnw spring-boot:run', '', ...tail], 2500);
  await stopServer();
  await terminal('Terminal — reading-tracker', ['$ ./mvnw spring-boot:run', '', ...tail, '^C', '', '(servidor desligado)', '$'], 4500);
  await hideTerminal();
  await scene('restart-2', 'Servidor desligado: o site não alcança a API');
  await click(page.locator('.site-nav a[data-nav="books"]'), 4500);
  await terminal('Terminal — reading-tracker', ['$ ./mvnw spring-boot:run', '', '(iniciando...)'], 1500);
  await startServer();
  await terminal('Terminal — reading-tracker', ['$ ./mvnw spring-boot:run', '', ...logTail(lastLog, 14)], 6000);
  await hideTerminal();
  await scene('restart-3', 'Servidor ligado de novo: o autor continua lá');
  await click(page.locator('.site-nav a[data-nav="authors"]'), 2000);
  await moveTo(page.getByRole('link', { name: 'Ursula K. Le Guin' }));
  await sleep(3000);
  await click(page.locator('.site-nav a[data-nav="books"]'), 1500);
  await moveTo(page.getByRole('link', { name: 'The Left Hand of Darkness' }));
  await sleep(3000);

  await scene('reset', 'FR-07 · Reset data carrega o seed de novo');
  await click(page.locator('#reset-data'), 1000);
  await confirmYes(3500);
  await click(page.locator('.site-nav a[data-nav="authors"]'), 3000);
  await click(page.locator('.site-nav a[data-nav="books"]'), 3000);

  // ---- code walkthrough on GitHub
  if (!process.env.SKIP_CODE) {
  await scene('code-intro', 'Código: controller → service → repository');
  await card(`<div style="text-align:center;font-family:system-ui,sans-serif">
     <div style="font:600 40px Georgia,serif">Como o código está organizado</div>
     <div style="font-size:21px;margin-top:26px;line-height:1.9">Navegador (HTML, CSS, JS) → <b>store.js</b> (fetch)<br>→ <b>Controller</b> (HTTP) → <b>Service</b> (regras) → <b>Repository</b> (JPA) → <b>H2</b></div></div>`, 9000);
  await code(`${JAVA}/web/BookController.java`, [22, 72], 'BookController: só HTTP, chama o service', 15000, 12);
  await code(`${JAVA}/service/ReadingService.java`, [73, 132], 'ReadingService: regras da leitura (seção 4)', 22000, 34);
  await code(`${JAVA}/service/AuthorService.java`, [57, 68], 'AuthorService.delete: 409 se o autor tem livros', 12000, 0);
  await code(`${JAVA}/web/error/GlobalExceptionHandler.java`, [19, 28], 'Erros no formato { status, message, errors }', 11000, 0);
  await code(`${JAVA}/repository/BookRepository.java`, [1, 16], 'BookRepository: Spring Data JPA', 9000, 0);
  await code(`${JAVA}/domain/Book.java`, [18, 55], 'Entidade Book: tabela, autores e temas', 11000, 10);
  await code('src/main/resources/application.properties', [3, 9], 'H2 em arquivo: os dados sobrevivem ao restart', 11000, 0);
  await code(`${JAVA}/seed/SeedService.java`, [63, 74], 'SeedService: carrega o seed.json na 1ª execução', 13000, 30);
  await code('src/main/resources/static/js/store.js', [29, 64], 'store.js: o único arquivo do front que mudou (fetch)', 15000, 14);
  }
  await scene('outro', 'Fim');
  await card(`<div style="text-align:center"><div style="font-size:46px;font-weight:600">Reading Tracker</div>
     <div style="font:19px system-ui,sans-serif;margin-top:16px">github.com/gabrielhsp-sys/reading-tracker · tag delivery-2</div>
     <div style="font:17px system-ui,sans-serif;margin-top:22px;color:#6b5f52">Gabriel Henrique Silva Pereira · Pedro Gustavo da S. Fernandes</div></div>`, 7000);
  mark('end', 'end');
} catch (error) {
  console.error('RECORDING FAILED at', marks.at(-1)?.id, error);
  fs.writeFileSync(path.join(OUT, 'error.txt'), `${marks.at(-1)?.id}\n${error && error.stack}`);
  await page.screenshot({ path: path.join(OUT, 'failure.png') }).catch(() => {});
  process.exitCode = 1;
} finally {
  const video = page.video();
  await context.close();
  if (video) fs.copyFileSync(await video.path(), path.join(OUT, 'demo.webm'));
  fs.writeFileSync(path.join(OUT, 'marks.json'), JSON.stringify(marks, null, 2));
  await browser.close();
  if (MODE === 'real' && server) { try { process.kill(-server.pid, 'SIGINT'); } catch {} }
}
