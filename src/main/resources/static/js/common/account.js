async function openAccount(){
    const response = await apiFetch(`/api/user/account`);
    const userData = await response.json();

    if(!response.ok){
        throw new Error(userData.message);
    }

    openModal({
        title: "내 계정 관리",
        fields: [
            {name: "userId", label: "사용자 계정", disabled: true},
            {name: "userName", label: "사용자 이름", disabled: true},
            {name: "role", label: "권한", disabled: true}
        ],
        values: userData,
        showSave: false,
        buttons: [
            {
                label: "사용자 이름 변경",
                onClick: () => editUserName(userData)
            },
            {
                label: "비밀번호 변경",
                onClick: () => editPassword()
            },
            {
                label: "로그아웃",
                onClick: () => logout()
            }]
    });
}

function editUserName(userData){
    openModal({
        title: "사용자 이름 변경",
        fields: [
            {name: "userName", label: "사용자 이름", required: true}
        ],
        values: {
            userName: userData.userName
        },
        showSave: false,
        buttons: [
            {label: "저장", type: "submit"},
            {
                label: "뒤로가기",
                onClick: () => openAccount(),
                newRow: true
            }
        ],
        onSubmit: async data => {
            await updateUserName(data);
        }
    });
}

async function updateUserName(data){
    if(!confirm("사용자명을 변경하시겠습니까?")) return;

    const response = await csrfFetch(`/api/user/account/name`, {
        method: "PUT",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(data)
    });
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        const error = new Error(result.message);
        error.errors = result.errors;

        throw error;
    }

    alert(result.message)
}

function editPassword(){
    openModal({
        title: "비밀번호 변경",
        fields: [
            {name: "currentPassword", label: "기존 비밀번호", type: "password", required: true},
            {name: "newPassword", label: "새 비밀번호", type: "password", newRow: true, required: true},
            {name: "newPasswordConfirm", label: "새 비밀번호 확인", type: "password", required: true},
        ],
        showSave: false,
        buttons: [
            {label: "저장", type: "submit"},
            {
                label: "뒤로가기",
                onClick: () => openAccount()
            }
        ],
        onSubmit: async data => {
            await updatePassword(data);
        }
    });
}

async function updatePassword(data){
    if(!confirm("비밀번호를 변경하시겠습니까?")) return;

    const response = await csrfFetch(`/api/user/account/password`, {
        method: "PUT",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(data)
    });
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        const error = new Error(result.message);
        error.errors = result.errors;

        throw error;
    }

    alert(result.message);
}

async function logout(){
    if(!confirm("로그아웃하시겠습니까?")) return;

    const response = await csrfFetch("/logout", {
        method: "POST",
    });

    if(!response.ok){
        throw new Error("로그아웃에 실패했습니다");
    }

    window.location.href = "/login";
}