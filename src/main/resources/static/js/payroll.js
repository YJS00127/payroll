let searchParams = new URLSearchParams();

async function loadPayrollData(page=searchParams.get("page") ?? 0, params = searchParams){
    searchParams = new URLSearchParams(params);
    searchParams.set("page", page);

    const response = await fetch(`/api/payroll?${searchParams.toString()}`);
    const pageData = await response.json();

    const payrollData = pageData.content.map(payroll => ({
        ...payroll,
        payrollYearMonth: `${payroll.year}.${payroll.month<10 ? `0${payroll.month}` : `${payroll.month}`}`,
        grossSalary: `${payroll.grossSalary.toLocaleString("ko-KR")}원`,
        totalDeduction: `${payroll.totalDeduction.toLocaleString("ko-KR")}원`,
        netSalary: `${payroll.netSalary.toLocaleString("ko-KR")}원`
    }))

    renderTable(".payroll-list", payrollData, [
        {name: "id", type: "checkbox", className: "payroll-checkbox"},
        {name: "empCode"},
        {name: "empName"},
        {name: "payrollYearMonth", sortable: true, sortField: ["year", "month"]},
        {name: "grossSalary", sortable: true},
        {name: "totalDeduction", sortable: true},
        {name: "netSalary", sortable: true},
        {
            type: "button",
            buttons: [
                {
                    label: "수정",
                    className: "edit-btn",
                    onClick: payroll => editPayroll(payroll)
                },
                {
                    label: "삭제",
                    className: "delete-btn",
                    onClick: payroll => delPayroll(payroll.id)
                }
            ]
        }
    ], searchParams, loadPayrollData);

    createPagination(pageData, nextPage => loadPayrollData(nextPage));

    document.getElementById("selectAll").checked = false;
}

function downloadPayrollExcel() {
    openModal({
        title: "급여 엑셀 양식 다운로드",
        fields: [{
            name: "yearMonth",
            label: "급여 산정연월",
            type: "text",
            placeholder: "yyyy-MM",
            yearMonthFormat: true,
            required: true
        }],
        onSubmit: async data => {
            const response = await fetch(`/api/payroll/excel?yearMonth=${encodeURIComponent(data.yearMonth)}`);

            if(!response.ok){
                const result = await response.json();
                const error = new Error(result.message);
                error.errors = result.errors;

                throw error;
            }

            const blob = await response.blob();
            const url = URL.createObjectURL(blob);

            const link = document.createElement("a");
            link.href = url;
            link.download = `급여대장_${data.yearMonth}.xlsx`;
            link.click();

            URL.revokeObjectURL(url);
        }
    })
}


function uploadPayrollExcel() {
    openModal({
        title: "급여 엑셀 업로드",
        fields: [{
            name: "file",
            label: "엑셀파일",
            type: "file",
            accept: ".xlsx"
        }],
        onSubmit: async data => {
            await uploadPayrollExcelData(data.file);
            await loadPayrollData();
        }
    })
}

async function uploadPayrollExcelData(file){
    if(!file){
        throw new Error("선택된 파일이 없습니다")
    }

    const formData = new FormData();
    formData.append("file", file);

    const response = await csrfFetch(`/api/payroll/excel`, {
        method: "POST",
        body: formData
    })
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message || "엑셀 등록 실패")
    }

    alert(result.message);
}

async function recalculation() {
    const ids = [...document.querySelectorAll(".payroll-checkbox:checked")]
        .map(checkbox => Number(checkbox.value));

    if(ids.length === 0 ){
        throw new Error("선택된 급여 정보가 없습니다")
    }

    if(!confirm(`${ids.length}건의 급여를 재집계하시겠습니까?`)) return;

    const response = await csrfFetch(`/api/payroll/recalculation`, {
        method: "PUT",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(ids)
    });
    const result = await response.json();

    if(!response.ok){
        throw new Error(result.message)
    }

    alert(result.message);
    await loadPayrollData(searchParams);
}

function addPayroll(){
    openModal({
        title: "급여 등록",
        fields: [
            {name: "empCode", label: "사원코드", required: true},
            {name: "yearMonth", label: "기준연월", type: "text", placeholder: "yyyy-MM-dd", yearMonthFormat: true, required: true},
            {name: "retroactivePay", label: "전월소급분", type: "number", placeholder: "0"},
            {name: "unpaidAllowance", label: "미지급수당", type: "number", placeholder: "0"},
            {name: "unpaidAllowanceReason", label: "미지급수당 사유"},
            {name: "dailyMealAllowance", label: "식대", type: "number", placeholder: "0"},
            {name: "otherAllowance", label: "기타수당", type: "number", placeholder: "0"},
            {name: "retirementIncomeTax", label: "퇴직정산소득세", type: "number", newRow: true, placeholder: "0"},
            {name: "incomeTax", label: "소득세", type: "number", placeholder: "0"}
        ], onSubmit : async data => {
            await savePayroll(data);
            await loadPayrollData(0, searchParams);
        }
    });

    document.getElementById("modal-unpaidAllowance").addEventListener("input", event => {
        document.getElementById("modal-unpaidAllowanceReason").required = event.target.value > 0;
    });
}

