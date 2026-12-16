let searchHourlyWageParams = new URLSearchParams()
let searchSalaryHistoryParams = new URLSearchParams()

const rankOptions = [
    {value: "부장", label: "부장"},
    {value: "차장", label: "차장"},
    {value: "과장", label: "과장"},
    {value: "대리", label: "대리"},
    {value: "사원", label: "사원"},
    {value: "인턴", label: "인턴"},
    {value: "알바", label: "알바"}
]

// 시급 변경 탭
async function loadHourlyWageData(page=searchHourlyWageParams.get("page") ?? 0, params = searchHourlyWageParams){
    searchHourlyWageParams = new URLSearchParams(params);
    searchHourlyWageParams.set("page", page);

    const response = await fetch(`/api/emp?${searchHourlyWageParams.toString()}`);
    const pageData = await response.json();

    const empData = pageData.content.map(data => ({
       ...data,
       hourlyWage: `${data.hourlyWage.toLocaleString("ko-KR")}원`
    }))

    renderTable(".salary-edit-list", empData, [
        {name: "id", type: "checkbox", className: "hourly-wage-checkbox"},
        {name: "code", label: "사원코드"},
        {name: "name", label: "사원명"},
        {name: "rank", label: "직급"},
        {name: "joiningDate", label: "입사일", sortable: true},
        {name: "hourlyWage", label: "시급", sortable: true},
        {
            type: "button",
            buttons: [{
                label: "수정",
                className: "edit-btn",
                onClick: hourlyWage => editHourlyWage(hourlyWage)
            }]
        }
    ], searchHourlyWageParams, loadHourlyWageData);

    document.getElementById("totalEmpCount").textContent =
        `총 ${pageData.totalElements}명`

    createPagination(pageData, nextPage => loadHourlyWageData(nextPage), "salaryEditPagination");

    document.getElementById("selectAll").checked = false;
}

function uploadSalaryExcel(){
    openModal({
        title: "급여 변경 엑셀 업로드",
        fields: [{
            name: "file",
            label: "엑셀파일",
            type: "file",
            accept: ".xlsx"
        }],
        onSubmit: async data => {
            await uploadSalaryHistoryExcelData(data.file);
            await loadSalaryData();
        }
    })
}

async function uploadSalaryHistoryExcelData(file){
    if(!file){
        throw new Error("선택된 파일이 없습니다")
    }

    const formData = new FormData();

    formData.append("file", file);

    const response = await csrfFetch(`/api/salary/excel`, {
        method: "POST",
        body: formData
    })
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message || "엑셀 등록 실패")
    }

    alert(result.message);
}

async function editHourlyWage(hourlyWage){
    const response = await fetch(`/api/emp/${hourlyWage.id}`);
    const hourlyWageData = await response.json();

    openModal({
        title: "급여 변경",
        fields: [
            {name: "empInfo", label: "사원정보", disabled: true},
            {name: "previousHourlyWage", label: "변경 전 시급", disabled: true, newRow: true},
            {name: "newHourlyWage", label: "변경 후 시급", type: "number", required: true},
            {name: "effectiveDate", label: "변경일", type: "text", dateFormat: true, required: true},
            {name: "reason", label: "변경 사유", required: true}
        ], values: {
            ...hourlyWageData,
            previousHourlyWage: hourlyWageData.hourlyWage,
            empInfo: `${hourlyWageData.name} (${hourlyWageData.code})`
        }, onSubmit: async data => {
            await addSalaryHistory(hourlyWageData.name, {
                ...data,
                empId: hourlyWage.id,
                previousHourlyWage: hourlyWageData.hourlyWage
            });
            await loadHourlyWageData(searchHourlyWageParams);
        }
    })
}

