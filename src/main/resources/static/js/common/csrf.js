let sessionRedirecting = false;

// 공통 API 요청
async function apiFetch(url, options = {}) {

    const response = await fetch(url, options);

    if (response.status === 401) {

        if (!sessionRedirecting) {

            sessionRedirecting = true;

            alert("로그인 세션이 만료되었습니다. 다시 로그인해 주세요.");

            window.location.replace("/login");
        }

        const error = new Error("로그인 세션이 만료되었습니다");

        error.name = "SessionExpiredError";

        throw error;
    }

    return response;
}

async function csrfFetch(url, options = {}) {

    const csrfResponse = await apiFetch("/api/csrf");

    if (!csrfResponse.ok) {
        throw new Error("CSRF 토큰 조회에 실패했습니다");
    }

    const csrf = await csrfResponse.json();

    const headers = new Headers(options.headers);

    headers.set(csrf.headerName, csrf.token);

    return apiFetch(url, {
        ...options,
        headers
    });
}

// 버튼 중복 요청 방지 및 로딩 상태 표시
async function withPendingButton(button, action, loadingText = "처리 중...") {

    if (button.disabled) {
        return;
    }

    const originalText = button.textContent;

    button.disabled = true;
    button.textContent = loadingText;

    try {

        return await action();

    } finally {

        button.disabled = false;
        button.textContent = originalText;
    }
}