const loginErrorMessage = document.getElementById("loginErrorMessage").value;

if(loginErrorMessage){
    alert(loginErrorMessage);
}

document.getElementById("loginForm")
    .addEventListener("submit", async event => {
        event.preventDefault();

        const csrfResponse = await fetch(`/api/csrf`);

        if(!csrfResponse.ok){
            throw new Error("CSRF 토큰 조회에 실패했습니다")
        }

        const csrf = await csrfResponse.json();

        const data = new URLSearchParams(new FormData(event.target));

        const response = await fetch(`/login`, {
            method: "POST",
            headers: {
                [csrf.headerName]: csrf.token
            },
            body: data
        });

        if(response.redirected){
            window.location.href = response.url;
        } else if (!response.ok) {
            throw new Error("로그인 요청에 실패했습니다");
        }
})