let searchParams = new URLSearchParams();
// 사원 목록 조회
async function loadEmpData(page = searchParams.get("page") ?? 0, params = searchParams) {
    searchParams = new URLSearchParams(params);
    searchParams.set("page", page);

    const response = await apiFetch(`/api/emp?${searchParams.toString()}`);
    const pageData = await response.json();

    const isRetire = searchParams.get("empState") === "퇴직";
    const retirementHeader = document.getElementById("retirementHeader");
    retirementHeader.hidden = !isRetire;

    // 사원 목록 출력
    renderTable(".employee-list", pageData.content, [
        {name: "id", type: "checkbox", className: "emp-checkbox"},
        {name: "code", sortable: true},
        {name: "name"},
        {name: "deptName"},
        {name: "rank"},
        {name: "joiningDate", sortable: true},
        {name: "hourlyWage", sortable: true},
        {name: "retirementDate", sortable: true},
        {
            type: "button",
            roles: ["SUPER_ADMIN", "ADMIN"],
            buttons: [
                {
                    label: "수정",
                    className: "edit-btn",
                    onClick: emp => editEmp(emp)
                },
                {
                    label: isRetire ? "퇴직 취소" : "퇴직 처리",
                    className: "retirement-btn",
                    onClick: emp => isRetire ? cancelRetirement(emp) : retirementEmp(emp.id)
                }
            ]
        }
    ], searchParams, loadEmpData);

    // 퇴직일 컬럼 표시 여부
    document.querySelectorAll(".employee-list tr").forEach(tr => {
        tr.children[retirementHeader.cellIndex].hidden = !isRetire;
    });

    // 전체 사원 수 출력
    document.getElementById("totalCount").textContent =
        `총 ${pageData.totalElements}명`;

    // 페이지네이션 출력
    createPagination(pageData, nextPage => loadEmpData(nextPage));

    document.getElementById("selectAll").checked = false;
}

// 성별 옵션
const genderOptions = [
    {value: "남", label: "남"},
    {value: "여", label: "여"}
]

// 직급 옵션
const rankOptions = [
    {value: "부장", label: "부장"},
    {value: "차장", label: "차장"},
    {value: "과장", label: "과장"},
    {value: "대리", label: "대리"},
    {value: "사원", label: "사원"},
    {value: "인턴", label: "인턴"},
    {value: "알바", label: "알바"}
]

let deptOptions;

async function uploadEmpExcel(){
    openModal({
        title: "사원 엑셀 업로드",
        fields: [{
            name: "file",
            label: "엑셀 파일",
            type: "file",
            accept: ".xlsx"
        }],
        onSubmit: async data => {
            await uploadEmpExcelData(data.file);
            await loadEmpData();
        }
    })
}

async function uploadEmpExcelData(file){
    if(!file){
        throw new Error("선택된 파일이 없습니다")
    }

    const formData = new FormData();
    formData.append("file", file);

    const response = await csrfFetch(`/api/emp/excel`, {
        method: "POST",
        body: formData
    })
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message || "엑셀 등록 실패")
    }

    alert(result.message)
}

// 사원 등록 팝업
function addEmp() {
    openModal({
        title: "사원 등록",
        fields: [
            {name: "name", label: "이름", required: true},
            {
                name: "deptCode",
                label: "부서정보",
                type: "select",
                options: deptOptions,
                required: true
            },
            {
                name: "rank",
                label: "직급",
                type: "select",
                options: rankOptions,
                required: true
            },
            {name: "joiningDate", label: "입사일", type: "text", placeholder: "yyyy-MM-dd", dateFormat: true, newRow: true, required: true},
            {name: "birth", label: "생년월일", type: "text", placeholder: "yyyy-MM-dd",dateFormat: true, required: true},
            {
                name: "gender",
                label: "성별",
                type: "select",
                options: genderOptions,
                required: true
            },
            {
                name: "hourlyWage",
                label: "시급",
                type: "number",
                required: true
            },
            {
                name: "initialMonthlyIncome",
                label: "월평균 급여",
                type: "number",
                required: true
            },
            {
                name: "contractDailyWorkMinutes",
                label: "소정근로시간",
                type: "number",
                step: 0.5,
                required: true
            }
        ],
        onSubmit: async data => {
            await saveEmp(data);
            await loadEmpData();
        }
    });
}

