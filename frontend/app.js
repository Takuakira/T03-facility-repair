import { facilities, statistics } from "./admin.js";
import { api, signedIn, setSession } from "./api.js";
import { esc, field, input, notice, submit, handle, errorPage } from "./ui.js";
import { list, create, detail, clearDrafts } from "./orders.js";

const app = document.querySelector("#app");
const roles = { REQUESTER: "报修人", DISPATCHER: "派工员", TECHNICIAN: "维修员" };
const titles = { REQUESTER: "我的工单", DISPATCHER: "全部工单", TECHNICIAN: "分派给我的工单" };
const home = "#/work-orders";
let user,
  previous = home,
  epoch = 0;

function auth(register = false, message = "", username = "") {
  app.innerHTML = `<main class="auth-page"><div class="auth-layout card">
    <section class="cover">
      <div class="brand-title"><span class="brand-mark">T03</span>校园运维</div>
      <h1>设施报修与派工平台</h1><p>Campus Facility Maintenance</p>
      <svg viewBox="0 0 400 180" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.5">
        <defs><pattern id="windows" width="18" height="22" patternUnits="userSpaceOnUse">
          <path d="M4 5h8v12H4z" fill="#8ecaff" fill-opacity=".18"/></pattern></defs>
        <circle cx="292" cy="60" r="48" fill="#629cf5" fill-opacity=".32" stroke="none"/>
        <path d="M0 164h400M26 164V85h120v79m110 0V65h118v99M17 85h133m105-20h128M277 65V50h47v15"/>
        <path fill="url(#windows)" d="M34 93h101v61H34zM269 75h95v79h-95z"/>
        <path d="M143 164V55l58-34 58 34v109M134 60l67-40 67 40zM144 108h115M159 164v-48h84v48M175 116v48m18 0v-48m16 0v48m18 0v-48"/>
        <circle cx="201" cy="84" r="15"/><path d="M201 74v10l7 5M122 171h158M113 178h176"/>
      </svg>
    </section>
    <section class="auth-card"><div class="auth-tabs">
      <button class="auth-tab ${register ? "" : "active"}">账号登录</button>
      <button class="auth-tab ${register ? "active" : ""}">报修人注册</button></div>
      ${message ? `<div class="alert alert-info">${esc(message)}</div>` : ""}
      <form class="form-grid">
        ${field("用户名", input("username", 32, username, 'required autocomplete="username"'))}
        ${register ? field("显示名称", input("displayName", 50)) : ""}
        ${field("密码", input("password", 72, "", `type="password" required minlength="${register ? 6 : 1}" autocomplete="${register ? "new" : "current"}-password"`))}
        ${notice}${submit(register ? "注册报修账号" : "登录")}
      </form></section></div></main>`;
  app.querySelectorAll(".auth-tab").forEach((el, i) => (el.onclick = () => auth(!!i)));
  const form = app.querySelector("form");
  handle(form, async (data) => {
    if (new TextEncoder().encode(data.password).length > 72)
      throw new Error("密码不能超过 72 个 UTF-8 字节");
    const result = await api(register ? "auth/register" : "auth/login", "POST", data);
    if (!form.isConnected) return;
    if (register) return auth(false, "注册成功，请登录", data.username);
    setSession(result);
    form.reset();
    route();
  });
}

function logout(expired = false) {
  epoch++;
  user = null;
  previous = home;
  clearDrafts();
  setSession(null);
  if (!expired) history.replaceState(null, "", home);
  auth(false, expired ? "登录已过期，请重新登录" : "");
}

