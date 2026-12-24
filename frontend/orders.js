import { api, optionsFor, query } from "./api.js";
import { link, pagination, timeFields, filterButtons, bindFilters } from "./filters.js";
import {
  statuses,
  esc,
  badge,
  localTime,
  area,
  field,
  input,
  submit,
  handle,
  notice,
  options,
  refresh,
  errorPage
} from "./ui.js";

const home = "#/work-orders";
const draftPrefix = "t03.action.";
const pending = "t03.pending";
export function clearDrafts() {
  for (const key of Object.keys(sessionStorage)) {
    if (key.startsWith(draftPrefix)) sessionStorage.removeItem(key);
  }
  sessionStorage.removeItem(pending);
}

export async function list(root, user, title, params, reload) {
  const { status, facilityId, keyword, from, to, page } = params;
  const filters = { status, facilityId, keyword, from, to };
  const [data, facilities] = await Promise.all([
    api("work-orders?" + query({ ...filters, page: page || 1, size: 10 })),
    optionsFor("facilities").catch(() => [])
  ]);
  const tabs = Object.entries({ "": "全部", ...statuses })
    .map(
      ([value, label]) =>
        `<a class="filter-tab ${(status || "") === value ? "active" : ""}" href="${link("work-orders", { ...filters, status: value })}">${label}</a>`
    )
    .join("");
  root.innerHTML = `<div class="page-head"><h1>${title}</h1>
    ${user.role === "REQUESTER" ? '<a href="#/work-orders/new" class="btn btn-primary">＋ 提交报修</a>' : ""}</div>
    <div class="filter-tabs">${tabs}</div>
    <section class="card">
    <form class="filter-bar">
      ${field("工单标题", input("keyword", 100, keyword, 'placeholder="搜索标题关键词"'))}
      ${field(
        "报修设施",
        `<select class="select" name="facilityId"><option value="">全部设施</option>
        ${facilityId && !facilities.some((f) => String(f.id) === facilityId) ? `<option selected value="${esc(facilityId)}">设施 #${esc(facilityId)}</option>` : ""}
        ${options(facilities, (f) => f.name + " · " + f.code, facilityId)}</select>`
      )}
      ${timeFields(filters)}${filterButtons(home)}
    </form>
    ${!facilities.length ? '<div class="muted card-body">暂无可选设施，仍可按其他条件筛选。</div>' : ""}
    <div class="table-wrap"><table><thead><tr><th>工单号</th><th>故障标题</th><th>设施</th>
      <th>当前状态</th><th>报修人</th><th>维修员</th><th>报修时间</th><th>操作</th></tr></thead>
      <tbody>${data.records
        .map(
          (o) => `<tr class="clickable" data-id="${o.id}">
        <td class="mono">#${o.id}</td><td class="subject"><strong>${esc(o.title)}</strong></td>
        <td>${esc(o.facilityName)}<div class="td-sub">${esc(o.categoryName)}</div></td>
        <td>${badge(o.status)}</td><td>${esc(o.reporterName)}</td><td>${esc(o.assigneeName || "待指派")}</td>
        <td class="mono time">${localTime(o.createdAt)}</td><td><a href="${home}/${o.id}">查看详情</a></td></tr>`
        )
        .join("")}
      </tbody></table></div>
    ${data.records.length ? "" : '<div class="empty-state">暂无工单</div>'}
    ${pagination("work-orders", filters, data)}</section>`;
  bindFilters(root, "work-orders", { status }, reload);
  root.querySelectorAll("tr[data-id]").forEach(
    (row) =>
      (row.onclick = (e) => {
        if (!e.target.closest("a")) location.hash = home + "/" + row.dataset.id;
      })
  );
}

function requestId() {
  if (crypto.randomUUID) return crypto.randomUUID();
  const bytes = crypto.getRandomValues(new Uint8Array(16));
  bytes[6] = (bytes[6] & 15) | 64;
  bytes[8] = (bytes[8] & 63) | 128;
  const hex = Array.from(bytes, (n) => n.toString(16).padStart(2, "0")).join("");
  return hex.replace(/(.{8})(.{4})(.{4})(.{4})(.{12})/, "$1-$2-$3-$4-$5");
}

