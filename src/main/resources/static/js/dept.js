let searchParams = new URLSearchParams();

// 부서 목록 조회
async function loadDeptData(page = searchParams.get("page") ?? 0, params = searchParams) {
    searchParams = new URLSearchParams(params);
    searchParams.set("page", page);

    const response = await apiFetch(`/api/dept?${searchParams.toString()}`)
    const pageData = await response.json();

    renderTable(".dept-list", pageData.content, [
        {name: "id", type: "checkbox", className: "dept-checkbox"},
        {name: "name", label: "부서명"},
        {name: "code", label: "부서코드", sortable: true},
        {name: "createdDeptDate", label: "부서 생성일", sortable: true},
        {
            type: "button",
            buttons: [
                {
                    label: "수정",
                    className: "edit-btn",
                    onClick: dept => editDept(dept)
                },
                {
                    label: "삭제",
                    className: "delete-btn",
                    onClick: dept => delDept(dept.id)
                }
            ]
        }
        ], searchParams, loadDeptData);

    document.getElementById("totalCount").innerHTML =
        `총 ${pageData.totalElements}개`;

    createPagination(pageData, nextPage => loadDeptData(nextPage));

    document.getElementById("selectAll").checked = false;
}

function addDept() {
    openModal({
        title: "부서 등록",
        fields: [
            {name: "name", label: "부서명", required: true},
            {
                name: "createdDeptDate",
                label: "부서 생성일",
                type: "text",
                placeholder: "yyyy-MM-dd",
                dateFormat: true,
                required: true
            }
        ],
        onSubmit: async data => {
            await saveDept(data);
            await loadDeptData();
        }
    })
}

async function saveDept(data){
    const response = await csrfFetch(`/api/dept`, {
        method: "POST",
        headers: {"Content-Type" : "application/json"},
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

// 부서 정보 수정
async function editDept(dept){
    const response = await apiFetch(`/api/dept/${dept.id}`);
    const deptData = await response.json();

    openModal({
        title: "부서 수정",
        fields: [
            {name: "name", label: "부서명", required: true},
            {
                name: "createdDeptDate",
                label: "부서생성일",
                type: "type",
                placeholder: "yyyy-MM-dd",
                dateFormat: true,
                required: true
            }
        ],
        values: deptData,
        onSubmit: async data => {
            await updateDept(dept.id, dept.name, data);
            await loadDeptData();
        }
    })
}

async function updateDept(id, name, data){
    if(!confirm(`'${name}'의 정보를 수정하시겠습니까?`)) return;

    const response = await csrfFetch(`/api/dept/${id}`, {
        method: "PUT",
        headers: {"Content-Type" : "application/json"},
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

// 부서 단건 삭제
async function delDept(id){
    if(!confirm("해당 부서를 삭제하시겠습니까?")) return;

    const response = await csrfFetch(`/api/dept/${id}`, {
        method: "DELETE"
    })

    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message || "부서 삭제 실패");
    }

    alert(result.message);
    await loadDeptData();
}

// 부서 다건 삭제
async function delSelectedDept(){
    const ids = [...document.querySelectorAll(".dept-checkbox:checked")]
        .map(checkbox => Number(checkbox.value));

    if(ids.length !== 0) {
        if (!confirm("선택된 부서를 삭제하시겠습니까?")) return;
    } else{
        alert("삭제할 부서를 선택해주세요");
        return;
    }

    const response = await csrfFetch(`/api/dept`, {
        method: "DELETE",
        headers: {"Content-Type" : "application/json"},
        body: JSON.stringify(ids)
    });
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message || "부서 삭제 실패");
    }

    alert(result.message);
    await loadDeptData();
}

document.addEventListener("DOMContentLoaded", async () => {
    document.getElementById("selectAll").addEventListener("change", function () {
        const checkboxes = document.querySelectorAll(".dept-checkbox");

        checkboxes.forEach(checkboxes => {
            checkboxes.checked = this.checked;
        });
    });

    document.querySelector(".dept-list").addEventListener("change", () => {
        const checkboxes = document.querySelectorAll(".dept-checkbox");
        const selectAll = document.getElementById("selectAll");

        selectAll.checked = checkboxes.length > 0 &&
            [...checkboxes].every(checkbox => checkbox.checked);
    })

    createSearchBox([
        {name: "keyword", placeholder: "부서명 또는 부서코드 검색"}
    ], params => {
        loadDeptData(params);
    })

    await loadDeptData();
});