function shell(title, path, params) {
  const { role, displayName, username } = user;
  const roleTag = `<span class="t03-role-badge" data-role="${role}">${roles[role]}</span>`;
  const queue = role === "DISPATCHER" && params.status === "PENDING_ASSIGNMENT";
  const nav = (href, text, active, icon) => `<a href="${href}" class="nav-item ${active ? "active" : ""}">
    <span class="nav-item-left"><svg width="18" height="18" viewBox="0 0 24 24" stroke="currentColor" fill="none" stroke-width="1.8" stroke-linejoin="round"><path d="${icon}"/></svg>${text}</span></a>`;
  app.innerHTML = `<div class="app-shell"><div class="sidebar-overlay"></div>
    <aside class="sidebar"><div class="sidebar-brand">
      <div class="brand-title"><span class="brand-mark">T03</span>校园设施报修与派工</div>
      <div class="brand-sub">Campus Facility Maintenance</div></div>
      <nav class="sidebar-nav"><div class="nav-group-label">工单工作台</div>
      ${nav(home, titles[role], path.startsWith("work-orders") && !queue && !path.endsWith("/new"), "M4 3h16v18H4zM8 8h8M8 12h8M8 16h5")}
      ${role === "REQUESTER" ? nav(home + "/new", "提交报修", path.endsWith("/new"), "M12 4v16M4 12h16") : ""}
      ${
        role === "DISPATCHER"
          ? `${nav(home + "?status=PENDING_ASSIGNMENT", "待派工队列", queue, "M14 2 4 14h7l-1 8 10-12h-7z")}
      <div class="nav-group-label">主数据与统计</div>
      ${nav("#/facilities", "设施与分类管理", path === "facilities", "M3 21h18M5 21V3h10v18m0-13h5v13M8 7h4M8 11h4M8 15h4")}
      ${nav("#/statistics", "运维统计", path === "statistics", "M3 3v18h18M8 18v-6m5 6V5m5 13V9")}`
          : ""
      }
      </nav>
      <div class="sidebar-user"><div class="sidebar-user-top"><strong>${esc(displayName)}</strong>${roleTag}</div>
      <div class="sidebar-user-account mono">@${esc(username)}</div>
      <button class="btn-logout">退出登录</button></div>
    </aside>
    <div class="main-area"><header class="topbar"><div class="topbar-left">
      <button class="mobile-menu-btn" aria-label="打开菜单">☰</button>
      <div class="page-breadcrumb">工作台 / <strong>${title}</strong></div></div>
      <div class="topbar-right">${roleTag} ${esc(displayName)}</div></header>
      <main class="content-wrap"><div aria-label="加载中" class="card card-body">${'<div class="skeleton-row"></div>'.repeat(4)}</div></main>
    </div></div>`;
  const menu = () =>
    app.querySelectorAll(".sidebar,.sidebar-overlay").forEach((el) => el.classList.toggle("open"));
  app.querySelector(".mobile-menu-btn").onclick = menu;
  app.querySelector(".sidebar-overlay").onclick = menu;
  app.querySelector(".btn-logout").onclick = () => logout();
  return app.querySelector("main");
}

async function route() {
  const ticket = ++epoch;
  if (!signedIn()) return auth();
  let root = app;
  try {
    if (!user) {
      const me = await api("auth/me");
      if (ticket !== epoch) return;
      if (!me.enabled || !Object.hasOwn(roles, me.role)) return logout(true);
      user = me;
    }
    const [path, search] = (location.hash.slice(2) || "work-orders").split("?");
    const params = Object.fromEntries(new URLSearchParams(search));
    const id = path.match(/^work-orders\/([1-9]\d*)$/)?.[1];
    const title = id
      ? "工单详情"
      : {
          "work-orders": titles[user.role],
          "work-orders/new": "提交报修",
          facilities: "设施与分类管理",
          statistics: "运维统计"
        }[path];
    root = shell(typeof title === "string" ? title : "页面不可访问", path, params);
    window.scrollTo(0, 0);
    if (id) return await detail(root, user, id, previous, route);
    if (path === "work-orders") {
      previous = location.hash || home;
      return await list(root, user, title, params, route);
    }
    if (path === "work-orders/new" && user.role === "REQUESTER") return await create(root, user);
    if (user.role === "DISPATCHER" && path === "facilities") return await facilities(root, params, route);
    if (user.role === "DISPATCHER" && path === "statistics") return await statistics(root, params, route);
    throw { status: 403 };
  } catch (error) {
    if (ticket !== epoch) return;
    if (!user) {
      setSession(null);
      return auth(false, "暂时无法获取账号信息，请重新登录");
    }
    errorPage(root, error);
  }
}

window.addEventListener("expired", () => logout(true));
window.addEventListener("hashchange", route);
app.onclick = (event) => {
  if (event.target.closest("[data-refresh]") || event.target.closest("a")?.hash === location.hash) route();
};
route();
