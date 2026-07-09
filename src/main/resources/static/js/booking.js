const paymentMethod = document.querySelector("#paymentMethod");
const addressField = document.querySelector("#addressField");
const selectedCount = document.querySelector("#selectedCount");
const seatInputs = document.querySelectorAll(".seat input[type='checkbox']");

function refreshPaymentUi() {
    if (!paymentMethod || !addressField) return;
    addressField.style.display = paymentMethod.value === "CASH" ? "grid" : "none";
}

function refreshSeatCount() {
    if (!selectedCount) return;
    selectedCount.textContent = [...seatInputs].filter(input => input.checked).length;
}

paymentMethod?.addEventListener("change", refreshPaymentUi);
seatInputs.forEach(input => input.addEventListener("change", refreshSeatCount));
refreshPaymentUi();
refreshSeatCount();
