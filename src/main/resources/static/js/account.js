async function openAccount(){
    const response = await fetch(`/api/user/account`);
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
            }
        ],
        onSubmit: async () => {
            await logout();
        }
    });
}

function editUserName(userData){
    openModal({
        title: "사용자 이름 변경",
        fields: [
            {name: "userName", label: "사용자 이름"}
        ],
        values: {
            userName: userData.userName
        },
        showSave: false,
        buttons: [
            {
                label: "뒤로가기",
                onClick: () => openAccount(),
                newRow: true
            },
            {label: "저장", type: "submit"}
        ],
        onSubmit: async data => {
            await updateUserName(data);
        }
    });
}

async function updateUserName(data){
    const response = await csrfFetch(`/api/user/account/name`, {
        method: "PUT",
        headers: {"Context-Type": "application/json"},
        body: JSON.stringify(data)
    });
    const result = await response.json();

    if(!response.ok){
        throw new Error(result.message)
    }

    alert(result.message)
}

function editPassword(){
    openModal({
        title: "비밀번호 변경",
        fields: [
            {name: "currentPassword", label: "기존 비밀번호", type: "password"},
            {name: "newPassword", label: "새 비밀번호", type: "password", newRow: true},
            {name: "newPasswordConfirm", label: "새 비밀번호 확인", type: "password"},
        ],
        showSave: false,
        buttons: [
            {
                label: "뒤로가기",
                onClick: () => openAccount()
            },
            {label: "저장", type: "submit"}
        ],
        onSubmit: async data => {
            await updatePassword(data);
        }
    });
}

async function updatePassword(data){
    const response = await csrfFetch(`/api/user/account/password`, {
        method: "PUT",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(data)
    });
    const result = await response.json();

    if(!response.ok){
        throw new Error(result.message);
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