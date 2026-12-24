// Run from the worktree root, with a disposable local DB initialized from database/seed.sql.
import { createRequire } from "node:module";
const { JSDOM } = createRequire(new URL("../.local/package.json", import.meta.url))("jsdom");
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { setTimeout as pause } from "node:timers/promises";
const origin = "http://127.0.0.1:18081/";
assert(
  process.env.T03_TEST_DB === "t03_frontend",
  "This test writes to a disposable local t03_frontend database. See frontend/README.md"
);
const password = process.env.T03_DEMO_PASSWORD || readFileSync(".local/demo.key", "utf8");
const realFetch = fetch;
const html = await (await realFetch(origin)).text();
const { window } = new JSDOM(html, { url: origin });
for (const k of ["window", "document", "location", "history", "sessionStorage", "FormData", "Event"])
  globalThis[k] = window[k];
window.scrollTo = () => {};
let drop = false,
  lastRequest,
  duplicate,
  conflict,
  denied;
globalThis.fetch = async (path, init) => {
  const res = await realFetch(new URL(path, origin), init);
  if (path === "/api/work-orders" && init.method === "POST") {
    const rid = JSON.parse(init.body).requestId;
    if (drop) {
      drop = false;
      lastRequest = rid;
      await res.text();
      // The database committed, but no response reaches the form before its real deadline.
      return new Promise((_, reject) => {
        const timeout = setTimeout(() => reject(new Error("missing client timeout")), 18000);
        init.signal.addEventListener(
          "abort",
          () => {
            clearTimeout(timeout);
            reject(init.signal.reason);
          },
          { once: true }
        );
      });
    }
    if (res.status === 409)
      duplicate = rid === lastRequest && (await res.clone().json()).code === "DUPLICATE_REQUEST";
  }
  if (path.endsWith("/assign") && res.status === 409) conflict = (await res.clone().json()).code;
  if (res.status === 404) denied = path;
  return res;
};
await import("./app.js");
const { api } = await import("./api.js");
const $ = (s) => document.querySelector(s);
const count = (s) => document.querySelectorAll(s).length;
const text = () => document.body.textContent.replace(/\s+/g, " ");
async function wait(fn, msg = "page") {
  for (let i = 0; i < 700; i++) {
    if (fn()) return;
    await pause(30);
  }
  throw Error(msg + " " + text().slice(0, 450));
}
async function submit(selector, data) {
  const form = $(selector);
  assert(form, selector);
  for (const [name, val] of Object.entries(data)) {
    const el = form.elements[name];
    el.value = val;
    el.dispatchEvent(new Event("input", { bubbles: true }));
  }
  assert(form.checkValidity(), "invalid " + selector);
  form.requestSubmit();
  await wait(() => !form.isConnected || form.ariaBusy === "false", selector);
}
async function login(username) {
  $(".btn-logout")?.click();
  await submit(".auth-card form", { username, password });
  await wait(() => $("tbody"), "login " + username);
}
const home = "#/work-orders";
async function open(id) {
  location.hash = home + "/" + id;
  await wait(() => $(".detail-id")?.textContent === "工单 #" + id, "detail " + id);
}
async function report(title) {
  await login("requester1");
  location.hash = home + "/new";
  await wait(() => $(".report"));
  await submit(".report", { title, description: "现场检查 <b>需处理</b>", facilityId: "1" });
  await wait(() => $(".detail-id"), "report");
  assert(text().includes("<b>需处理</b>"));
  return location.hash.split("/").at(-1);
}
async function action(name, data, status, version) {
  await submit(`[data-action="${name}"]`, data);
  await wait(() => $(".detail-header [data-status]")?.dataset.status === status, name);
  assert(text().includes("版本 v" + version));
  assert.equal(count(".timeline-item"), version + 1);
}
async function flow(rework) {
  const title = rework ? "教学楼照明面板间歇闪烁" : "照明开关按键松动";
  const id = await report(title);
  await login("dispatcher1");
  await open(id);
  const select = $("[name=technicianId]");
  assert.equal(select.value, "", "需由派工员手动选择");
  assert.match($(".action-body .alert-info").textContent, /推荐/);
  assert.match(select.options[1].text, /当前 \d+ 单 · 同类已关 \d+ 单/);
  await action("assign", { technicianId: "9" }, "ASSIGNED", 1);
  await login("technician1");
  await open(id);
  await action("start", {}, "REPAIRING", 2);
  await action("finish", { summary: "更换面板并测试" }, "PENDING_ACCEPTANCE", 3);
  await login("requester1");
  await open(id);
  if (rework) {
    await action("reject", { reason: "仍有闪烁" }, "REWORK_REQUIRED", 4);
    await login("technician1");
    await open(id);
    assert(text().includes("仍有闪烁"));
    await action("start", {}, "REPAIRING", 5);
    await action("finish", { summary: "复检照明并持续观察" }, "PENDING_ACCEPTANCE", 6);
    await login("requester1");
    await open(id);
    assert($(".round-card").textContent.includes("仍有闪烁"));
  }
  await action("accept", {}, "ACCEPTED", rework ? 7 : 4);
  await login("dispatcher1");
  await open(id);
  await action("close", {}, "CLOSED", rework ? 8 : 5);
  assert.equal(count(".round-card"), rework ? 2 : 1);
  console.log("CLOSED", id, count(".timeline-item"), count(".round-card"));
  await login("technician2");
  await assert.rejects(api("work-orders/" + id), (e) => e.status === 404);
  await login("requester2");
  location.hash = home + "/" + id;
  await wait(() => text().includes("404"));
  assert(!text().includes(title));
  assert(denied?.startsWith("/api/work-orders/" + id));
  await assert.rejects(api("work-orders/" + id), (e) => e.status === 404);
  await assert.rejects(api("users/technicians"), (e) => e.status === 403);
  await assert.rejects(api("users/technicians?categoryId=1"), (e) => e.status === 403);
  location.hash = "#/statistics";
  await wait(() => text().includes("403"));
  console.log("404 + 403", id);
}
await submit(".auth-card form", { username: "requester1", password: "invalid-" + Date.now() });
assert($(".auth-card [role=alert]:not([hidden])"));
document.querySelectorAll(".auth-tab")[1].click();
const username = "demo" + Date.now();
await submit(".auth-card form", { username, password, displayName: "模拟注册报修人" });
await wait(() => text().includes("注册成功"));
await login(username);
assert(text().includes("我的工单") && !text().includes("运维统计"));
console.log("registration, requester navigation");
await flow(true);
await flow(false);