export async function create(root, user) {
  const facilities = (await optionsFor("facilities", { enabled: true })).filter(
    (f) => f.enabled && f.categoryEnabled
  );
  const saved = JSON.parse(sessionStorage.getItem(pending) || "null");
  const draft = saved?.userId === user.id ? saved : { userId: user.id, requestId: requestId() };
  root.innerHTML = `<div class="page-head"><h1>提交报修</h1></div>
    <form class="card card-body form-grid report">
      ${field(
        "报修设施",
        `<select class="select" name="facilityId" required><option value="">${facilities.length ? "请选择设施" : "暂无可报修设施"}</option>
        ${options(facilities, (f) => f.name + " · " + f.location + " · " + f.code, draft.facilityId)}</select>`
      )}
      <div class="muted" id="location"></div>
      ${field("故障标题", input("title", 100, draft.title))}
      ${field("故障描述", `<textarea class="textarea" name="description" required maxlength="1000" placeholder="请描述故障现象、发生时间和影响范围">${esc(draft.description)}</textarea>`)}
      ${draft.title ? '<div class="alert alert-warning">上次提交结果尚未确认，重试将复用原报修编号。请先到工单列表核对。</div>' : ""}
      ${notice}
      <div class="row">${submit("提交报修")}<a href="${home}" class="btn">返回工单列表</a>
      <button class="btn" type="button" id="reset">清空重填</button></div>
    </form>`;
  const form = root.querySelector("form");
  const select = form.elements.facilityId;
  select.onchange = () => {
    const f = facilities.find((item) => item.id === Number(select.value));
    root.querySelector("#location").textContent = f ? [f.categoryName, f.location, f.code].join(" · ") : "";
  };
  select.onchange();
  root.querySelector("#reset").onclick = () => {
    sessionStorage.removeItem(pending);
    location.reload();
  };
  handle(
    form,
    async (data) => {
      const body = { ...data, facilityId: Number(data.facilityId), requestId: draft.requestId };
      sessionStorage.setItem(pending, JSON.stringify({ ...body, userId: user.id }));
      const order = await api("work-orders", "POST", body);
      if (JSON.parse(sessionStorage.getItem(pending) || "null")?.requestId === draft.requestId)
        sessionStorage.removeItem(pending);
      if (form.isConnected) location.hash = home + "/" + order.id;
    },
    (error, alert) => {
      if (error.code === "DUPLICATE_REQUEST") {
        alert.innerHTML = '该报修已提交，请先到列表核对。<a href="#/work-orders">前往工单列表</a>';
      } else if (!error.status || error.status >= 500) {
        alert.textContent += "。结果尚未确认，重试将复用原报修编号，避免重复建单。";
      } else if (form.isConnected) sessionStorage.removeItem(pending);
    }
  );
}

function actions(order, user) {
  const { status, assigneeId, reporterId } = order;
  if (user.role === "DISPATCHER") {
    if (status === "PENDING_ASSIGNMENT") return { assign: "指派维修员" };
    if (status === "ACCEPTED") return { close: "确认关闭工单" };
  }
  if (user.role === "TECHNICIAN" && assigneeId === user.id) {
    if (status === "ASSIGNED") return { start: "开始维修" };
    if (status === "REWORK_REQUIRED") return { start: "开始返工" };
    if (status === "REPAIRING") return { finish: "提交维修结果" };
  }
  if (user.role === "REQUESTER" && reporterId === user.id && status === "PENDING_ACCEPTANCE") {
    return { accept: "验收通过", reject: "退回返工" };
  }
  return {};
}

function technicianLabel(t) {
  const name = `${t.displayName} (${t.username})`;
  if (t.activeOrderCount == null) return name;
  return `${name} · 当前 ${t.activeOrderCount} 单 · 同类已关 ${t.categoryCompletedCount} 单`;
}

function dispatchHint(technicians, categoryName) {
  const first = technicians?.[0];
  if (first?.activeOrderCount == null) return "";
  const tied = technicians.filter(
    (t) => t.activeOrderCount === first.activeOrderCount && t.categoryCompletedCount === first.categoryCompletedCount
  ).length;
  let title = `推荐 ${first.displayName}`;
  let reason = "当前任务最少";
  if (technicians.length === 1) {
    title = first.displayName;
    reason = "只有一位可用维修员";
  } else if (tied > 1) {
    title = `前 ${tied} 位并列推荐`;
    reason = "两项数据相同，按维修员编号排列";
  } else if (first.activeOrderCount === technicians[1].activeOrderCount) {
    reason = "当前任务数相同，同类已关单数更多";
  }
  return `<div class="alert alert-info"><div>
    <strong>${esc(title)}</strong> · 当前 ${esc(first.activeOrderCount)} 单 · ${esc(categoryName)}已关 ${esc(first.categoryCompletedCount)} 单
    <div class="muted">${reason}。请手动选择维修员。</div>
  </div></div>`;
}

