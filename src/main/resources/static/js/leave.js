let searchUsageParams = new URLSearchParams();
let searchRecordParams = new URLSearchParams();
let searchHistoryParams = new URLSearchParams();

const actionTypeOptions = [
    {value: "CREATE", label: "휴가 생성"},
    {value: "UPDATE", label: "휴가 수정"},
    {value: "DELETE", label: "휴가 삭제"}
];

// 휴가 이력 조회
async function loadLeaveUsageData(page= searchUsageParams.get("page") ?? 0, params = searchUsageParams){
    searchUsageParams = new URLSearchParams(params);
    searchUsageParams.set("page", page);

    const response = await apiFetch(`/api/leave-usage?${searchUsageParams.toString()}`)
    const data = await response.json();

    const leaveUsageData = data.content.map(leaveUsage => ({
        ...leaveUsage,
        leaveDate: `${leaveUsage.startDate} - ${leaveUsage.endDate}`
    }))

    renderTable(".leave-usage-list", leaveUsageData, [
        {name: "id", type: "checkbox", className: "leave-usage-checkbox"},
        {name: "empCode", label: "사원코드"},
        {name: "empName", label: "사원명"},
        {name: "leaveDate", label: "휴가 날짜", sortable: true, sortField: "startDate"},
        {name: "usedDays", label: "사용 휴가일수"},
        {name: "leaveType", label: "휴가 종류"},
        {name: "attachment", label: "첨부 파일"},
        {
            type: "button",
            roles: ["SUPER_ADMIN", "ADMIN", "ATTENDANCE_MANAGER"],
            buttons:[
                {
                    label: "수정",
                    className: "edit-btn",
                    onClick: leaveUsage => editLeaveUsage(leaveUsage)
                },
                {
                    label: "삭제",
                    className: "delete-btn",
                    onClick: leaveUsage => delLeaveUsage(leaveUsage.id)
                }
            ]
        }], searchUsageParams, loadLeaveUsageData);

    createPagination(data, nextPage => loadLeaveUsageData(nextPage), "leaveUsagePagination");

    document.querySelector(".selectAll").checked = false;
}

// 휴가 이력 엑셀 업로드
async function uploadLeaveUsageExcel(){
    openModal({
        title: "엑셀 업로드",
        fields: [{
            name: "file",
            label: "엑셀 파일",
            type: "file",
            accept: ".xlsx"
        }],
        onSubmit: async data => {
            await uploadLeaveUsageExcelData(data.file);
            await loadLeaveUsageData();
    }
    })
}

// 휴가 이력 엑셀 다운로드
async function uploadLeaveUsageExcelData(file){
    if(!file){
        throw new Error("선택된 파일이 없습니다")
    }

    const formData = new FormData();
    formData.append("file", file);

    const response = await csrfFetch(`/api/leave-usage/excel`, {
        method: "POST",
        body: formData
    })
    const result = await response.json();

    if(!response.ok){
        throw new Error(result.message)
    }

    alert(result.message)
}

// 휴가 이력 등록
async function addLeaveUsage(){
    openModal({
        title: "휴가 이력 등록",
        fields: [
            {name: "empCode", label: "사원코드", required: true},
            {
                name: "leaveType",
                label: "휴가 종류",
                type: "select",
                options: [
                    {value: "휴가", label: "휴가"},
                    {value: "반차", label: "반차"},
                    {value: "반반차", label: "반반차"}
                ]
            },
            {name: "startDate", label: "휴가 시작일", type: "text", placeholder: "yyyy-MM-dd", dateFormat: true, required: true},
            {name: "endDate", label: "휴가 종료일", type: "text", placeholder: "yyyy-MM-dd", dateFormat: true, required: true},
            {
                name: "file",
                label: "증빙자료",
                type: "file",
                accept: ".pdf,.jpg,.jpeg,.png"
            }
        ],
        onSubmit: async data => {
            if (data.leaveType === "반차" || data.leaveType === "반반차") {
                data.endDate = data.startDate;
            }
            await saveLeaveUsage(data)
            await loadLeaveUsageData(searchUsageParams)
        }
    });

    const leaveType = document.querySelector('[name="leaveType"]');
    const endDate = document.querySelector('[name="endDate"]');

    function updateDateField() {
        const isPartialLeave =
            leaveType.value === "반차" || leaveType.value === "반반차";

        endDate.closest(".modal-field").style.display =
            isPartialLeave ? "none" : "";

        endDate.disabled = isPartialLeave;
    }

    leaveType.addEventListener("change", updateDateField);
    updateDateField();
}