async function addSalaryHistory(name, data){
    if(!confirm(`'${name}'의 시급을 변경하시겠습니까?`)) return;

    const response = await csrfFetch(`/api/salary`, {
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

function editSelectedHourlyWage(){
    const ids = [...document.querySelectorAll(".hourly-wage-checkbox:checked")]
        .map(checkbox => Number(checkbox.value));

    if(ids.length === 0){
        throw new Error("선택된 사원이 없습니다")
    }

    openModal({
        title: "시급 변경",
        fields: [
            {name: "hourlyWage", label: "변경 될 시급", type: "number", required: true},
            {name: "effectiveDate", label: "변경일", type: "text", dateFormat: true, required: true},
            {name: "reason", label: "변경 사유", required: true}
        ], onSubmit: async data => {
            await addSalaryHistories(data, ids)
            await loadHourlyWageData(searchHourlyWageParams);
        }
    })
}

async function addSalaryHistories(data, ids){

    if(!confirm(`${ids.length}명의 시급을 변경하시겠습니까?`)) return;

    const dtoData = {
        ...data,
        "ids": ids
    }

    const response = await csrfFetch(`/api/salary/selected`, {
        method: "POST",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(dtoData)
    });
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        const error = new Error(result.message);
        error.errors = result.errors;

        throw error;
    }

    alert(result.message);
}


// 변경 이력 탭
async function loadSalaryData(page=searchSalaryHistoryParams.get("page") ?? 0, params = searchSalaryHistoryParams){
    searchSalaryHistoryParams = new URLSearchParams(params);
    searchSalaryHistoryParams.set("page", page);

    const response = await fetch(`/api/salary?${searchSalaryHistoryParams.toString()}`);
    const pageData = await response.json();

    const salaryData = pageData.content.map(data => ({
        ...data,
        previousHourlyWage: `${data.previousHourlyWage.toLocaleString("ko-KR")}원`,
        newHourlyWage: `${data.newHourlyWage.toLocaleString("ko-KR")}원`
    }))

    renderTable(".salary-history-list", salaryData, [
        {name: "empCode", label: "사원코드"},
        {name: "empName", label: "사원명"},
        {name: "effectiveDate", label: "변경일", sortable: true},
        {name: "previousHourlyWage", label: "변경 전 시급", sortable: true},
        {name: "newHourlyWage", label: "변경 후 시급", sortable: true},
        {name: "reason", label: "변경 사유"},
    ], searchSalaryHistoryParams, loadSalaryData);

    document.getElementById("totalSalaryCount").textContent =
        `총 ${pageData.totalElements}건`;

    createPagination(pageData, nextPage => loadSalaryData(nextPage), "salaryHistoryPagination");
}

document.addEventListener("DOMContentLoaded", () => {
    createTabs();

    document.getElementById("selectAll").addEventListener("change", function() {
        const checkboxes = document.querySelectorAll(".hourly-wage-checkbox");

        checkboxes.forEach(checkbox => {
            checkbox.checked = this.checked;
        });
    })

    document.querySelector(".salary-edit-list").addEventListener("change", () => {
        const checkboxes = document.querySelectorAll(".hourly-wage-checkbox");
        const selectAll = document.getElementById("selectAll");

        selectAll.checked = checkboxes.length > 0 &&
            [...checkboxes].every(checkbox => checkbox.checked);
    });

    createSearchBox([
        {name: "keyword", placeholder: "사원명 또는 사원코드로 검색"},
        {name: "hourlyWage", placeholder: "시급"},
        {
            name: "empRank",
            type: "select",
            placeholder: "직급 전체",
            options: rankOptions
        }
    ], params => loadHourlyWageData(0, params), "salaryEditSearchBox");
    loadHourlyWageData();

    createSearchBox([
        {name: "keyword", placeholder: "사원명 또는 사원코드로 검색"},
        {name: "year", placeholder: "연도"},
        {name: "month", placeholder: "월"}
    ], params => loadSalaryData(0, params), "salaryHistorySearchBox");
    loadSalaryData();

    document.querySelectorAll(".tab-button").forEach(button => {
        button.addEventListener("click", () => {
            if (button.dataset.tab === "salary-edit") {
                loadHourlyWageData();
            } else {
                loadSalaryData();
            }
        });
    });
})