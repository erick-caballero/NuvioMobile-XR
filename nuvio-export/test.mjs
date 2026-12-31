// Runs both exporters against a stand-in for the Nuvio server: node nuvio-export/test.mjs
import assert from "node:assert/strict";
import { execFile } from "node:child_process";
import { mkdtemp, readFile, rm, stat } from "node:fs/promises";
import { createServer } from "node:http";
import { createRequire } from "node:module";
import { tmpdir } from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";

const here = path.dirname(fileURLToPath(import.meta.url));
const { chromium } = createRequire(import.meta.url)("playwright");
const fixture = JSON.parse(await readFile(path.join(here, "../testFixtures/nuvio-backup.json"), "utf8"));
const calls = [];

const server = createServer(async (request, response) => {
  // What Nuvio's own web apps need from the server, too: they are served from other origins.
  response.setHeader("Access-Control-Allow-Origin", "*");
  response.setHeader("Access-Control-Allow-Headers", "apikey, authorization, content-type");
  if (request.method === "OPTIONS") return response.writeHead(204).end();
  let body = "";
  for await (const chunk of request) body += chunk;
  const data = JSON.parse(body || "{}");
  calls.push(request.url);
  const send = (status, value) => response.writeHead(status, { "Content-Type": "application/json" }).end(value === undefined ? "" : JSON.stringify(value));
  if (request.headers.apikey !== "test-key") return send(401, { message: "Invalid API key" });
  if (request.url.startsWith("/auth/v1/token")) {
    return data.password === "correct horse" ? send(200, { access_token: "t".repeat(40) }) : send(400, { msg: "Invalid login credentials" });
  }
  if (request.headers.authorization !== "Bearer " + "t".repeat(40)) return send(401, { message: "Not signed in" });
  if (request.url.endsWith("/sync_export_account_backup")) return send(200, fixture);
  if (request.url.endsWith("/sync_pull_provider_credentials")) {
    return send(200, data.p_profile_id === 1 ? [
      { provider: "tmdb", credential_json: { api_key: "tmdb-key" } },
      { provider: "debrid:torbox", credential_json: { api_key: "torbox-key" } },
      { provider: "trakt", credential_json: { access_token: "must not be exported" } },
    ] : []);
  }
  if (request.url.startsWith("/auth/v1/logout")) return send(204);
  return send(404, { message: "Unknown call" });
});
await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
const address = `http://127.0.0.1:${server.address().port}`;
const folder = await mkdtemp(path.join(tmpdir(), "nuvio-export-"));
const expectedKeys = [
  { profile_id: 1, provider: "tmdb", credential_json: { api_key: "tmdb-key" } },
  { profile_id: 1, provider: "debrid:torbox", credential_json: { api_key: "torbox-key" } },
];

async function page() {
  const browser = await chromium.launch();
  try {
    const tab = await browser.newPage({ viewport: { width: 900, height: 1100 }, colorScheme: process.env.SCHEME || "light" });
    const errors = [];
    tab.on("pageerror", (error) => errors.push(error.message));
    await tab.goto("file://" + path.join(here, "index.html"));
    await tab.fill("#email", "me@example.test");
    await tab.fill("#password", "wrong");
    await tab.click("summary");
    await tab.fill("#key", "test-key");

    await tab.fill("#server", "http://nuvio.example");
    await tab.click("#submit");
    await tab.waitForSelector("#message.bad");
    assert.match(await tab.textContent("#message"), /https/, "a password must not go out unencrypted");
    assert.equal(calls.length, 0);

    await tab.fill("#server", address);
    await tab.click("#submit");
    await tab.waitForFunction(() => document.querySelector("#message").textContent.includes("Invalid login"));
    assert.equal(await tab.isVisible("#result"), false);

    await tab.fill("#password", "correct horse");
    await tab.check("#keys");
    await tab.click("#submit");
    await tab.waitForSelector("#result:not([hidden])");
    assert.equal(await tab.inputValue("#password"), "", "the password is forgotten once it was used");
    if (process.env.SHOT) await tab.screenshot({ path: process.env.SHOT, fullPage: true });
    const [download] = await Promise.all([tab.waitForEvent("download"), tab.click("#download")]);
    assert.match(download.suggestedFilename(), /^nuvio-backup-\d{4}-\d\d-\d\d\.json$/);
    const saved = JSON.parse(await readFile(await download.path(), "utf8"));
    assert.deepEqual(saved, { ...fixture, provider_credentials: expectedKeys });
    assert.equal(calls.at(-1), "/auth/v1/logout?scope=local");
    assert.deepEqual(errors, []);
  } finally {
    await browser.close();
  }
}

async function script() {
  const output = path.join(folder, "backup.json");
  // getpass falls back to standard input without a terminal.
  const run = (password, args = []) => new Promise((resolve) => {
    const child = execFile("python3", [path.join(here, "nuvio_export.py"), "--email", "me@example.test", "--server", address,
      "--server-key", "test-key", "--output", output, ...args], (error, stdout, stderr) => resolve({ code: error ? error.code : 0, stdout, stderr }));
    child.stdin.end(password + "\n");
  });
  const failed = await run("wrong");
  assert.equal(failed.code, 1);
  assert.match(failed.stderr, /Invalid login credentials/);

  assert.equal((await run("correct horse")).code, 0);
  assert.deepEqual(JSON.parse(await readFile(output, "utf8")), fixture, "no keys unless asked for");
  assert.equal((await stat(output)).mode & 0o777, 0o600);

  assert.equal((await run("correct horse", ["--keys"])).code, 0);
  assert.deepEqual(JSON.parse(await readFile(output, "utf8")), { ...fixture, provider_credentials: expectedKeys });
}

try {
  await page();
  await script();
  console.log("OK: the page and the script export the same account");
} finally {
  server.close();
  await rm(folder, { recursive: true });
}