async function saveLeaveUsage(data){
    const {file, ...requestDTO} = data;

    const formData = new FormData();

    formData.append("data", new Blob(
        [JSON.stringify(requestDTO)],
        {type: "application/json"}
    ));

    if(file instanceof File && file.name){
        formData.append("file", file);
    }

    const response = await csrfFetch(`/api/leave-usage`, {
        method: "POST",
        body: formData
    });
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        const error = new Error(result.message);
        error.errors = result.errors;

        throw error;
    }

    alert(result.message);
}


// 휴가 이력 수정
async function editLeaveUsage(leaveUsage){
    const response = await apiFetch(`/api/leave-usage/${leaveUsage.id}`);
    const leaveUsageData = await response.json();

    openModal({
        title: "휴가 이력 수정",
        fields: [
            {name: "empInfo", label: "사원 정보", disabled: true},
            {
                name: "leaveType",
                label: "휴가 종류",
                type: "select",
                options: [
                    {label: "휴가", value: "휴가"},
                    {label: "반차", value: "반차"},
                    {label: "반반차", value: "반반차"}
                ],
                required: true
            },
            {name: "startDate", label: "휴가 시작일", type: "text", placeholder: "yyyy-MM-dd", dateFormat: true, required: true},
            {name: "endDate", label: "휴가 종료일", type: "text", placeholder: "yyyy-MM-dd", dateFormat: true, required: true},
            {
                name: "file",
                label: "증빙자료",
                type: "file",
                accept: ".pdf,.jpg,.jpeg,.png"
            }
        ], values: {
            ...leaveUsageData,
            empInfo: `${leaveUsageData.empName} (${leaveUsageData.empCode})`
        },
        onSubmit: async data => {
            if (data.leaveType === "반차" || data.leaveType === "반반차") {
                data.endDate = data.startDate;
            }

            await updateLeaveUsage(leaveUsageData.id, {
                ...data,
                empName: leaveUsage.empName,
                empCode: leaveUsage.empCode
            });

            await loadLeaveUsageData();
        }
    })

    const leaveType = document.querySelector('[name="leaveType"]');
    const endDate = document.querySelector('[name="endDate"]');

    function updateDateField() {
        const isPartialLeave =
            leaveType.value === "반차" || leaveType.value === "반반차";

        endDate.closest(".modal-field").style.display =
            isPartialLeave ? "none" : "";

        endDate.disabled = isPartialLeave;
    }

    leaveType.addEventListener("change", updateDateField);
    updateDateField();
}

async function updateLeaveUsage(id, data){
    if(!confirm(`'${data.empName}'의 신청된 휴가를 수정하시겠습니까?`)) return;

    const {file, ...requestDTO} = data;

    const formData = new FormData();

    formData.append("data", new Blob(
        [JSON.stringify(requestDTO)],
        {type: "application/json"}
    ));

    if(file instanceof File && file.name){
        formData.append("file", file);
    }

    const response = await csrfFetch(`/api/leave-usage/${id}`, {
        method: "PUT",
        body: formData
    });
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        const error = new Error(result.message);
        error.errors = result.errors;

        throw error;
    }

    alert(result.message);
}


// 휴가 이력 단건 삭제
async function delLeaveUsage(id){
    if(!confirm("해당 휴가를 삭제하시겠습니까?")) return;

    const response = await csrfFetch(`/api/leave-usage/${id}`, {
        method: "DELETE"
    });
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message || "휴가 삭제 실패")
    }

    alert(result.message);
    await loadLeaveUsageData(searchUsageParams);
}

// 휴가 이력 다건 삭제
async function delSelectedLeaveUsage(){
    if(!confirm("선택된 휴가를 삭제하시겠습니까?")) return;

    const ids = [...document.querySelectorAll(".leave-usage-checkbox:checked")]
        .map(checkbox => Number(checkbox.value));

    if(ids.length === 0){
        alert("삭제할 휴가를 선택해주세요")
        return
    }

    const response = await csrfFetch(`/api/delete`, {
        method: "DELETE",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(ids)
    })
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message || "휴가 수정 실패")
    }

    alert(result.message);
}


