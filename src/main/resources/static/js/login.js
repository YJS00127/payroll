const loginErrorMessage = document.getElementById("loginErrorMessage").value;

if(loginErrorMessage){
    alert(loginErrorMessage);
}

document.getElementById("loginForm")
    .addEventListener("submit", async event => {
        event.preventDefault();

        const data = new URLSearchParams(new FormData(event.target));

        const response = await csrfFetch(`/login`, {
            method: "POST",
            body: data
        });

        if(response.redirected){
            window.location.href = response.url;
        } else if (!response.ok) {
            throw new Error("로그인 요청에 실패했습니다");
        }
})