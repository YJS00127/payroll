let currentRole = null;

async function loadAuthority(){
    const response = await apiFetch(`/api/user/account/role`);

    if(!response.ok){
        throw new Error("사용자 권한 조회에 실패했습니다");
    }

    currentRole = await response.text();

    applyAuthority();
    applyTabAuthority();
}

function applyAuthority(){
    document.querySelectorAll("[data-roles]")
        .forEach(element => {
            const roles = element.dataset.roles.split(",");

            element.classList.toggle("authorized", hasAuthority(roles));
        });
}

function hasAuthority(roles){
    return roles.includes(currentRole)
}

function applyTabAuthority(){
    const activeTab = document.querySelector(".tab-button.active")

    if(!activeTab) return;

    if(!activeTab.dataset.roles || activeTab.classList.contains("authorized")) return;

    const availableTab = document.querySelector(".tab-button:not([data-roles]), .tab-button.authorized");

    if(availableTab){
        availableTab.click();
    }
}

document.addEventListener("DOMContentLoaded", loadAuthority);