// 휴가 현황 탭
async function loadLeaveRecordData(page=searchRecordParams.get("page") ?? 0, params= searchRecordParams){
    searchRecordParams = new URLSearchParams(params);
    searchRecordParams.set("page", page);

    const response = await apiFetch(`/api/leave-record?${searchRecordParams.toString()}`)
    const pageData = await response.json();

    const leaveRecordData = pageData.content.map(leaveRecord => ({
       ...leaveRecord,
       yearMonth: `${leaveRecord.year}-${String(leaveRecord.month).padStart(2, "0")}`
    }))

    renderTable(".leave-record-list", leaveRecordData, [
        {name: "id", type: "checkbox", className: "leave-record-checkbox"},
        {name: "empCode", label: "사원코드"},
        {name: "empName", label: "사원명"},
        {name: "yearMonth", label: "기준연월", sortable: true, sortField: ["year", "month"]},
        {name: "totalLeave", label: "총 휴가", sortable: true},
        {name: "accruedLeave", label: "발생 휴가"},
        {name: "usedLeave", label: "사용 휴가", sortable: true},
        {name: "remainingLeave", label: "잔여 휴가", sortable: true},
        {
            type: "button",
            roles: ["SUPER_ADMIN", "ADMIN", "ATTENDANCE_MANAGER"],
            buttons: [
                {
                    label: "수정",
                    className: "edit-btn",
                    onClick: leaveRecord => editLeaveRecord(leaveRecord)
                },
                {
                    label: "삭제",
                    className: "delete-btn",
                    onClick: leaveRecord => delLeaveRecord(leaveRecord.id)
                }
            ]
        }], searchRecordParams, loadLeaveRecordData);

    createPagination(pageData, nextPage => loadLeaveRecordData(nextPage), "leaveRecordPagination")

    document.querySelector(".selectAll").checked = false;
}

// 휴가 현황 엑셀 업로드
function uploadLeaveRecordExcel(){
    openModal({
        title: "엑셀 업로드",
        fields: [{
            name: "file",
            label: "엑셀 파일",
            type: "file",
            accept: ".xlsx"
        }],
        onSubmit: async data => {
            await uploadLeaveRecordExcelData(data.file)
            await loadLeaveRecordData();
        }
    })
}

function downloadLeaveRecordExcel(){
    openModal({
        title: "엑셀 양식 다운로드",
        fields: [
            {
                name: "type",
                label: "휴가 유형",
                type: "select",
                required: true,
                options: [
                    {label: "정기 연차", value: "ANNUAL"},
                    {label: "기타 휴가", value: "OTHER"}
                ]
            },
            {
                name: "yearMonth",
                label: "부여 연도",
                type: "text",
                placeholder: "ex) 2026",
                yearMonthFormat: true,
                required: true
            }
        ],
        values: {
            type: "ANNUAL"
        },
        onSubmit: async data => {
            const yearMonth = data.type === "ANNUAL" && data.yearMonth ? data.yearMonth + "-01" : null;
            await downloadLeaveRecordExcelData(data.type, yearMonth);
        }
    });

    const type = document.querySelector(`.modal-field [name="type"]`);
    const yearMonth = document.querySelector(`.modal-field [name="yearMonth"]`);

    function updateDateField() {
        const isAnnual = type.value === "ANNUAL";

        yearMonth.closest(".modal-field").style.display = isAnnual ? "" : "none";

        yearMonth.disabled = !isAnnual;
        yearMonth.required = isAnnual;
        yearMonth.maxLength = 4;

        if(!isAnnual){
            yearMonth.value = "";
        }
    }

    type.addEventListener("change", updateDateField);
    updateDateField();
}

async function downloadLeaveRecordExcelData(type, yearMonth){
    const requestUrl = type === "ANNUAL" ?
        `/api/leave-record/excel?type=${type}&yearMonth=${yearMonth}`
        : `/api/leave-record/excel?type=${type}`;

    const response = await apiFetch(requestUrl);

    if(!response.ok){
        const result = await response.json();
        throw new Error(result.message);
    }

    const blob = await response.blob();
    const url = URL.createObjectURL(blob);

    const a = document.createElement("a");

    const excelName = type === "ANNUAL" ? `휴가 현황 등록 양식_${yearMonth}.xlsx` : "휴가 현황 등록 양식.xlsx";

    a.href = url;
    a.download = excelName;
    a.click();

    URL.revokeObjectURL(url);
}


