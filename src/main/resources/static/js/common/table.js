// 테이블 출력
function renderTable(tbodyClass, data, columns, params = null, reload = null){
    const tbody = document.querySelector(tbodyClass);
    tbody.innerHTML = "";

    const headers = tbody.closest("table").querySelectorAll("thead th");

    // 헤더 설정
    renderTableHeaders(headers, columns, params, reload);

    // 테이블 데이터 출력
    data.forEach(item => {
        const tr = document.createElement("tr");

        columns.forEach(column => {
            const td = document.createElement("td");

            if(column.roles){
                td.dataset.roles = column.roles.join(",");
            }

            if(column.type === "checkbox"){
                const checkbox = document.createElement("input");

                checkbox.type = "checkbox";
                checkbox.className = column.className;
                checkbox.value = item[column.name];

                td.appendChild(checkbox);

            } else if(column.type === "button"){
                column.buttons.forEach(buttonInfo => {
                    const button = document.createElement("button");

                    if(buttonInfo.className){
                        button.className = buttonInfo.className;
                    }

                    button.type = "button";

                    button.textContent = typeof buttonInfo.label === "function"
                        ? buttonInfo.label(item) : buttonInfo.label;

                    button.addEventListener("click", () => buttonInfo.onClick(item));

                    td.appendChild(button);
                });

            } else {
                td.textContent = item[column.name] ?? "";
            }

            tr.appendChild(td);
        });

        tbody.appendChild(tr);
    });

    if(typeof applyAuthority === "function"){
        applyAuthority();
    }
}


// 테이블 헤더 설정
function renderTableHeaders(headers, columns, params, reload){
    columns.forEach((column, index) => {
        const th = headers[index];

        if(!th) return;

        if(column.roles){
            th.dataset.roles = column.roles.join(",");
        }

        // 기존 정렬 버튼 제거
        th.querySelector(".sort-btn")?.remove();

        // 정렬 버튼 추가
        if(column.sortable && params && reload){
            th.appendChild(createSortButton(column, params, reload));
        }
    });
}


// 정렬 버튼 생성
function createSortButton(column, params, reload){
    const sortBtn = document.createElement("button");

    sortBtn.type = "button";
    sortBtn.className = "sort-btn";

    const fields = [column.sortField ?? column.name].flat();
    const currentSort = params.getAll("sort");

    // 현재 정렬 방향 확인
    const direction = ["asc", "desc"].find(dir =>
        currentSort.length === fields.length &&
        fields.every((field, index) =>
            currentSort[index] === `${field},${dir}`
        )
    );

    sortBtn.innerHTML = `
        <span class="sort-asc ${direction === "asc" ? "active" : ""}">▲</span>
        <span class="sort-desc ${direction === "desc" ? "active" : ""}">▼</span>
    `;

    // 정렬 버튼 클릭 이벤트
    sortBtn.addEventListener("click", () => {
        const nextDirection = direction === "desc" ? "asc" : "desc";

        params.delete("sort");

        fields.forEach(field => {
            params.append("sort", `${field},${nextDirection}`);
        });

        reload(0, params);
    });

    return sortBtn;
}