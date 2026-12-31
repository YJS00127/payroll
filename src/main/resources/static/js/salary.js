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
async function loadHourlyWageData(page = searchHourlyWageParams.get("page") ?? 0, params = searchHourlyWageParams) {
    searchHourlyWageParams = new URLSearchParams(params);
    searchHourlyWageParams.set("page", page);

    const response = await apiFetch(`/api/emp?${searchHourlyWageParams.toString()}`);
    const pageData = await response.json();

    const empData = pageData.content.map(data => ({
        ...data,
        empInfo: `${data.name} (${data.code})`,
        hourlyWage: `${data.hourlyWage.toLocaleString("ko-KR")}원`,
        contractDailyWorkHour: `${data.contractDailyWorkMinutes / 60}시간`
    }))

    renderTable(".salary-edit-list", empData, [
        {name: "id", type: "checkbox", className: "hourly-wage-checkbox"},
        {name: "empInfo", label: "사원정보"},
        {name: "rank", label: "직급"},
        {name: "joiningDate", label: "입사일", sortable: true},
        {name: "hourlyWage", label: "시급", sortable: true},
        {name: "contractDailyWorkHour", label: "소정근로시간", sortable: true},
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

function uploadSalaryExcel() {
    openModal({
        title: "근로조건 변경 엑셀 업로드",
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

async function uploadSalaryHistoryExcelData(file) {
    if (!file) {
        throw new Error("선택된 파일이 없습니다")
    }

    const formData = new FormData();

    formData.append("file", file);

    const response = await csrfFetch(`/api/salary/excel`, {
        method: "POST",
        body: formData
    })
    const result = await response.json();

    if (!response.ok || result.result === "fail") {
        throw new Error(result.message || "엑셀 등록 실패")
    }

    alert(result.message);
}

function createSalaryChangeTabs(onChange) {
    const previousValue = document.querySelector('[name="previousValue"]');
    const newValue = document.querySelector('[name="newValue"]');

    const tabs = document.createElement("div");
    tabs.className = "tabs";
    tabs.style.gridColumn = "1 / -1";

    ["시급", "소정근로시간"].forEach(changeType => {
        const button = document.createElement("button");

        button.type = "button";
        button.textContent = `${changeType} 변경`;

        if (changeType === "시급") {
            button.classList.add("active");
        }

        button.addEventListener("click", () => {
            tabs.querySelectorAll("button").forEach(btn => {
                btn.classList.remove("active");
            });

            button.classList.add("active");

            if (previousValue) {
                previousValue.closest(".modal-field")
                    .querySelector("label").textContent =
                    `변경 전 ${changeType}`;
            }

            newValue.closest(".modal-field")
                .querySelector("label").textContent =
                `변경 후 ${changeType}`;

            newValue.step = changeType === "시급" ? "1" : "any";
            newValue.value = "";

            onChange(changeType);
        });

        tabs.appendChild(button);
    });
    const firstField = previousValue || newValue;

    firstField.closest(".modal-field")
        .insertAdjacentElement("beforebegin", tabs);
}

async function editHourlyWage(emp) {
    const response = await apiFetch(`/api/emp/${emp.id}`);
    const empData = await response.json();

    let changeType = "시급";

    openModal({
        title: "근로조건 변경",
        fields: [
            {name: "empInfo", label: "사원정보", disabled: true},
            {name: "previousValue", label: "변경 전 시급", disabled: true, newRow: true},
            {name: "newValue", label: "변경 후 시급", type: "number", required: true},
            {
                name: "effectiveDate",
                label: "변경 적용일",
                type: "text",
                placeholder: "yyyy-MM-dd",
                dateFormat: true,
                required: true
            },
            {name: "reason", label: "변경 사유", required: true}
        ], values: {
            ...empData,
            empInfo: `${empData.name} (${empData.code})`,
            previousValue: empData.hourlyWage
        }, onSubmit: async data => {
            await addSalaryHistory(empData.name, {
                ...data,
                empId: emp.id,
                changeType: changeType,
                newValue: data.newValue
            });
            await loadHourlyWageData();
            await loadSalaryData();
        }
    });

    createSalaryChangeTabs(selectedType => {

        changeType = selectedType;

        const previousValue =
            document.querySelector('[name="previousValue"]');

        previousValue.value = changeType === "시급"
            ? empData.hourlyWage
            : empData.contractDailyWorkMinutes / 60;
    });
}

async function addSalaryHistory(name, data) {
    if (!confirm(`'${name}'의 ${data.changeType}을 변경하시겠습니까?`)) return;

    const response = await csrfFetch(`/api/salary`, {
        method: "POST",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(data)
    });
    const result = await response.json();

    if (!response.ok || result.result === "fail") {
        const error = new Error(result.message);
        error.errors = result.errors;

        throw error;
    }

    alert(result.message);
}

function editSelectedHourlyWage() {
    const ids = [...document.querySelectorAll(".hourly-wage-checkbox:checked")]
        .map(checkbox => Number(checkbox.value));

    if (ids.length === 0) {
        throw new Error("선택된 사원이 없습니다")
    }

    let changeType = "시급";

    openModal({
        title: "근로조건 일괄 변경",
        fields: [
            {name: "newValue", label: "변경 후 시급", type: "number", required: true},
            {
                name: "effectiveDate",
                label: "변경 적용일",
                type: "text",
                placeholder: "yyyy-MM-dd",
                dateFormat: true,
                required: true
            },
            {name: "reason", label: "변경 사유", required: true}
        ], onSubmit: async data => {
            await addSalaryHistories({
                ...data,
                changeType: changeType,
            }, ids);

            await loadHourlyWageData();
        }
    });

    createSalaryChangeTabs(selectedType => {
        changeType = selectedType;
    });
}

async function addSalaryHistories(data, ids) {
    if (!confirm(`${ids.length}명의 '${data.changeType}'을 변경하시겠습니까?`)) return;

    const dtoData = {
        ...data,
        ids: ids
    }

    const response = await csrfFetch(`/api/salary/selected`, {
        method: "POST",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(dtoData)
    });
    const result = await response.json();

    if (!response.ok || result.result === "fail") {
        const error = new Error(result.message);
        error.errors = result.errors;

        throw error;
    }

    alert(result.message);
}


// 변경 이력 탭
async function loadSalaryData(page = searchSalaryHistoryParams.get("page") ?? 0, params = searchSalaryHistoryParams) {
    searchSalaryHistoryParams = new URLSearchParams(params);
    searchSalaryHistoryParams.set("page", page);

    const response = await apiFetch(`/api/salary?${searchSalaryHistoryParams.toString()}`);
    const pageData = await response.json();

    const salaryData = pageData.content.map(data => ({
        ...data,
        empInfo: `${data.empName} (${data.empCode})`,
        previousValue: data.changeType === "시급" ? `${data.previousValue.toLocaleString("ko-KR")}원` : `${data.previousValue/60}시간`,
        newValue: data.changeType === "시급" ? `${data.newValue.toLocaleString("ko-KR")}원` : `${data.newValue/60}시간`
    }))

    renderTable(".salary-history-list", salaryData, [
        {name: "empInfo", label: "사원 정보"},
        {name: "changeType", label: "변경 종류"},
        {name: "previousValue", label: "변경 전", sortable: true},
        {name: "newValue", label: "변경 후", sortable: true},
        {name: "effectiveDate", label: "변경 적용일", sortable: true},
        {name: "reason", label: "변경 사유"}
    ], searchSalaryHistoryParams, loadSalaryData);

    document.getElementById("totalSalaryCount").textContent =
        `총 ${pageData.totalElements}건`;

    createPagination(pageData, nextPage => loadSalaryData(nextPage), "salaryHistoryPagination");
}

document.addEventListener("DOMContentLoaded", () => {
    createTabs();

    document.getElementById("selectAll").addEventListener("change", function () {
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
        {name: "month", placeholder: "월"},
        {
            name: "changeType",
            type: "select",
            placeholder: "변경 종류 전체",
            options: [
                {value: "시급", label: "시급"},
                {value: "소정근로시간", label: "소정근로시간"}
            ]
        }
    ], params => loadSalaryData(f0, params), "salaryHistorySearchBox");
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