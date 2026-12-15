const key = "t03.session";
let session = JSON.parse(sessionStorage.getItem(key) || "null");

export function setSession(value) {
  session = value && { token: value.token, expiresAt: value.expiresAt };
  if (session) sessionStorage.setItem(key, JSON.stringify(session));
  else sessionStorage.removeItem(key);
}
export function signedIn() {
  return !!session;
}

export function query(params) {
  return new URLSearchParams(Object.entries(params).filter(([, v]) => v != null && v !== "")).toString();
}

export async function api(path, method = "GET", body) {
  const current = session;
  const auth = !["auth/login", "auth/register"].includes(path);
  const headers = { Accept: "application/json" };
  if (body) headers["Content-Type"] = "application/json";
  if (auth) headers.Authorization = "Bearer " + current?.token;
  const expire = () => {
    if (current && current === session) {
      setSession(null);
      window.dispatchEvent(new Event("expired"));
    }
    throw Object.assign(new Error("请重新登录"), { status: 401 });
  };
  if (auth && (!current || Date.parse(current.expiresAt) <= Date.now())) expire();

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 15000);
  let response, payload;
  try {
    response = await fetch("/api/" + path, {
      method,
      headers,
      body: JSON.stringify(body),
      signal: controller.signal,
      cache: "no-store"
    });
    payload = await response.json();
  } catch {
    if (response?.status === 401 && auth) expire();
    throw Object.assign(
      new Error(controller.signal.aborted ? "请求超时" : "服务暂不可用，请检查网络或后端"),
      {
        status: response?.status
      }
    );
  } finally {
    clearTimeout(timer);
  }
  if (auth && response.status === 401) expire();
  if (!response.ok || payload.code !== "OK") {
    throw Object.assign(new Error(payload.message || "请求失败"), {
      code: payload.code,
      status: response.status
    });
  }
  return payload.data;
}

// Select controls need all candidates, including entries after the first 100.
export async function optionsFor(path, params = {}) {
  const items = [];
  for (let page = 1; ; page++) {
    const result = await api(path + "?" + query({ ...params, page, size: 100 }));
    items.push(...result.records);
    if (!result.records.length || items.length >= result.total) return items;
  }
}
