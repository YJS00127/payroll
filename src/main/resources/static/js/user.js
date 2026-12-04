let searchParams = new URLSearchParams();

const roleOptions = [
    {value: "ADMIN", label: "관리자"},
    {value: "ATTENDANCE_MANAGER", label: "근무 관리자"},
    {value: "PAYROLL_MANAGER", label: "급여 관리자"},
    {value: "USER", label: "일반 사용자"}
]

async function loadUserData(page= searchParams.get("page") ?? 0, params = searchParams){
    searchParams = new URLSearchParams(params);
    searchParams.set("page", page);

    const response = await fetch(`/api/user?${searchParams.toString()}`);
    const pageData = await response.json();

    const userData = pageData.content.map(user => ({
        ...user,
        lastLoginAt: user.lastLoginAt ?
            `${user.lastLoginAt.slice(0,10)} | ${user.lastLoginAt.slice(11,16)}` : "-",
        isLocked: user.locked ? "잠금" : "-"
    }))

    renderTable(".user-list", userData, [
        {name: "id", type: "checkbox", className: "user-checkbox"},
        {name: "role"},
        {name: "userId"},
        {name: "userName"},
        {name: "lastLoginAt"},
        {name: "isLocked"},
        {
            type: "button",
            buttons: [
                {label: "비밀번호 초기화", onClick: user => resetUserPw(user)},
                {label: "삭제", onClick: user => deleteUser(user)}
            ]
        }
    ])

    createPagination(pageData, nextPage => loadUserData(nextPage));
}

async function addUser(){
    openModal({
        title: "사용자 계정 생성",
        fields: [
            {name: "userName", label: "사용자 이름"},
            {name: "userId", label: "아이디"},
            {name: "password", label: "비밀번호", type: "password"},
            {name: "passwordConfirm", label: "비밀번호 확인", type: "password"},
            {
                name: "role",
                label: "권한",
                type: "select",
                options: roleOptions
            }
        ],
        onSubmit: async data => {
            await saveUser(data);
            await loadUserData();
        }
    })
}

async function saveUser(data){
    const response = await csrfFetch(`/api/user`, {
        method: "POST",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(data)
    })
    const result = await response.json();

    if(!response.ok){
        throw new Error(result.message);
    }

    alert(result.message);
}

async function resetUserPw(user){
    if(!confirm(`${user.userId}의 비밀번호를 초기화하시겠습니까?`)) return;

    const response = await csrfFetch(`/api/user/resetPw/${user.id}`, {
        method: "PUT"
    });
    const result = await response.json();

    if(!response.ok){
        throw new Error(result.message);
    }

    alert(result.message);
}

async function deleteUser(user){
    if(!confirm(`'${user.userId}'를 삭제하시겠습니까?`)) return

    const response = await csrfFetch(`/api/user/${user.id}`, {
        method: "DELETE"
    })
    const result = await response.json();

    if(!response.ok){
        throw new Error(result.message);
    }

    alert(result.message);
    await loadUserData();
}

async function deleteSelectedUser(){
    const ids = [...document.querySelectorAll(".user-checkbox:checked")]
        .map(checkbox => Number(checkbox.value));

    if(ids.length === 0){
        throw new Error("삭제할 사용자를 선택하세요")
    } else{
        if(!confirm("선택된 사용자를 삭제하시겠습니까?")) return
    }

    const response = await csrfFetch(`/api/user`, {
        method: "DELETE",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(ids)
    });
    const result = await response.json();

    if(!response.ok){
        throw new Error(result.message);
    }

    alert(result.message);
    await loadUserData();
}

async function unlockSelectedUser(){
    const ids = [...document.querySelectorAll(".user-checkbox:checked")]
        .map(checkbox => Number(checkbox.value));

    if(ids.length === 0){
        throw new Error("선택된 사용자가 없습니다")
    } else{
        if(!confirm(`${ids.length}명의 잠금을 해제하시겠습니까?`)) return;
    }

    const response = await csrfFetch(`/api/user/unlock`, {
        method: "PUT",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(ids)
    })
    const result = await response.json();

    if(!response.ok){
        throw new Error(result.message);
    }

    alert(result.message);
    await loadUserData();
}

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById("selectAll").addEventListener("change", function() {
        const checkboxes = document.querySelectorAll(".user-checkbox");

        checkboxes.forEach(checkbox => {
            checkbox.checked = this.checked;
        });
    })

    document.querySelector(".user-list").addEventListener("change", () => {
        const checkboxes = document.querySelectorAll(".user-checkbox");
        const selectAll = document.getElementById("selectAll");

        selectAll.checked = checkboxes.length > 0 &&
            [...checkboxes].every(checkbox => checkbox.checked);
    });

    createSearchBox([
        {name: "keyword", placeholder: "사용자명, 아이디로 검색"},
        {
            name: "role",
            type: "select",
            placeholder: "권한 전체",
            options: roleOptions
        }
    ], params => {
        loadUserData(0, params);
        console.log(params.toString())
    });

    loadUserData();
})

