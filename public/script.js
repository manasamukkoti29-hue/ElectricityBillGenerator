
const form = document.querySelector("form");

form.addEventListener("submit", function(event) {

    const previous = Number(
        document.querySelector('[name="previousReading"]').value
    );

    const current = Number(
        document.querySelector('[name="currentReading"]').value
    );

    if (current < previous) {

        alert("Current reading cannot be less than previous reading!");

        event.preventDefault();
    }

});