function actionForm(action, label, technicians) {
  const assign = action === "assign";
  const reject = action === "reject";
  return `<form data-action="${action}">
    ${
      assign
        ? field(
            "维修员",
            `<select class="select" name="technicianId" required>
      <option value="">${technicians.length ? "请选择维修员" : "暂无可用维修员"}</option>
      ${options(technicians, technicianLabel)}</select>`
          )
        : ""
    }
    ${action === "finish" ? field("维修说明", area("summary", 1000)) : ""}
    ${reject ? field("退回原因", area("reason", 500)) : field("备注（选填）", input("note", 500, "", ""))}
    ${notice}${submit(label, reject ? "danger-outline" : ["close", "accept"].includes(action) ? "success" : "primary")}
    </form>`;
}

function historyCards(order, records, rejects, logs) {
  return `<div class="detail-columns">
    <div class="stack">
      <section class="card"><div class="card-header"><h2 class="card-title">故障描述</h2></div>
        <div class="card-body pre">${esc(order.description)}</div></section>
      <section class="card"><div class="card-header"><h2 class="card-title">维修记录</h2>
        <span class="muted">共 ${records.length} 轮完工记录</span></div>
        <div class="card-body">${
          records
            .map((r) => {
              // Each rejection follows exactly one completed round, including when timestamps tie.
              const reject = rejects[r.roundNo - 1];
              return `<article class="round-card"><div class="round-card-head">
            <span class="round-pill">第 ${r.roundNo} 轮维修${r.roundNo > 1 ? "（返工）" : ""}</span>
            <span class="muted">${esc(r.technicianName)} · ${localTime(r.finishedAt)}</span></div>
            <div class="round-card-body">${esc(r.summary)}</div>
            ${
              reject
                ? `<div class="rework-reason-callout"><div class="rework-reason-title">
              第 ${r.roundNo} 轮验收退回原因 <span>${esc(reject.operatorName)} · ${localTime(reject.changedAt)}</span></div>
              <div class="rework-reason-text">${esc(reject.note)}</div></div>`
                : ""
            }</article>`;
            })
            .join("") || '<div class="muted">暂无完工记录</div>'
        }</div>
      </section>
    </div>
    <section class="card"><div class="card-header"><h2 class="card-title">状态流转时间线</h2>
      <button class="btn btn-sm" id="sort">时间正序 ↑</button></div>
      <div class="card-body"><div class="timeline">${logs
        .map((log, i) => {
          const style = log.toStatus === "REWORK_REQUIRED" ? "is-rework" : "";
          return `<div class="timeline-item ${style} ${i === logs.length - 1 ? "is-latest" : ""}">
          <span class="timeline-dot"></span><div class="timeline-head">
          ${log.fromStatus ? badge(log.fromStatus) : '<span class="tag">新建报修</span>'} → ${badge(log.toStatus)}</div>
          <div class="timeline-meta">${esc(log.operatorName)} · <span class="mono">${localTime(log.changedAt)}</span></div>
          ${log.note ? `<div class="timeline-note ${style}">${esc(log.note)}</div>` : ""}</div>`;
        })
        .join("")}</div></div>
    </section>
  </div>`;
}

