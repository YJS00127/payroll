let searchDeadlineParams = new URLSearchParams();

async function loadDeadlineData() {
    await withTableLoading(".deadline-list", async () => {

        const year = document.getElementById("yearSelect").value;

        const response = await apiFetch(`/api/deadline/${year}`);
        const listData = await response.json();

        const deadlineData = listData.map(deadline => ({
            ...deadline,
            yearMonth: `${deadline.year}-${String(deadline.month).padStart(2, "0")}`,
            deadline: `${deadline.afterDeadline ? deadline.afterDeadline : deadline.deadlineDate}`,
        }))

        renderTable(".deadline-list", deadlineData, [
            {name: "yearMonth", label: "기준연월"},
            {name: "deadline", label: "마감기한"},
            {name: "status", label: "마감 상태"},
            {
                type: "button",
                buttons: [
                    {
                        label: deadline => (deadline.status === "마감" || deadline.status === "집계 중")
                            ? "마감 연장" : "재마감",
                        className: "extend-deadline-btn",
                        onClick: deadline => (deadline.status === "마감" || deadline.status === "집계 중")
                            ? extendDeadline(deadline) : reclose(deadline)
                    }
                ]
            }
        ]);
    })
}

function extendDeadline(deadline) {
    openModal({
        title: `${deadline.yearMonth} 마감 기한 연장`,
        fields: [
            {
                name: "afterDeadline",
                label: "연장 기한",
                type: "text",
                placeholder: "yyyy-MM-dd",
                dateFormat: true,
                required: true
            },
            {name: "reason", label: "연장 사유", type: "text", placeholder: "연장 사유를 입력해주세요", required: true}
        ],
        onSubmit: async data => {
            await saveDeadlineRow({
                ...data,
                year: deadline.year,
                month: deadline.month
            });
            await loadDeadlineData();
        }
    })
}

async function saveDeadlineRow(data) {
    const response = await csrfFetch(`/api/deadline/extend-deadline`, {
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

function reclose(deadline) {
    openModal({
        title: `${deadline.year}-${deadline.month} 급여 재마감`,
        fields: [
            {name: "reason", label: "재마감 사유", type: "text", placeholder: "재마감 사유를 입력해주세요", required: true}
        ],
        onSubmit: async data => {
            await reconfirmDeadline({
                ...data,
                year: deadline.year,
                month: deadline.month
            });
            await loadDeadlineData();
        }
    })
}

async function reconfirmDeadline(data) {
    const response = await csrfFetch(`/api/deadline/reconfirm-deadline`, {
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

    alert(result.message)
}

async function loadDeadlineHistoryData(page = searchDeadlineParams.get("page") ?? 0, params = searchDeadlineParams) {
    searchDeadlineParams = new URLSearchParams(params);
    searchDeadlineParams.set("page", page);

    const response = await apiFetch(`/api/deadline/history?${searchDeadlineParams.toString()}`);
    const pageData = await response.json();

    const deadlineHistoryData = pageData.content.map(deadlineHistory => ({
        ...deadlineHistory,
        yearMonth: `${deadlineHistory.year}-${String(deadlineHistory.month).padStart(2, "0")}`,
        createdAt: `${deadlineHistory.createdAt.slice(0, 10)} | ${deadlineHistory.createdAt.slice(11, 16)}`
    }));

    renderTable(".deadline-history-list", deadlineHistoryData, [
        {name: "yearMonth", label: "기준연월", sortable: true, sortField: ["year", "month"]},
        {name: "userId", label: "처리 계정"},
        {name: "reason", label: "처리 사유"},
        {name: "beforeDeadline", label: "변경 전 마감 기한", sortable: true},
        {name: "afterDeadline", label: "변경 후 마감 기한", sortable: true},
        {name: "createdAt", label: "처리 일시", sortable: true}
    ], searchDeadlineParams, loadDeadlineHistoryData)

    createPagination(pageData, nextPage => loadDeadlineHistoryData(nextPage));
}

function createYearOptions() {
    const yearSelect = document.getElementById("yearSelect");
    const currentYear = new Date().getFullYear();

    for (let year = currentYear; year >= 2020; year--) {
        const option = document.createElement("option");
        option.value = year;
        option.textContent = `${year}년`;

        yearSelect.appendChild(option);
    }
}

document.addEventListener("DOMContentLoaded", () => {
    createTabs();
    createYearOptions();

    loadDeadlineData();

    document.getElementById("yearSelect").addEventListener("change", () => {
        loadDeadlineData();
    });

    createSearchBox([
        {name: "year", placeholder: "연도"},
        {name: "month", placeholder: "월"}
    ], params => loadDeadlineHistoryData(0, params), "deadlineHistorySearchBox");
    loadDeadlineHistoryData();
})