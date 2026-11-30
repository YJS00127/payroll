let searchParams = new URLSearchParams();

async function loadWorkData(page=searchParams.get("page") ?? 0,params = searchParams){
    searchParams = new URLSearchParams(params);
    searchParams.set("page", page);

    const response = await fetch(`/api/work-history?${searchParams.toString()}`);
    const pageData = await response.json();

    const workData = pageData.content.map(work => {
        const totalMinutes = work.totalWorkMinutes + work.overtimeWorkMinutes + work.holidayWorkMinutes;
        return {
            ...work,
            workYearMonth: `${work.year}.${work.month < 10 ? `0${work.month}` : `${work.month}`}`,
            totalWorkHour:
                `${totalMinutes / 60}시간${totalMinutes % 60 === 0 ? "" : ` ${totalMinutes % 60}분`}`,
            overtimeWorkHour: work.overtimeWorkMinutes !== 0 ?
                `${work.overtimeWorkMinutes / 60}시간${work.overtimeWorkMinutes % 60 === 0 ? "" : ` ${work.overtimeWorkMinutes % 60}분`}` : "-",
            holidayWorkHour: work.holidayWorkMinutes !== 0 ?
                `${work.holidayWorkMinutes / 60}시간${work.overtimeWorkMinutes % 60 === 0 ? "" : ` ${work.overtimeWorkMinutes % 60}분`}` : "-"
        }
    });

    renderTable(".work-list", workData, [
        {name: "workYearMonth"},
        {name: "empCode"},
        {name: "empName"},
        {name: "workDays"},
        {name: "totalWorkHour"},
        {name: "overtimeWorkHour"},
        {name: "holidayWorkHour"},
        {name: "weeklyHolidayDays"}
    ]);

    document.getElementById("totalCount").innerText = `총 ${pageData.totalElements}건`;

    createPagination(pageData, nextPage => loadWorkData(nextPage))
}

document.addEventListener("DOMContentLoaded", () => {
    createSearchBox([
        {name: "keyword", placeholder: "사원명 또는 사원코드 검색"},
        {name: "year", placeholder: "연도"},
        {name: "month", placeholder: "월"}
    ], params => {
        loadWorkData(0, params)
    })
});