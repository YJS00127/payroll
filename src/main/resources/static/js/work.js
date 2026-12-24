let searchAttendanceParams = new URLSearchParams();
let searchWorkHistoryParams = new URLSearchParams();

const statusOptions = [
    {value: "출근", label: "출근"},
    {value: "지각", label: "지각"},
    {value: "조퇴", label: "조퇴"},
    {value: "결근", label: "결근"},
    {value: "휴가", label: "휴가"},
    {value: "반차", label: "반차"},
    {value: "반반차", label: "반반차"},
    {value: "병가", label: "병가"}
]

// 근태 데이터
async function loadAttendanceData(page = searchAttendanceParams.get("page") ?? 0, params = searchAttendanceParams) {
    searchAttendanceParams = new URLSearchParams(params);
    searchAttendanceParams.set("page", page);

    const response = await fetch(`/api/attendance?${searchAttendanceParams.toString()}`);
    const pageData = await response.json();

    if (!response.ok) {
        throw new Error(pageData.message);
    }
    const attendanceList = pageData.content.map(attendance => {
        const totalMinutes = attendance.workMinutes + attendance.overtimeWorkMinutes + attendance.holidayWorkMinutes;

        return{
            ...attendance,
            workTime: attendance.checkIn && attendance.checkOut
                ? `${attendance.checkIn.slice(0, 5)} - ${attendance.checkOut.slice(0, 5)}` : "-",
            totalWorkHour: `${Math.floor(totalMinutes / 60)}시간${totalMinutes % 60 === 0 ? "" : ` ${totalMinutes % 60}분`}`,
            status: attendance.holidayWorkMinutes > 0 ? "휴일근로" : attendance.status
        };
    });

    renderTable(".attendance-record-list", attendanceList, [
        {name: "id", type: "checkbox", className: "attendance-record-checkbox"},
        {name: "empCode", label: "사원코드"},
        {name: "empName", label: "사원명"},
        {name: "workDate", label: "근로 날짜", validDate: true, sortable: true},
        {name: "workTime", label: "근로 시간"},
        {name: "totalWorkHour", label: "총 근로 시간", sortable: true, sortField: "workMinutes"},
        {name: "status", label: "근로 상태"},
        {
            type: "button",
            buttons: [
                {
                    label: "수정",
                    className: "edit-btn",
                    onClick: attendance => editAttendance(attendance)
                },
                {
                    label: "삭제",
                    className: "delete-btn",
                    onClick: attendance => delAttendance(attendance.id)
                }
            ]
        }
        ], searchAttendanceParams, loadAttendanceData);

    document.getElementById("totalAttendanceCount").textContent =
        `총 ${pageData.totalElements}건`;

    createPagination(pageData, nextPage => loadAttendanceData(nextPage), "attendanceRecordPagination");

    document.getElementById("selectAll").checked = false;
}

async function uploadAttendanceExcel(){
    openModal({
        title: "근태 엑셀 업로드",
        fields: [{
            name: "file",
            label: "엑셀 파일",
            type: "file",
            accept: ".xlsx"
        }],
        onSubmit: async data => {
            await uploadAttendanceExcelData(data.file);
            await loadAttendanceData();
        }
    })
}

async function uploadAttendanceExcelData(file){
    if(!file){
        throw new Error("선택된 파일이 없습니다")
    }

    const formData = new FormData();
    formData.append("file", file);

    const response = await csrfFetch(`/api/attendance/excel`, {
        method: "POST",
        body: formData
    })
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message || "엑셀 등록 실패")
    }

    alert(result.message)
}

document.addEventListener("change", e => {
    if (!e.target.matches('[name="status"]')) return;

    const checkIn = document.querySelector('[name="checkIn"]');
    const checkOut = document.querySelector('[name="checkOut"]');

    if (!checkIn || !checkOut) return;

    const isAbsent = ["결근", "휴가", "병가"].includes(e.target.value);

    if (isAbsent) {
        checkIn.value = "";
        checkOut.value = "";
    }

    checkIn.disabled = isAbsent;
    checkOut.disabled = isAbsent;
});


async function addAttendance(){
    const keyword = searchAttendanceParams.get("keyword");
    let empOptions = [];

    if(keyword) {
        const response = await fetch(`/api/emp?keyword=${keyword}`);
        const empData = await response.json();

        empOptions = empData.content.map(emp => ({
            value: emp.code,
            label: `${emp.name} (${emp.code})`
        }))
    }

    openModal({
        title: "근태 등록",
        fields: [
            {
                name: "empCode",
                label: keyword ? "사원 선택" : "사원코드",
                type: keyword ? "select" : "text",
                options: empOptions,
                fullWidth: true,
                required: true
            },
            {name: "workDate", label: "근로일", type: "text", placeholder: "yyyy-MM-dd", dateFormat: true, required: true},
            {
                name: "status",
                label: "근로 상태",
                type: "select",
                options: statusOptions,
                required: true
            },
            {name: "checkIn", label: "출근 시간", type: "time", newRow: true, required: true},
            {name: "checkOut", label: "퇴근 시간", type: "time", required: true}
        ],
        values: {
            workDate: new Date().toLocaleDateString("sv-SE"),
            status: "출근",
            checkIn: "09:00",
            checkOut: "18:00"
        },
        onSubmit: async data => {
            await saveAttendance({
                ...data,
                checkIn: data.checkIn || null,
                checkOut: data.checkOut || null
            });
            await loadAttendanceData();
        }
    })
}

