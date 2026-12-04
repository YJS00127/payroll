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
    const response = await csrfFetch(`/api/setup`, {
        method: "POST",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(data)
    })
    const result = response.json();

    if(!response.ok){
        throw new Error(result.message);
    }

    alert(result.message);

    window.location.href = "/login";
}