// 휴가 현황 엑셀 업로드
async function uploadLeaveRecordExcelData(file){
    if(!file){
        throw new Error("선택한 파일이 없습니다");
    }
    const formData = new FormData();
    formData.append("file", file);

    const response = await csrfFetch(`/api/leave-record/excel`, {
        method: "POST",
        body: formData
    })

    const result = await response.json();

    if(!response.ok){
        throw new Error(result.message);
    }

    alert(result.message);
}


// 휴가 현황 등록
async function addLeaveRecord(){
    openModal({
        title: "휴가 정보 등록",
        fields: [
            {name: "empCode", label: "사원코드", required: true},
            {name: "yearMonth", label: "기준연월", type: "text", placeholder: "yyyy-MM", yearMonthFormat: true, required: true, disabled: true},
            {name: "accruedLeave", label: "발생 휴가 일 수", type: "number", step: 0.25, required: true},
            {name: "reason", label: "발생 사유", type: "text", required: true}
        ],
        onSubmit: async data => {
            await saveLeaveRecord(data)
            await loadLeaveRecordData()
        }
    })
}

async function saveLeaveRecord(data){
    const response = await csrfFetch(`/api/leave-record`, {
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


// 휴가 현황 수정
async function editLeaveRecord(leaveRecord){
    const response = await apiFetch(`/api/leave-record/${leaveRecord.id}`)
    const recordData = await response.json();

    openModal({
        title: "휴가 정보 수정",
        fields: [
            {name: "empInfo", label: "사원 정보", disabled: true},
            {name: "yearMonth", label: "기준연월", type: "text", placeholder: "yyyy-MM", yearMonthFormat: true, required: true},
            {name: "totalLeave", label: "총 휴가", type: "number", required: true, step: 0.25},
            {name: "accruedLeave", label: "발생 휴가", type: "number", required: true, step: 0.25},
            {name: "usedLeave", label: "사용 휴가", type: "number", required: true, step: 0.25},
            {name: "reason", label: "휴가 수정 사유", type: "text", required: true}
        ], values: {
            ...recordData,
            empInfo: `${recordData.empName} (${recordData.empCode})`,
            yearMonth: `${recordData.year}-${recordData.month>9 ? recordData.month : `0${recordData.month}`}`
        }, onSubmit: async data => {
            await updateLeaveRecord(leaveRecord.id, {
                ...data,
                empCode: leaveRecord.empCode,
                empName: leaveRecord.empName
            });
            await loadLeaveRecordData();
        }
    })
}

async function updateLeaveRecord(id, data){
    if(!confirm(`'${data.empName}'의 휴가 정보를 수정하시겠습니까?`)) return;

    const response = await csrfFetch(`/api/leave-record/${id}`, {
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

// 휴가 현황 단건 삭제
async function delLeaveRecord(id) {
    openModal({
        title: "휴가 현황 삭제",
        fields: [
            {name: "reason", label: "삭제 사유", type: "text", placeholder: "휴가 삭제 사유", required: true}
        ],
        onSubmit: async data => {
            await deleteLeaveRecordData(id, data);
            await loadLeaveRecordData();
        }
    })
}
async function deleteLeaveRecordData(id, data){
    if(!confirm("해당 휴가 정보를 삭제하시겠습니까?")) return;

    const response = await csrfFetch(`/api/leave-record/${id}`, {
        method: "DELETE",
        headers: {"Content-Type": "text/plain"},
        body: data.reason
    });
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        const error = new Error(result.message);
        error.errors = result.errors;

        throw error;
    }

    alert(result.message);
    await loadLeaveRecordData();
}

async function delSelectedLeaveRecord(){
    openModal({
        title: "휴가 현황 삭제",
        fields: [
            {name: "reason", label: "삭제 사유", type: "text", placeholder: "휴가 삭제 사유", required: true}
        ],
        onSubmit: async data => {
            await deleteSelectedLeaveRecordData(data);
            await loadLeaveRecordData();
        }
    })

}

// 휴가 현황 다건 삭제
async function deleteSelectedLeaveRecordData(data){
    const ids = [...document.querySelectorAll(".leave-record-checkbox:checked")]
        .map(checkbox => Number(checkbox.value))

    if(!confirm(`휴가 정보 ${ids.length}건을 삭제하시겠습니까?`)) return;

    if(ids.length === 0){
        alert("삭제할 휴가 정보를 선택하세요");
        return
    }

    const dtoData = {
        ...data,
        "ids": ids
    }

    const response = await csrfFetch(`/api/leave-record`, {
        method: "DELETE",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(dtoData)
    })
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        const error = new Error(result.message);
        error.errors = result.errors;

        throw error;
    }

    alert(result.message);
    await loadLeaveRecordData();
}

async function loadLeaveHistoryData(page = searchHistoryParams.get("page") ?? 0, params = searchHistoryParams){
    searchHistoryParams = new URLSearchParams(params);
    searchHistoryParams.set("page", page);

    const response = await csrfFetch(`/api/leave-history?${searchHistoryParams.toString()}`);
    const pageData = await response.json();

    const leaveLabels = {
        TotalLeave: "총 휴가",
        AccruedLeave: "발생 휴가",
        UsedLeave: "사용 휴가"
    };

    const actionTypeLabels = {
        CREATE: "휴가 발생",
        UPDATE: "휴가 수정",
        DELETE: "휴가 삭제"
    }

    const leaveHistoryData = pageData.content.map(history => ({
        ...history,
        yearMonth: `${history.year}-${String(history.month).padStart(2, "0")}`,
        empInfo: `${history.empName} (${history.empCode})`,
        actionTypeLabel: actionTypeLabels[history.actionType],
        changedLeave: history.changedLeave.map(change =>
            `${leaveLabels[change.field]}: ${change.previousLeave}일 → ${change.currentLeave}일`
        ).join("\n"),
        createdAt: `${history.createdAt.split("T")[0]} | ${history.createdAt.split("T")[1]}`
    }));

    renderTable(".leave-history-list", leaveHistoryData, [
        {name: "yearMonth", label: "기준연월", sortable: true, sortField: ["year", "month"]},
        {name: "empInfo", label: "사원정보"},
        {name: "actionTypeLabel", label: "구분"},
        {name: "changedLeave", label: "변경 내용"},
        {name: "reason", label: "변경 사유"},
        {name: "createdAt", label: "변경 일시", sortable: true}
    ], searchHistoryParams, loadLeaveHistoryData);

    createPagination(pageData, nextPage => loadLeaveHistoryData(nextPage), "leaveHistoryPagination");
}

// 탭별 체크박스 생성
function setCheckbox(tabId, checkboxClass){
    const tab = document.getElementById(tabId);
    const selectAll = tab.querySelector(".selectAll");

    selectAll.addEventListener("change", () => {
        tab.querySelectorAll(`.${checkboxClass}`).forEach(checkbox => {
            checkbox.checked = selectAll.checked;
        })
    })

    tab.addEventListener("change", e => {
        if(!e.target.classList.contains(checkboxClass)) return;

        const checkboxes = tab.querySelectorAll(`.${checkboxClass}`);

        selectAll.checked = checkboxes.length > 0 &&
            [...checkboxes].every(checkbox => checkbox.checked);
    })
}

document.addEventListener("DOMContentLoaded", () => {
    createTabs();

    setCheckbox("leave-usage", "leave-usage-checkbox");
    setCheckbox("leave-record", "leave-record-checkbox");

    createSearchBox([
        {name: "keyword", placeholder: "사원명 또는 사원코드로 검색"},
        {name: "startDate", type: "date", label: "시작일"},
        {name: "endDate", type: "date", label: "-  종료일"}
    ], params => loadLeaveUsageData(0, params), "leaveUsageSearchBox")
    loadLeaveUsageData();

    createSearchBox([
        {name: "keyword", placeholder: "사원명 또는 사원코드로 검색"},
        {name: "year", placeholder: "연도"},
        {name: "month", placeholder: "월"}
    ], params => loadLeaveRecordData(0, params), "leaveRecordSearchBox")
    loadLeaveRecordData();

    createSearchBox([
        {name: "keyword", placeholder: "사원명 또는 사원 코드로 검색"},
        {name: "year", placeholder: "연도"},
        {name: "month", placeholder: "월"},
        {
            name: "actionType",
            type: "select",
            placeholder: "변경 유형 전체",
            options: actionTypeOptions
        }
    ], params => loadLeaveHistoryData(0, params), "leaveHistorySearchBox")
    loadLeaveHistoryData();
})