async function saveAttendance(data){
    const response = await csrfFetch(`/api/attendance`, {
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

// 근태 수정
async function editAttendance(attendance){
    const response = await fetch(`/api/attendance/${attendance.id}`);
    const attendanceData = await response.json();
    openModal({
        title: "근태 수정",
        fields: [
            {name: "workDate", label: "근로일", type: "text", placeholder: "yyyy-MM-dd", dateFormat: true, required: true},
            {
                name: "status",
                label: "근로 상태",
                type: "select",
                options: statusOptions,
                required: true
            },
            {name: "checkIn", label: "출근 시간", type: "time", required: true},
            {name: "checkOut", label: "퇴근 시간", type: "time", required: true}
        ],
        values: attendanceData,
        onSubmit: async data => {
            await updateAttendance(attendance.id, attendance.empName, attendance.workDate, {
                ...data,
                empCode: attendance.empCode
            });
            await loadAttendanceData();
        }
    })
}

async function updateAttendance(id, name, workDate, data){
    if(!confirm(`'${name}'의 ${workDate} 근태 정보를 수정하시겠습니까?`)) return;

    const response = await csrfFetch(`/api/attendance/${id}`, {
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

// 근태 삭제 (attendance)
async function delAttendance(id){
    if(!confirm("해당 근태를 삭제하시겠습니까?")) return;

    const response = await csrfFetch(`/api/attendance/${id}`, {
        method: "DELETE"
    });
    const result = await response.json();

    alert(result.message);
    await loadAttendanceData();
}

// 근태 다중 삭제 (attendance)
async function delSelectedAttendance(){
    const ids = [...document.querySelectorAll(".attendance-record-checkbox:checked")]
        .map(checkbox => Number(checkbox.value));

    if(ids.length !== 0) {
        if (!confirm("선택된 근태를 삭제하시겠습니까?")) return;
    } else{
        alert("삭제할 근태를 선택하세요");
        return
    }

    const response = await csrfFetch(`/api/attendance`, {
        method: "DELETE",
        headers: {"Content-Type" : "application/json"},
        body: JSON.stringify(ids)
    })
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message);
    }

    alert(result.message);
    await loadAttendanceData();
}



// 근무기록 조회 탭
async function loadWorkData(page=searchWorkHistoryParams.get("page") ?? 0,params = searchWorkHistoryParams){
    searchWorkHistoryParams = new URLSearchParams(params);
    searchWorkHistoryParams.set("page", page);

    const response = await fetch(`/api/work?${searchWorkHistoryParams.toString()}`);
    const pageData = await response.json();

    const workData = pageData.content.map(work => {
        const totalMinutes = work.totalWorkMinutes + work.overtimeWorkMinutes + work.holidayWorkMinutes;

        return {
            ...work,
            workYearMonth: `${work.year}.${work.month < 10 ? `0${work.month}` : `${work.month}`}`,
            totalWorkHour:
                `${Math.floor(totalMinutes / 60)}시간${totalMinutes % 60 === 0 ? "" : ` ${totalMinutes % 60}분`}`,
            overtimeWorkHour: work.overtimeWorkMinutes !== 0 ?
                `${Math.floor(work.overtimeWorkMinutes / 60)}시간${work.overtimeWorkMinutes % 60 === 0 ? "" : ` ${work.overtimeWorkMinutes % 60}분`}` : "-",
            holidayWorkHour: work.holidayWorkMinutes !== 0 ?
                `${Math.floor(work.holidayWorkMinutes / 60)}시간${work.holidayWorkMinutes % 60 === 0 ? "" : ` ${work.holidayWorkMinutes % 60}분`}` : "-"
        }
    });

    renderTable(".work-history-list", workData, [
        {name: "workYearMonth", sortable: true, sortField: ["year", "month"]},
        {name: "empCode"},
        {name: "empName"},
        {name: "workDays", sortable: true, sortField: "workDays"},
        {name: "totalWorkHour", sortable: true, sortField: "totalWorkMinutes"},
        {name: "overtimeWorkHour", sortable: true, sortField: "overtimeWorkMinutes"},
        {name: "holidayWorkHour", sortable: true, sortField: "holidayWorkMinutes"},
        {name: "weeklyHolidayDays", sortable: true}
    ], searchWorkHistoryParams, loadWorkData);

    document.getElementById("totalWorkHistoryCount").innerText = `총 ${pageData.totalElements}건`;

    createPagination(pageData, nextPage => loadWorkData(nextPage), "workHistoryPagination")
}

document.addEventListener("DOMContentLoaded", async () => {
    createTabs();

    document.getElementById("selectAll").addEventListener("change", function() {
        const checkboxes = document.querySelectorAll(".attendance-record-checkbox");

        checkboxes.forEach(checkbox => {
            checkbox.checked = this.checked;
        });
    })

    document.querySelector(".attendance-record-list").addEventListener("change", () => {
        const checkboxes = document.querySelectorAll(".attendance-record-checkbox");
        const selectAll = document.getElementById("selectAll");

        selectAll.checked = checkboxes.length > 0 &&
            [...checkboxes].every(checkbox => checkbox.checked);
    });

    createSearchBox([
        {name: "keyword", placeholder: "사원명 또는 사원코드 검색"},
        {name: "year", placeholder: "연도"},
        {name: "month", placeholder: "월"}
    ], params =>
        loadAttendanceData(0, params), "attendanceRecordSearchBox");
    await loadAttendanceData();

    createSearchBox([
        {name: "keyword", placeholder: "사원명 또는 사원코드 검색"},
        {name: "year", placeholder: "연도"},
        {name: "month", placeholder: "월"}
    ], params =>
        loadWorkData(0, params), "workHistorySearchBox");
    await loadWorkData();
})