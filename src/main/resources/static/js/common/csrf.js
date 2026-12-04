async function csrfFetch(url, options = {}){
    const csrfResponse = await fetch("/api/csrf");

    if(!csrfResponse.ok){
        throw new Error("CSRF 토큰 조회에 실패했습니다.");
    }

    const csrf = await csrfResponse.json();

    const headers = new Headers(options.headers);

    headers.set(csrf.headerName, csrf.token);

    return fetch(url, {
        ...options,
        headers
    });
}