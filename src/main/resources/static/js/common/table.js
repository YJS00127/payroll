function renderTable(tbodyClass, data, columns){
    const tbody = document.querySelector(tbodyClass);
    tbody.innerHTML = "";

    const headers = tbody.closest("table").querySelectorAll("thead th");

    columns.forEach((column, index) => {
        if(column.roles){
            headers[index].dataset.roles = column.roles.join(",");
        }
    });

    data.forEach(item => {
        const tr = document.createElement("tr");

        columns.forEach(column => {
            const td = document.createElement("td");

            if(column.roles){
                td.dataset.roles = column.roles.join(",")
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
                    button.textContent = buttonInfo.label;
                    button.addEventListener("click", () => buttonInfo.onClick(item));

                    td.appendChild(button);
                });
            } else {
                td.textContent = item[column.name] ?? "";
            }
            tr.appendChild(td);
        });
        tbody.appendChild(tr);
    })

    if(typeof applyAuthority === "function"){
        applyAuthority();
    }
}