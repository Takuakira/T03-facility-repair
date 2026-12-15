import { api, optionsFor, query } from "./api.js";
import { esc, statuses, badge, field, input, options, submit, handle, notice } from "./ui.js";
import { link, pagination, timeFields, bindFilters, filterButtons } from "./filters.js";

const categories = "facility-categories";
const catalog = "facilities";
const entry = "#/facilities";
const categoryEntry = entry + "?tab=categories";

export async function facilities(root, params, reload) {
  const category = params.tab === "categories";
  const type = category ? "分类" : "设施";
  const path = category ? categories : catalog;
  const tab = category ? "categories" : "";
  const { page, keyword, enabled } = params;
  const categoryId = category ? "" : params.categoryId;
  const filters = { keyword, enabled, categoryId };
  const [data, groups] = await Promise.all([
    api(path + "?" + query({ ...filters, page: page || 1, size: 10 })),
    category ? [] : optionsFor(categories)
  ]);
  function groupOptions(selected, editing) {
    return `<select name="categoryId" class="select" ${editing ? "required" : ""}>
      <option value="">${editing ? "请选择分类" : "全部分类"}</option>
      ${options(groups, (g) => g.name + (g.enabled ? "" : "（停用）"), selected)}</select>`;
  }
  root.innerHTML = `<div class="page-head"><h1>设施与分类管理</h1>
    <button class="btn btn-primary" id="add">＋ 新增${type}</button></div>
    <div class="filter-tabs"><a class="filter-tab ${category ? "" : "active"}" href="${entry}">设施列表</a>
      <a class="filter-tab ${category ? "active" : ""}" href="${categoryEntry}">设施分类</a></div>
    <section class="card"><form class="filter-bar">
      ${field("关键词", input("keyword", 120, keyword, 'placeholder="名称或编码"'))}
      ${category ? "" : field("设施分类", groupOptions(categoryId, false))}
      ${field(
        "启用状态",
        `<select name="enabled" class="select"><option value="">全部状态</option>
        <option value="true" ${enabled === "true" ? "selected" : ""}>启用</option>
        <option value="false" ${enabled === "false" ? "selected" : ""}>停用</option></select>`
      )}
      ${filterButtons(category ? categoryEntry : entry)}
    </form>
    <div class="table-wrap"><table><thead><tr><th>编码</th><th>名称</th>${category ? "" : "<th>分类</th><th>位置</th>"}
      <th>状态</th><th>操作</th></tr></thead><tbody>
      ${data.records
        .map(
          (item) => `<tr><td class="mono">${esc(item.code)}</td><td>${esc(item.name)}</td>
        ${category ? "" : `<td>${esc(item.categoryName)}</td><td>${esc(item.location)}</td>`}
        <td><span class="tag ${item.enabled ? "tag-enabled" : "tag-disabled"}">${item.enabled ? "启用" : "停用"}</span>
          ${item.categoryEnabled === false ? '<div class="td-sub">分类已停用，不可报修</div>' : ""}</td>
        <td><div class="row"><button class="btn btn-sm" data-edit="${item.id}">编辑</button>
          <button class="btn btn-sm ${item.enabled ? "btn-danger-outline" : ""}" data-toggle="${item.id}">${item.enabled ? "停用" : "启用"}</button></div></td>
      </tr>`
        )
        .join("")}</tbody></table></div>
      ${data.records.length ? "" : '<div class="empty-state">没有匹配的记录</div>'}
      ${pagination(catalog, { ...filters, tab }, data)}</section>
    <dialog class="card" aria-labelledby="dialog-title"></dialog>`;
  bindFilters(root, catalog, { tab }, reload);
  const dialog = root.querySelector("dialog");
  function show(item = {}, toggle = false) {
    const action = toggle ? (item.enabled ? "停用" : "启用") : item.id ? "编辑" : "新增";
    const warning =
      category && item.enabled ? "停用后，该分类下的设施将无法发起新报修。历史工单不受影响。" : "";
    dialog.innerHTML = `<form class="form-grid">
      <h2 class="card-title" id="dialog-title">${action}${type}</h2>
      ${
        toggle
          ? `<div>确认${action}「${esc(item.name)}」？${warning}</div>`
          : `
        ${field("编码", input("code", 32, item.code))}
        ${field("名称", input("name", category ? 60 : 80, item.name))}
        ${category ? "" : field("分类", groupOptions(item.categoryId, true)) + field("位置", input("location", 120, item.location))}`
      }
      ${notice}<div class="row">${submit(toggle ? "确认" + action : "保存", toggle && item.enabled ? "danger" : "primary")}
        <button type="button" class="btn">取消</button></div></form>`;
    const form = dialog.querySelector("form");
    form.querySelector('[type="button"]').onclick = () => dialog.close();
    handle(form, async (body) => {
      if (body.categoryId) body.categoryId = Number(body.categoryId);
      if (toggle) await api(path + "/" + item.id + "/enabled", "PATCH", { enabled: !item.enabled });
      else if (item.id) await api(path + "/" + item.id, "PUT", body);
      else await api(path, "POST", body);
      if (!form.isConnected) return;
      dialog.close();
      await reload();
    });
    dialog.showModal();
  }
  root.querySelector("#add").onclick = () => show();
  for (const item of data.records) {
    root.querySelector(`[data-edit="${item.id}"]`).onclick = () => show(item);
    root.querySelector(`[data-toggle="${item.id}"]`).onclick = () => show(item, true);
  }
}

export async function statistics(root, params, reload) {
  const end = new Date();
  end.setHours(24, 0, 0, 0);
  const start = new Date(end);
  start.setDate(start.getDate() - 30);
  const range = { from: params.from || start.toISOString(), to: params.to || end.toISOString() };
  const [summary, distribution] = await Promise.all(
    ["summary", "status-distribution"].map((path) => api("statistics/" + path + "?" + query(range)))
  );
  const counts = Object.fromEntries(distribution.map((row) => [row.status, row.count]));
  const total = distribution.reduce((sum, row) => sum + row.count, 0);
  const minutes = summary.averageHandlingMinutes;
  root.innerHTML = `<div class="page-head"><h1>运维统计</h1><span class="muted">本机时间 · 默认最近 30 天（含今天）</span></div>
    <form class="filter-bar card range">${timeFields(range, true)}${filterButtons("#/statistics")}</form>
    <div class="kpi-grid">
      <section class="card kpi-card"><div class="kpi-label">平均处理时长（分钟）</div>
        <div class="kpi-value mono">${minutes == null ? "暂无样本" : minutes.toFixed(2)}</div>
        <div class="kpi-sub">按关闭时间统计，从报修到关单，包含返工时间</div></section>
      <section class="card kpi-card"><div class="kpi-label">返工单数</div>
        <div class="kpi-value mono">${summary.reworkedOrders}</div>
        <div class="kpi-sub">按退回时间统计，重复退回的工单只计一次</div></section>
    </div>
    <section class="card"><div class="card-header"><h2 class="card-title">工单状态分布</h2>
      <span class="muted">期间新建 ${total} 单 · 点击状态查看工单</span></div>
      <div class="card-body">${Object.keys(statuses)
        .map((status) => {
          const count = counts[status] || 0;
          return `<a class="dist-row" href="${link("work-orders", { ...range, status })}">${badge(status)}
          <div class="dist-bar-track"><div class="dist-bar-fill" style="width:${total ? (count / total) * 100 : 0}%"></div></div>
          <span class="mono dist-count">${count} 单 →</span></a>`;
        })
        .join("")}</div></section>`;
  bindFilters(root, "statistics", {}, reload);
}
