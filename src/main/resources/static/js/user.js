let searchUserParams = new URLSearchParams();
let searchUserHistoryParams = new URLSearchParams();
let searchLoginHistoryParams = new URLSearchParams();

const roleOptions = [
    {value: "ADMIN", label: "관리자"},
    {value: "ATTENDANCE_MANAGER", label: "근무 관리자"},
    {value: "PAYROLL_MANAGER", label: "급여 관리자"},
    {value: "USER", label: "일반 사용자"}
]

const changeTypeOptions = [
    {value: "사용자명 변경", label: "사용자명 변경"},
    {value: "비밀번호 변경", label: "비밀번호 변경"},
    {value: "비밀번호 초기화", label: "비밀번호 초기화"},
    {value: "사용자 계정 생성", label: "사용자 계정 생성"},
    {value: "사용자 계정 삭제", label: "사용자 계정 삭제"}
]

async function loadUserData(page= searchUserParams.get("page") ?? 0, params = searchUserParams){
    searchUserParams = new URLSearchParams(params);
    searchUserParams.set("page", page);

    const response = await apiFetch(`/api/user?${searchUserParams.toString()}`);
    const pageData = await response.json();

    const userData = pageData.content.map(user => ({
        ...user,
        lastLoginAt: user.lastLoginAt ?
            `${user.lastLoginAt.slice(0,10)} | ${user.lastLoginAt.slice(11,16)}` : "-",
        isLocked: user.permanentLock ? "영구 잠금" : user.lockedUntil ? "일시 잠금" : "-"
    }))

    renderTable(".user-info-list", userData, [
        {name: "id", type: "checkbox", className: "user-checkbox"},
        {name: "role"},
        {name: "userId"},
        {name: "userName"},
        {name: "lastLoginAt"},
        {name: "isLocked"},
        {
            type: "button",
            buttons: [
                {
                    label: "비밀번호 초기화",
                    className: "pw-reset-btn",
                    onClick: user => resetUserPw(user)
                },
                {
                    label: "삭제",
                    className: "delete-btn",
                    onClick: user => deleteUser(user)
                }
            ]
        }
    ])

    createPagination(pageData, nextPage => loadUserData(nextPage), "userInfoPagination");

    document.getElementById("selectAll").checked = false;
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
            await saveUser({
                ...data,
                role: data.role === "" ? null : data.role
            });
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

    if(!response.ok || result.result === "fail"){
        const error = new Error(result.message);
        error.errors = result.errors;

        throw error;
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
    if(!confirm(`'${user.userId}'계정을 삭제하시겠습니까?`)) return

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
        if(!confirm(`${ids.length}개의 계정을 삭제하시겠습니까?`)) return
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

async function loadUserHistoryData(page= searchUserHistoryParams.get("page") ?? 0, params = searchUserHistoryParams){
    searchUserHistoryParams = new URLSearchParams(params);
    searchUserHistoryParams.set("page", page);

    const response = await apiFetch(`/api/user/history?${searchUserHistoryParams.toString()}`);
    const pageData = await response.json();

    const userHistoryData = pageData.content.map(userHistory => ({
        ...userHistory,
        previousValue: userHistory.previousValue ? `${userHistory.previousValue}` : "-",
        newValue: userHistory.newValue ? `${userHistory.newValue}` : "-",
        modifiedAt: `${userHistory.modifiedAt.slice(0,10)} | ${userHistory.modifiedAt.slice(11,16)}`
    }))

    renderTable(".user-history-list", userHistoryData, [
        {name: "userId", label: "변경된 사용자"},
        {name: "modifiedBy", label: "수정자"},
        {name: "changeType", label: "수정 종류"},
        {name: "previousValue", label: "수정 전 값"},
        {name: "newValue", label: "수정 후 값"},
        {name: "modifiedAt", label: "수정일", sortable: true}
    ], searchUserHistoryParams, loadUserHistoryData);

    createPagination(pageData, nextPage => loadUserHistoryData(nextPage), "userHistoryPagination");
}

async function loadLoginHistoryData(page=searchLoginHistoryParams.get("page") ?? 0, params = searchLoginHistoryParams){
    searchLoginHistoryParams = new URLSearchParams(params);
    searchLoginHistoryParams.set("page", page);

    const response = await apiFetch(`/api/user/login-history?${searchLoginHistoryParams.toString()}`)
    const pageData = await response.json();

    const loginHistoryData = pageData.content.map(loginHistory => ({
        ...loginHistory,
        userId: loginHistory.userId ? `${loginHistory.userId}` : "-",
        failReason: loginHistory.failReason ? `${loginHistory.failReason}` : "-",
        createdAt: `${loginHistory.createdAt.slice(0,10)} | ${loginHistory.createdAt.slice(11,16)}`
    }))

    renderTable(".login-history-list", loginHistoryData, [
        {name: "userId", label: "사용자 ID"},
        {name: "loginResult", label: "로그인 결과"},
        {name: "failReason", label: "실패 사유"},
        {name: "createdAt", label: "로그인 시도 시각", sortable: true}
    ], searchLoginHistoryParams, loadLoginHistoryData);

    createPagination(pageData, nextPage => loadLoginHistoryData(nextPage), "loginHistoryPagination");
}

document.addEventListener("DOMContentLoaded", () => {
    createTabs();

    document.getElementById("selectAll").addEventListener("change", function() {
        const checkboxes = document.querySelectorAll(".user-checkbox");

        checkboxes.forEach(checkbox => {
            checkbox.checked = this.checked;
        });
    })

    document.querySelector(".user-info-list").addEventListener("change", () => {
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
    ], params => loadUserData(0, params), "userInfoSearchBox")
    loadUserData();

    createSearchBox([
        {name: "userId", placeholder: "사용자 아이디로 검색"},
        {name: "modifiedBy", placeholder: "수정자로 검색"},
        {
            name: "changeType",
            type: "select",
            placeholder: "변경점 전체",
            options: changeTypeOptions
        }
    ], params => loadUserHistoryData(0, params), "userHistorySearchBox")
    loadUserHistoryData();

    createSearchBox([
        {name: "userId", placeholder: "사용자 아이디로 검색"},
        {
            name: "loginResult",
            type: "select",
            placeholder: "로그인 결과 전체",
            options: [
                {value: "SUCCESS", label: "SUCCESS"},
                {value: "FAILURE", label: "FAILURE"}
            ]
        },
        {name: "createdAt", type: "date", placeholder: "로그인 날짜"}
    ], params => loadLoginHistoryData(0, params), "loginHistorySearchBox")
    loadLoginHistoryData();

})