// jsdom lacks native dialog rendering. Only exercise form behavior here.
window.HTMLDialogElement.prototype.showModal = function () {
  this.open = true;
};
window.HTMLDialogElement.prototype.close = function () {
  this.open = false;
};
await login("requester1");
location.hash = home + "/new";
await wait(() => $(".report"));
const title = "照明面板开关失灵 " + Date.now();
drop = true;
await submit(".report", { title, description: "现场复核", facilityId: 1 });
assert(text().includes("请求超时") && text().includes("复用原报修编号"));
await submit(".report", {});
assert(duplicate && text().includes("前往工单列表"));
const data = await api("work-orders?keyword=" + encodeURIComponent(title));
assert.equal(data.total, 1);
const id = data.records[0].id;
console.log("lost response + duplicate", id);
await login("dispatcher1");
await open(id);
await api("work-orders/" + id + "/assign", "POST", { version: 0, technicianId: 9 });
await submit("[data-action=assign]", { technicianId: 9, note: "保留派工草稿" });
assert.equal(conflict, "VERSION_CONFLICT");
assert.equal($("[name=note]").value, "保留派工草稿");
$(".actions [data-refresh]").click();
await wait(() => $("#discard"));
assert(text().includes("保留派工草稿"));
console.log("409 draft preserved");
location.hash = "#/statistics";
await wait(() => $(".kpi-grid"), "stats");
assert.equal(count(".dist-row"), 7);
assert(Number(document.querySelectorAll(".kpi-value")[1].textContent) >= 1);
$(".dist-row [data-status=CLOSED]").closest("a").click();
await wait(() => $("tbody"), "drilldown");
assert(count("tbody tr") >= 2);
assert([...document.querySelectorAll("tbody [data-status]")].every((e) => e.dataset.status === "CLOSED"));
location.hash = "#/statistics";
await wait(() => $(".kpi-grid"));
await submit(".filter-bar", { from: "2011-01-01T00:00", to: "2011-01-02T00:00" });
await wait(() => text().includes("暂无样本"));
location.hash = home;
await wait(() => $("tbody"));
assert.equal(count("tbody tr"), 10);
$(".pagination a").click();
await wait(() => text().includes("2 /"));
await submit(".filter-bar", { keyword: title, facilityId: 1 });
await wait(() => count("tbody tr") === 1 && text().includes(title));
console.log("stats, empty range, drilldown, page 2, keyword + facility");
const groups = "#/facilities?tab=categories";
location.hash = groups;
await wait(() => $("#add"));
const suffix = Date.now();
async function edit(selector, values) {
  $(selector).click();
  await submit("dialog form", values);
  await wait(() => $("#add") && !$("dialog").open, "save");
}
await edit("#add", { name: "电气测试", code: "G" + suffix });
const group = $("tbody [data-edit]").dataset.edit;
await edit("[data-edit='" + group + "']", { name: "电气联调" });
assert(text().includes("电气联调"));
location.hash = "#/facilities";
await wait(() => $("[name=categoryId]"));
await edit("#add", { name: "照明联调", categoryId: group, location: "一层", code: "F" + suffix });
const facility = $("tbody [data-edit]").dataset.edit;
await edit("[data-edit='" + facility + "']", { location: "二层" });
assert(text().includes("二层"));
await edit("[data-toggle='" + facility + "']", {});
await edit("[data-toggle='" + facility + "']", {});
location.hash = groups;
await wait(() => $("#add") && !$("[name=categoryId]"));
await edit("[data-toggle='" + group + "']", {});
await edit("[data-toggle='" + group + "']", {});
await submit(".filter-bar", { keyword: "CAT-01" });
await wait(() => $("[data-toggle='1']"));
await edit("[data-toggle='1']", {});
try {
  await login("requester1");
  await open(id);
  await wait(() => text().includes("位置暂不可见"));
  assert(text().includes(title));
  location.hash = home + "/new";
  await wait(() => $(".report"));
  assert(!$('option[value="1"]'));
} finally {
  await login("dispatcher1");
  await api("facility-categories/1/enabled", "PATCH", { enabled: true });
}
console.log("create, edit, toggle both; disabled category and order fallback");
const { localTime } = await import("./ui.js");
assert.equal(localTime("2026-12-01T00:00:00"), localTime("2026-12-01T00:00:00Z"));
assert.equal(localTime("2026-12-01T00:00:00"), localTime("2026-12-01T09:00:00+09:00"));
const { setSession } = await import("./api.js");
setSession({ token: "expired", expiresAt: "2099-01-01T00:00:00Z" });
await assert.rejects(api("auth/me"), (e) => e.status === 401);
assert(text().includes("登录已过期") && !$("aside"));
console.log("time, real 401");
