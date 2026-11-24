const button = document.querySelector("#check-health");
const statusLabel = document.querySelector("#health-status");

async function checkHealth() {
    button.disabled = true;
    statusLabel.textContent = "正在检查后端连接…";

    try {
        const response = await fetch("/api/health", { signal: AbortSignal.timeout(5000) });
        if (!response.ok) {
            throw new Error("Health request failed");
        }

        const result = await response.json();
        statusLabel.textContent = result.data?.status === "UP"
            ? "后端运行正常"
            : "后端返回了未知状态";
    } catch {
        statusLabel.textContent = "无法连接后端，请确认服务已启动";
    } finally {
        button.disabled = false;
    }
}

button.addEventListener("click", checkHealth);
