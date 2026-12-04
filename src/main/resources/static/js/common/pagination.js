function createPagination(pageData, onPageChange) {
    const pagination = document.querySelector(".pagination");

    if(pageData.totalPages === 0){
        pagination.innerHTML = "";
        return;
    }

    pagination.innerHTML = "";

    const currentPage = pageData.number;
    const totalPages = pageData.totalPages;
    const pageGroupSize = 10;
    const currentPageGroup = Math.floor(currentPage/pageGroupSize);
    const totalPageGroup = Math.floor(totalPages/pageGroupSize);

    if(totalPages === 1) return;

    const startPage = Math.floor(currentPage / pageGroupSize) * pageGroupSize;
    const endPage = Math.min(startPage + pageGroupSize, totalPages);

    function addButton(text, page, disabled = false, active = false){
        const button = document.createElement("button");

        button.type = "button";
        button.textContent = text;
        button.disabled = disabled;

        if(active) {
            button.classList.add("active");
        }

        button.addEventListener("click", () => {
            onPageChange(page);
        });

        pagination.appendChild(button);
    }

    addButton("<<",   Math.max(0, startPage - pageGroupSize), currentPage === 0);
    addButton("<", currentPage - 1, currentPage === 0);

    for(let i = startPage; i < endPage; i++){
        addButton(i + 1, i, false, i === currentPage);
    }

    addButton(">", currentPage + 1, currentPage === (totalPages -1));
    addButton(">>",  Math.min(endPage, totalPages - 1), currentPage === totalPages-1);
}