// 사원 등록
async function saveEmp(data){
    const response = await csrfFetch("/api/emp", {
        method: "POST",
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

// 사원 수정 팝업
async function editEmp(emp) {
    const response = await apiFetch(`/api/emp/${emp.id}`);
    const empData = await response.json();

    openModal( {
        title: "사원 수정",
        fields: [
            {name: "name", label: "이름", required: true},
            {name: "code", label: "사원코드", disabled: true},
            {
                name: "deptCode",
                label: "부서정보",
                type: "select",
                options: deptOptions,
                required: true
            },
            {
                name: "rank",
                label: "직급",
                type: "select",
                options: rankOptions,
                required: true
            },
            {name: "joiningDate", label: "입사일", type: "text", placeholder: "yyyy-MM-dd", dateFormat: true, required: true},
            {name: "birth", label: "생년월일", type: "text", placeholder: "yyyy-MM-dd", dateFormat: true, required: true},
            {
                name: "gender",
                label: "성별",
                type: "select",
                options: genderOptions,
                required: true
            },
            {
                name: "contractDailyWorkHour",
                label: "소정근로시간",
                type: "number",
                step: 0.5,
                required: true
            },
            {
                name: "initialMonthlyIncome",
                label: "월평균 급여",
                type: "number",
                required: true
            },
            {
                name: "hourlyWage",
                label: "시급",
                type: "number",
                disabled: true
            },
        ],
        values: {
            ...empData,
            contractDailyWorkHour : empData.contractDailyWorkMinutes / 60
        },
        onSubmit: async data => {
            await updateEmp(emp.id, emp.name, data);
            await loadEmpData(searchParams.get("page") ?? 0, searchParams);
        }
    })
}

// 사원 정보 수정
async function updateEmp(id, name, data){
    if(!confirm(`'${name}'의 정보를 수정하시겠습니까?`)) return;

    const response = await csrfFetch(`/api/emp/${id}`, {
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

// 사원 퇴사 처리
function retirementEmp(id){
    openModal({
        title: "퇴사 처리",
        fields: [
            {name: "retirementDate",label: "퇴사 날짜", type: "date"}
        ],
        onSubmit: async data => {
            await updateRetirementDate(id, data.retirementDate);
            await loadEmpData(searchParams);
        }
    })
}

async function updateRetirementDate(id, retirementDate){
    if(!confirm("해당 사원을 퇴사 처리하시겠습니까?")) return;

    const response = await csrfFetch(`/api/emp/retirement/${id}`, {
        method: "PUT",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(retirementDate)
    });
    const result = await response.json();

    if(!response.ok || result.result === "fail") {
        throw new Error(result.message);
    }

    alert(result.message);
}

// 사원 퇴사 취소
async function cancelRetirement(emp){
    if(!confirm(`'${emp.name}' 사원의 퇴사를 취소하시겠습니까?`)) return;

    const response = await csrfFetch(`/api/emp/cancel-retirement/${emp.id}`, {
        method: "PUT"
    });
    const result = await response.json();

    if(!response.ok){
        throw new Error(result.message);
    }

    alert(result.message);
    await loadEmpData(searchParams);
}

// 사원 다건 삭제
async function delSelectedEmp(){
    const ids = [...document.querySelectorAll(".emp-checkbox:checked")]
        .map(checkbox => Number(checkbox.value));

    if(ids.length !== 0) {
        if (!confirm("선택된 사원을 삭제하시겠습니까?")) return;
    } else{
        throw new Error("삭제할 사원을 선택해주세요");
    }

    const response = await csrfFetch(`api/emp`, {
        method: "DELETE",
        headers: {"Content-Type" : "application/json"},
        body: JSON.stringify(ids)
    });
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message || "부서 삭제 실패");
    }

    alert(result.message);
    await loadEmpData(searchParams);
}

// 최초 페이지 로딩
document.addEventListener("DOMContentLoaded", async () => {
    const response = await apiFetch("/api/dept");
    const deptData = await response.json();

    deptOptions = deptData.content.map(dept => ({
        value: dept.code,
        label: `${dept.name} (${dept.code})`
    }));

    // 전체 선택 시 모든 행 선택, 해제
    document.getElementById("selectAll").addEventListener("change", function () {
        const checkboxes = document.querySelectorAll(".emp-checkbox");

        checkboxes.forEach(checkboxes => {
            checkboxes.checked = this.checked;
        })
    })

    // 모든 행 선택 시 전체 선택 활성화, 하나라도 해제 시 전체 선택 취소
    document.querySelector(".employee-list").addEventListener("change", () => {
        const checkboxes = document.querySelectorAll(".emp-checkbox");
        const selectAll = document.getElementById("selectAll");

        selectAll.checked = checkboxes.length > 0 &&
            [...checkboxes].every(checkbox => checkbox.checked);
    })

    createSearchBox([
        {name: "keyword", placeholder: "사원명 또는 사원코드 검색"},
        {
            name: "deptCode",
            type: "select",
            placeholder: "부서 전체",
            options: deptOptions
        },
        {
            name: "rank",
            type: "select",
            placeholder: "직급 전체",
            options: rankOptions
        },
        {
            name: "empState",
            type: "select",
            placeholder: "재직",
            options: [
                {value: "퇴직", label: "퇴직"}
            ]
        }
    ], params => {
        loadEmpData(0, params)
    })

    await loadEmpData();
})
