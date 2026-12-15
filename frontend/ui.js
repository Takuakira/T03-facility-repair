export const statuses = {
  PENDING_ASSIGNMENT: "待派工",
  ASSIGNED: "已派工",
  REPAIRING: "维修中",
  PENDING_ACCEPTANCE: "待验收",
  REWORK_REQUIRED: "待返工",
  ACCEPTED: "已验收",
  CLOSED: "已关闭"
};
export const esc = (value) =>
  String(value ?? "").replace(
    /[&<>"']/g,
    (ch) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[ch]
  );

export function localTime(value) {
  if (!value) return "—";
  const date = new Date(/(Z|[+-]\d\d:?\d\d)$/i.test(value) ? value : value + "Z");
  if (isNaN(date)) return "—";
  const pad = (n) => String(n).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

export function badge(status, large = false) {
  return `<span class="t03-status-badge ${large ? "t03-status-badge--lg" : ""}" data-status="${esc(status)}">${esc(statuses[status])}</span>`;
}
export function options(items, format, selected) {
  return items
    .map(
      (item) =>
        `<option value="${item.id}" ${String(item.id) === String(selected) ? "selected" : ""}>${esc(format(item))}</option>`
    )
    .join("");
}
export const field = (label, control) =>
  `<label class="form-field"><span class="form-label">${label}</span>${control}</label>`;
export const input = (name, max, value = "", extra = "required") =>
  `<input class="input" name="${name}" maxlength="${max}" value="${esc(value)}" ${extra}>`;
export const area = (name, max, required = true) =>
  `<textarea class="textarea" name="${name}" maxlength="${max}" ${required ? "required" : ""}></textarea>`;
export const submit = (title, style = "primary") =>
  `<button class="btn btn-${style}" type="submit">${title}</button>`;
export const notice = '<div role="alert" hidden class="alert alert-danger"></div>';
export const refresh = '<button type="button" class="btn btn-sm" data-refresh>刷新工单</button>';
export const back = '<a class="btn" href="#/work-orders">返回工单列表</a>';

export function errorPage(root, error) {
  const { status } = error;
  const denied = status === 404 || status === 403;
  const title =
    status === 404
      ? "404 工单不存在或无权访问"
      : status === 403
        ? "403 当前角色无权访问"
        : esc(error.message);
  root.innerHTML = `<div class="card empty-state"><h1>${title}</h1>
    ${denied ? "" : '<button class="btn" data-refresh>重试</button>'} ${back}</div>`;
}

export function values(form) {
  return Object.fromEntries([...new FormData(form)].map(([k, v]) => [k, k === "password" ? v : v.trim()]));
}

// Keep the original controls mounted on errors so edits survive a failed write.
export function handle(form, send, onError) {
  form.onsubmit = async (event) => {
    event.preventDefault();
    if (form.ariaBusy === "true") return;
    const alert = form.querySelector('[role="alert"]');
    const button = event.submitter || form.querySelector('[type="submit"]');
    const title = button.textContent;
    const data = values(form);
    alert.hidden = true;
    form.ariaBusy = "true";
    const controls = [...form.elements].filter((el) => !el.disabled);
    controls.forEach((el) => (el.disabled = true));
    button.textContent = "提交中…";
    try {
      const blank = controls.find((el) => el.required && !data[el.name]);
      if (blank) throw new Error("请填写所有必填项，内容不能全为空格");
      await send(data);
    } catch (error) {
      alert.hidden = false;
      alert.textContent = error.message;
      onError?.(error, alert);
    } finally {
      controls.forEach((el) => (el.disabled = false));
      button.textContent = title;
      form.ariaBusy = "false";
    }
  };
}
