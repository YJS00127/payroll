async function setupBtn(){
    const data = {
        userName: document.getElementById("userName").value,
        userId: document.getElementById("userId").value,
        password: document.getElementById("password").value,
        passwordConfirm: document.getElementById("passwordConfirm").value
    }

    if(data.password !== data.passwordConfirm){
        throw new Error("비밀번호가 일치하지 않습니다");
    }

    await saveUser(data);
}

async function saveUser(data){
    const csrfResponse = await fetch(`/api/csrf`);

    if(!csrfResponse.ok){
        throw new Error("CSRF 토큰 조회에 실패했습니다");
    }

    const csrf = await csrfResponse.json();

    const response = await fetch(`/api/setup`, {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
            [csrf.headerName]: csrf.token
        },
        body: JSON.stringify(data)
    })
    const result = response.json();

    if(!response.ok){
        throw new Error(result.message);
    }

    alert(result.message);

    window.location.href = "/login";
}