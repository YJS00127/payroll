let searchParams = new URLSearchParams();

async function loadUserData(page= searchParams.get("page") ?? 0, params = searchParams){
    searchParams = new URLSearchParams(params);
    searchParams.set("page", page);

    const response = await fetch(`/api/user`);
    const pageData = await response.json();

    renderTable(".user-list", pageData, [
        {name: "id", type: "checkbox", className: "user-checkbox"},
        {name: "userId"},
        {name: "userName"},
        {name: "role"},
        {name: "lastLoginAt"},
        {
            type: "button",
            buttons: [
                {label: "잠금 해제", onClick: user => unlockedUser(user)}
            ]
        }
    ])

    createPagination(nextPage, nextPage => loadUserData(nextPage));
}

async function addUser(){
    openModal({
        title: "사용자 계정 생성",
        fields: [
            {name: "userName", label: "사용자 이름"},
            {name: "userId", label: "아이디"},
            {name: "password", label: "비밀번호"},
            {name: "passwordConfirm", label: "비밀번호 확인"},
            {
                name: "role",
                label: "권한",
                type: "select",
                options: [
                    {values: "ADMIN", label: "관리자"},
                    {values: "ATTENDANCE_MANAGER", label: "근태 관리자"},
                    {values: "PAYROLL_MANAGER", label: "급여 관리자"}
                ]
            },
            // onSubmit:
        ],
    })
}