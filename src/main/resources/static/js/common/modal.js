function openModal({title, fields= [], values = {}, buttons = [], showSave= true, onSubmit}) {
    const modal = document.getElementById("modal");
    const container = document.getElementById("modalFields");

    document.getElementById("modalTitle").textContent = title;
    container.innerHTML = "";

    modalSubmitHandler = onSubmit;

    // 공통 저장 버튼 표시 여부
    document.getElementById("modalSave").hidden =
        !showSave || !onSubmit;

    // 취소 및 닫기 버튼 문구 설정
    document.getElementById("modalCancel").textContent =
        showSave && onSubmit ? "취소" : "닫기";

    fields.forEach(field => {
        if(field.newRow){
            const lineBreak = document.createElement("div");
            lineBreak.className = "modal-line-break";
            container.appendChild(lineBreak);
        }

        const div = document.createElement("div");
        div.className = "modal-field";

        const label = document.createElement("label");
        label.textContent = field.label;

        let input;

        if(field.type === "select"){
            input = document.createElement("select");

            input.add(new Option("선택하세요", ""));

            (field.options ?? []).forEach(options => {
                input.add(new Option(options.label, options.value));
            });
        } else if(field.type === "textarea"){
            input = document.createElement("textarea");
        } else {
            input = document.createElement("input");
            input.type = field.type ?? "text";
        }

        if (field.dateFormat) {
            input.placeholder = "yyyy-MM-dd";
            input.maxLength = 10;

            input.addEventListener("input", () => {
                requestAnimationFrame(() => formatDate(input));
            });
        }

        if(field.yearMonthFormat){
            input.placeholder = "yyyy-MM";
            input.maxLength = 8;

            input.addEventListener("input", () => {
                requestAnimationFrame(() => formatYearMonth(input));
            })
        }

        input.name = field.name;
        input.id = `modal-${field.name}`;
        input.disabled = field.disabled ?? false;
        input.readOnly = field.readOnly ?? false;
        input.required = field.required ?? false;
        input.placeholder = field.placeholder ?? "";
        if(field.min !== undefined) input.min = field.min;
        if(field.max !== undefined) input.max = field.max;
        if (field.step !== undefined) input.step = field.step;
        input.value = values[field.name] ?? field.value ?? "";

        if(field.type === "checkbox"){
            input.checked = values[field.name] ?? field.value ?? false;
        }

        input.addEventListener("input", () => clearFieldError(input));
        label.htmlFor = input.id;

        div.appendChild(label);
        div.appendChild(input);
        container.appendChild(div);
    });

    buttons.forEach(buttonInfo => {
        const button = document.createElement("button");

        button.type = buttonInfo.type ?? "button";
        button.textContent = buttonInfo.label;

        if(buttonInfo.onClick) {
            button.addEventListener("click", buttonInfo.onClick);
        }

        container.appendChild(button);
    });

    modal.hidden = false;
}

// 날짜 입력 시 하이픈 자동 생성 및 삭제
function formatDate(input) {
    let value = input.value.replace(/[^0-9]/g, '').slice(0, 8);

    if (value.length > 4) {
        value = value.slice(0, 4) + '-' + value.slice(4);
    }
    if (value.length > 7) {
        value = value.slice(0, 7) + '-' + value.slice(7);
    }

    input.value = value;
}

// year, month만 입력받는 필드 하이픈 자동 생성, 삭제
function formatYearMonth(input){
    let value = input.value.replace(/[^0-9]/g, '').slice(0,6);

    if(value.length > 4){
        value = value.slice(0,4) + '-' + value.slice(4);
    }

    input.value = value;
}


// 필드별 오류 표시
function showFieldErrors(errors){
    const unmatchedErrors = [];

    Object.entries(errors).forEach(([name, message]) => {
        const input = document.getElementById(`modal-${name}`);

        if(!input){
            unmatchedErrors.push(message);
            return;
        }

        clearFieldError(input);

        input.classList.add("invalid");

        const errorMessage = document.createElement("div");
        errorMessage.className = "field-error";
        errorMessage.textContent = message;

        input.closest(".modal-field").appendChild(errorMessage);
    });

    if(unmatchedErrors.length > 0){
        alert(unmatchedErrors.join("\n"));
    }
}

// 개별 필드 오류 제거
function clearFieldError(input){
    input.classList.remove("invalid");

    input.closest(".modal-field")
        ?.querySelector(".field-error")
        ?.remove();
}

// 전체 필드 오류 제거
function clearFieldErrors(){
    const container = document.getElementById("modalFields");

    container.querySelectorAll(".invalid").forEach(input => {
        clearFieldError(input);
    });
}

function closeModal() {
    document.getElementById("modal").hidden = true;
    modalSubmitHandler = null;
}


document.addEventListener("DOMContentLoaded", () => {

    const form = document.getElementById("modalForm");
    const modal = document.getElementById("modal");

    if (!form || !modal) return;

    form.noValidate = true;

    const saveBtn = document.getElementById("modalSave");
    const cancelBtn = document.getElementById("modalCancel");

    cancelBtn.addEventListener("click", closeModal);

    form.addEventListener("submit", async event => {

        event.preventDefault();

        if (saveBtn.disabled || typeof modalSubmitHandler !== "function") {
            return;
        }

        clearFieldErrors();

        const data = Object.fromEntries(new FormData(form));

        form.querySelectorAll('input[type="checkbox"]').forEach(input => {

            data[input.name] = input.checked;
        });

        cancelBtn.disabled = true;

        try {

            await withPendingButton(saveBtn, async () => {

                await modalSubmitHandler(data);

                closeModal();

            }, "저장 중...");

        } catch (error) {

            if (error.name === "SessionExpiredError") {
                return;
            }

            if (error.errors && Object.keys(error.errors).length > 0) {

                showFieldErrors(error.errors);

            } else {

                alert(error.message);
            }

        } finally {

            cancelBtn.disabled = false;
        }
    });
});