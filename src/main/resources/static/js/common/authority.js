let currentRole = null;

async function loadAuthority(){
    const response = await fetch(`/api/user/account/role`);

    if(!response.ok){
        throw new Error("사용자 권한 조회에 실패했습니다");
    }

    currentRole = await response.text();

    applyAuthority();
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

document.addEventListener("DOMContentLoaded", loadAuthority);