async function savePayroll(data){
    const response = await csrfFetch(`/api/payroll`, {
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

async function editPayroll(payroll){
    const response = await fetch(`/api/payroll/${payroll.id}`);
    const payrollData = await response.json();

    openModal({
        title: "급여 수정",
        fields: [
            {name: "empInfo", label: "사원정보", disabled: true},
            {name: "yearMonth", label: "기준연월", type: "text", placeholder: "yyyy-MM-dd", yearMonthFormat: true, disabled: true},
            {name: "retroactivePay", label: "전월소급분", type: "number", placeholder: "0"},
            {name: "unpaidAllowance", label: "미지급수당", type: "number", placeholder: "0"},
            {name: "unpaidAllowanceReason", label: "미지급수당 사유"},
            {name: "dailyMealAllowance", label: "식대", type: "number", placeholder: "0"},
            {name: "otherAllowance", label: "기타수당", type: "number", placeholder: "0"},
            {name: "retirementIncomeTax", label: "퇴직정산소득세", type: "number", placeholder: "0", newRow: true},
            {name: "incomeTax", label: "소득세", type: "number", placeholder: "0"}
        ], values: {
            ...payrollData,
            empInfo: `${payrollData.empName} (${payrollData.empCode})`,
            yearMonth: `${payrollData.year}-${payrollData.month>9 ? payrollData.month : `0${payrollData.month}`}`
        }, onSubmit: async data => {
            await updatePayroll({
                ...data,
                id: payroll.id,
                empCode: payroll.empCode,
                empName: payroll.empName,
                year: payrollData.year,
                month: payrollData.month,
                yearMonth: document.querySelector('[name="yearMonth"]').value
            });
            await loadPayrollData(searchParams);
        }
    })

    document.getElementById("modal-unpaidAllowance").addEventListener("input", event => {
        document.getElementById("modal-unpaidAllowanceReason").required = event.target.value > 0;
    });
}

async function updatePayroll(data){
    console.log("updatePayroll: ", data)
    if(!confirm(`'${data.empName}'의 ${data.year}년 ${data.month}월 급여 정보를 수정하시겠습니까?`)) return;

    const response = await csrfFetch(`/api/payroll/${data.id}`, {
        method: "PUT",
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

async function delPayroll(id){
    if(!confirm("해당 급여 정보를 삭제하시겠습니까?")) return;

    const response = await csrfFetch(`/api/payroll/${id}`, {
        method: "DELETE"
    })
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message || "급여 삭제 실패")
    }

    alert("급여 삭제 성공")
    await loadPayrollData(0, searchParams)
}

async function delSelectedPayroll(){
    const ids = [...document.querySelectorAll(".payroll-checkbox:checked")]
        .map(checkbox => Number(checkbox.value));

    if(ids.length !== 0){
        if(!confirm("선택된 급여 정보를 삭제하시겠습니까?")) return;
    } else{
        throw new Error("삭제할 급여 정보를 선택해주세요");
    }

    const response = await csrfFetch(`/api/payroll`, {
        method: "DELETE",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(ids)
    });
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message || "급여 삭제 실패")
    }

    alert(result.message)
    await loadPayrollData(0, searchParams);
}

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById("selectAll").addEventListener("change", function () {
        const checkboxes = document.querySelectorAll(".payroll-checkbox");

        checkboxes.forEach(checkboxes => {
            checkboxes.checked = this.checked;
        });
    })

    document.querySelector(".payroll-list").addEventListener("change", () => {
        const checkboxes = document.querySelectorAll(".payroll-checkbox");
        const selectAll = document.getElementById("selectAll");

        selectAll.checked = checkboxes.length > 0 &&
            [...checkboxes].every(checkbox => checkbox.checked);
    })

    createSearchBox([
        {name: "keyword", placeholder: "사원명 또는 사원코드 검색"},
        {name: "year", placeholder: "연도", type: "number"},
        {name: "month", placeholder: "월", type: "number"},
        {
            name: "confirmed",
            placeholder: "급여 확정 여부",
            type: "select",
            options: [
                {value: "확정", label: "확정"},
                {value: "미확정", label: "미확정"}
            ]
        }
    ], params => {
        loadPayrollData(0, params)
    })

    loadPayrollData()
})