export async function detail(root, user, id, previous, reload) {
  const path = "work-orders/" + id;
  const [o, logs, records] = await Promise.all([
    api(path),
    api(path + "/status-logs"),
    api(path + "/repair-records")
  ]);
  if (!root.isConnected) return;
  const rejects = logs.filter((log) => log.toStatus === "REWORK_REQUIRED");
  const allowed = actions(o, user);
  const technicians = allowed.assign
    ? await api("users/technicians?" + query({ categoryId: o.categoryId })).catch(() => null)
    : [];
  if (!root.isConnected) return;
  const rework = o.status === "REWORK_REQUIRED";
  const draftKey = draftPrefix + user.id + "." + id;
  const saved = JSON.parse(sessionStorage.getItem(draftKey) || "{}");
  const stale = Object.entries(saved).filter(([action]) => !allowed[action]);
  const meta = (label, value, sub) => `<div><div class="meta-item-label">${label}</div>
    <div class="meta-item-val">${esc(value)}</div><div class="meta-item-sub">${esc(sub)}</div></div>`;
  root.innerHTML = `<div class="page-head"><a class="btn btn-sm" href="${esc(previous)}">← 返回工单列表</a>
    <div class="row"><span class="tag mono">版本 v${o.version}</span>${refresh}</div></div>
    <section class="card detail-header"><div class="detail-id-row"><span class="detail-id mono">工单 #${o.id}</span>
      ${badge(o.status, true)}<span class="tag">${o.repairRound ? "第 " + o.repairRound + " 轮维修" : "尚未开工"}</span>
      ${rejects.length ? `<span class="tag tag-rework">曾退回返工（${rejects.length} 次）</span>` : ""}</div>
      <h1 class="detail-title">${esc(o.title)}</h1>
      <div class="meta-grid">
        ${meta("报修设施与分类", o.facilityName, o.categoryName)}
        <div id="facility">${meta("设施位置", "查询中…", "")}</div>
        ${meta("参与人员", "报修人 · " + o.reporterName, "维修员 · " + (o.assigneeName || "待指派"))}
        ${meta("关键时间", "创建 " + localTime(o.createdAt), (o.closedAt ? "关闭 " : "更新 ") + localTime(o.closedAt || o.updatedAt))}
      </div></section>
    ${
      stale.length
        ? `<div class="alert alert-warning pre">状态已变化，以下草稿未提交：${esc(stale.flatMap(([, d]) => Object.values(d)).join("\n"))}
      <button class="btn btn-sm" id="discard">丢弃草稿</button></div>`
        : ""
    }
    <section class="card action-panel ${rework ? "rework-action" : allowed.accept ? "accept-action" : Object.keys(allowed).length ? "active-action" : "readonly-action"}">
      <div class="action-body stack">
        ${dispatchHint(technicians, o.categoryName)}
        ${rework ? `<div class="alert alert-danger pre">退回原因 · ${esc(rejects.at(-1)?.note)}</div>` : ""}
        ${allowed.accept ? `<strong class="pre">本轮维修结果 · ${esc(records.at(-1)?.summary)}</strong>` : ""}
        <div class="actions">${
          !technicians
            ? "<span>无法加载维修员，请刷新工单重试。</span>"
            : Object.entries(allowed)
                .map(([action, label]) => actionForm(action, label, technicians))
                .join("") ||
              `<span class="muted">${o.status === "CLOSED" ? "工单已关闭，记录已归档。" : "当前无需您操作，可刷新查看最新进度。"}</span>`
        }</div>
      </div></section>
    ${historyCards(o, records, rejects, logs)}`;

  const locationBox = root.querySelector("#facility");
  api("facilities/" + o.facilityId)
    .then((f) => {
      locationBox.innerHTML = meta("设施位置", f.location, f.code);
    })
    .catch(() => {
      locationBox.innerHTML = meta("设施位置", "位置暂不可见", "");
    });

  const sort = root.querySelector("#sort");
  sort.onclick = () => {
    sort.textContent = root.querySelector(".timeline").classList.toggle("reverse")
      ? "时间倒序 ↓"
      : "时间正序 ↑";
  };
  if (stale.length)
    root.querySelector("#discard").onclick = () => {
      for (const [action] of stale) delete saved[action];
      sessionStorage.setItem(draftKey, JSON.stringify(saved));
      root.querySelector("#discard").parentElement.remove();
    };

  const panel = root.querySelector(".actions");
  for (const form of panel.querySelectorAll("form")) {
    const action = form.dataset.action;
    for (const [key, value] of Object.entries(saved[action] || {})) form.elements[key].value = value;
    form.oninput = () => {
      saved[action] = Object.fromEntries(new FormData(form));
      sessionStorage.setItem(draftKey, JSON.stringify(saved));
    };
    handle(
      form,
      async (data) => {
        if (panel.inert) return;
        panel.inert = true;
        if (data.technicianId) data.technicianId = Number(data.technicianId);
        if (!data.note) delete data.note;
        await api(path + "/" + action, "POST", { ...data, version: o.version });
        if (root.isConnected) {
          sessionStorage.removeItem(draftKey);
          await reload();
        }
      },
      (error, alert) => {
        panel.inert = false;
        if (error.status === 404) return errorPage(root, error);
        if (["VERSION_CONFLICT", "INVALID_TRANSITION"].includes(error.code)) {
          if (error.code === "VERSION_CONFLICT")
            alert.textContent = "工单已更新，请刷新后核对。已保留填写的内容。";
          alert.insertAdjacentHTML("beforeend", refresh);
        }
      }
    );
  }
}
