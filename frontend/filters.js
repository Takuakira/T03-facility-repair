import { query } from "./api.js";
import { esc, field, localTime, submit, values } from "./ui.js";

export function link(path, params) {
  const search = query(params);
  return "#/" + path + (search ? "?" + esc(search) : "");
}

export function pagination(path, params, { page, size, total }) {
  const pages = Math.max(1, Math.ceil(total / size));
  const button = (label, target, enabled) =>
    enabled
      ? `<a class="btn btn-sm" href="${link(path, { ...params, page: target })}">${label}</a>`
      : `<button class="btn btn-sm" disabled>${label}</button>`;
  return `<div class="pagination"><span>共 ${total} 条 · 每页 ${size} 条</span>
    <div class="pagination-controls">${button("上一页", page - 1, page > 1)}
      <span class="mono">${page} / ${pages}</span>${button("下一页", page + 1, page < pages)}</div></div>`;
}

export function timeFields(params, required = false) {
  const date = (key, label) =>
    field(
      label,
      `<input class="input" type="datetime-local" name="${key}"
    value="${params[key] ? localTime(params[key]).replace(" ", "T") : ""}" ${required ? "required" : ""}>`
    );
  return date("from", "开始时间") + date("to", "结束时间（不含）");
}

export function filterButtons(reset) {
  return `<div class="filter-actions">${submit("查询")}<a class="btn" href="${reset}">重置</a></div>`;
}

export function bindFilters(root, path, fixed, reload) {
  const form = root.querySelector(".filter-bar");
  form.oninput = () => form.elements.to?.setCustomValidity("");
  form.onsubmit = (event) => {
    event.preventDefault();
    const params = { ...fixed, ...values(form) };
    for (const key of ["from", "to"]) {
      if (params[key]) params[key] = new Date(params[key]).toISOString();
    }
    if (params.from && params.to && params.from >= params.to) {
      form.elements.to.setCustomValidity("结束时间必须晚于开始时间");
      form.reportValidity();
      return;
    }
    const hash = "#/" + path + "?" + query(params);
    if (location.hash === hash) reload();
    else location.hash = hash;
  };
}
