let searchParams = new URLSearchParams();

let deptOptions = [];
const empRankOptions = [
    {value: "부장", label: "부장"},
    {value: "차장", label: "차장"},
    {value: "과장", label: "과장"},
    {value: "대리", label: "대리"},
    {value: "사원", label: "사원"}
]

async function loadPayslipData(page = searchParams.get("page") ?? 0, params = searchParams){

    searchParams = new URLSearchParams(params);
    searchParams.set("page", page);

    const response = await apiFetch(`/api/payslip?${searchParams.toString()}`)
    const pageData = await response.json();

    const paySlipData = pageData.content.map(payslip => ({
        ...payslip,
        yearMonth: `${payslip.year}-${String(payslip.month).padStart(2, "0")}`,
        payrollStatus: `${payslip.paymentDate ? `지급 완료` : `${payslip.confirmedAt ? `급여 확정` : `미확정`}`}`,
        paymentDate: `${payslip.paymentDate || "-"}`
    }))

    renderTable(".payslip-list", paySlipData, [
        {name: "id", type: "checkbox", className: "payslip-checkbox"},
        {name: "yearMonth", sortable: true, sortField: ["year", "month"]},
        {name: "empCode"},
        {name: "empName"},
        {name: "paymentDate", sortable: true},
        {name: "payrollStatus"},
        {
            type: "button",
            buttons: [
                {
                    label: "미리보기",
                    className: "preview-btn",
                    onClick: payslip => previewPayslip(payslip.id)}
            ]
        }], searchParams, loadPayslipData);

    document.getElementById("totalCount").innerText = `총 ${pageData.totalElements}건`;

    createPagination(pageData, nextPage => loadPayslipData(nextPage));

    document.getElementById("selectAll").checked = false;
}

// 급여 확정
async function confirmedPayroll(){
    const ids = [...document.querySelectorAll(".payslip-checkbox:checked")]
        .map(checkbox => Number(checkbox.value));

    if(ids.length === 0){
        throw new Error("선택된 급여내역이 없습니다")
    }

    if(!confirm(`${ids.length}건의 급여를 확정하시겠습니까?`)) return;

    const confirmedAt = new Date().toLocaleDateString("sv-SE");

    const requestData = {
        ids: ids,
        date: confirmedAt
    }

    const response = await csrfFetch(`/api/payslip/confirm`, {
        method: "PUT",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(requestData)
    })
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message || "급여 확정 실패")
    }

    alert(result.message);
    await loadPayslipData()
}

// 급여 확정 취소
async function cancelConfirmed(){
    const ids = [...document.querySelectorAll(".payslip-checkbox:checked")]
        .map(checkbox => Number(checkbox.value));

    if(ids.length === 0){
        throw new Error("선택된 급여내역이 없습니다")
    }

    if(!confirm(`${ids.length}건의 급여 확정을 취소하시겠습니까?`)) return;

    const response = await csrfFetch(`/api/payslip/cancel`, {
        method: "PUT",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(ids)
    });
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message || "급여 확정 취소 실패")
    }

    alert(result.message);
    await loadPayslipData();
}

// 급여 지급 확정
function confirmedPayment() {
    const ids = [...document.querySelectorAll(".payslip-checkbox:checked")]
        .map(checkbox => Number(checkbox.value));

    if (ids.length === 0) {
        throw new Error("선택된 급여내역이 없습니다")
    }

    openModal({
            title: "급여 지급 확정",
            fields: [
                {name: "paymentDate", label: "급여지급일", type: "date"}
            ], values: {
                paymentDate: new Date().toLocaleDateString("sv-SE")
            }, onSubmit: async data => {
                await updatePaymentDate(data, ids);
                await loadPayslipData();
            }
        }
    )
}

async function updatePaymentDate(data, ids){
    const requestData = {
        ids: ids,
        date: data.paymentDate
    }

    const response = await csrfFetch(`/api/payslip/payment`, {
        method: "PUT",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(requestData)
    })
    const result = await response.json();

    if(!response.ok || result.result === "fail"){
        throw new Error(result.message || "급여 지급 확정 실패")
    }

    alert(result.message);
}


// 선택된 급여 명세서 pdf 출력
async function printPayslipPdf(){
    const ids = [...document.querySelectorAll(".payslip-checkbox:checked")]
        .map(checkbox => Number(checkbox.value));

    if(ids.length === 0){
        throw new Error("선택된 급여내역이 없습니다")
    }

    const response = await csrfFetch(`/api/payslip/pdf`, {
        method: "POST",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify(ids)
    });

    if(!response.ok){
        const data = await response.json();
        throw new Error(data.message);
    }

    const blob = await response.blob();
    const url = URL.createObjectURL(blob);

    window.open(url, "_blank");
}

// 급여명세서 미리보기
function previewPayslip(id){
    window.open(`/preview-payslip/${id}`, "_self");
}


document.addEventListener("DOMContentLoaded", async () => {

    const response = await apiFetch(`/api/dept`);
    const deptData = await response.json();

    deptOptions = deptData.content.map(dept => ({
        value: dept.name,
        label: dept.name
    }))

    document.getElementById("selectAll").addEventListener("change", function () {
        const checkboxes = document.querySelectorAll(".payslip-checkbox")

        checkboxes.forEach(checkbox => {
            checkbox.checked = this.checked;
        })
    })

    document.querySelector(".payslip-list").addEventListener("change", () => {
        const checkboxes = document.querySelectorAll(".payslip-checkbox");
        const selectAll = document.getElementById("selectAll")

        selectAll.checked = checkboxes.length > 0 &&
            [...checkboxes].every(checkbox => checkbox.checked);
    });


    createSearchBox([
        {name: "keyword", placeholder: "사원명 또는 사원코드 검색"},
        {
            name: "deptName",
            type: "select",
            placeholder: "부서 전체",
            options: deptOptions
        },
        {
            name: "empRank",
            type: "select",
            placeholder: "직급 전체",
            options: empRankOptions
        },
        {name: "year", placeholder: "연도"},
        {name: "month", placeholder: "월"},
        {
            name: "status",
            type: "select",
            placeholder: "확정 전체",
            options: [
                {value: "미확정", label: "미확정"},
                {value: "급여 확정", label: "급여 확정"},
                {value: "지급 확정", label: "지급 확정"}
            ]
        }
    ], params => {
        loadPayslipData(0, params)
    })

    loadPayslipData();
})


