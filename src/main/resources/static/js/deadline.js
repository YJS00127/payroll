async function loadDeadline(){
    const response = await fetch(`/api/deadline`);
    const listData = await response.json();
}