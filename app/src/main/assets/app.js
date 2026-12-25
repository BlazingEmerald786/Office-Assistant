
const pageTitle = document.getElementById("pageTitle");
const pageDescription = document.getElementById("pageDescription");

const descriptions = {
    "Home": "Your file manager and office workspace.",
    "Files": "Browse files and folders on your device.",
    "Tools": "Document, PDF and media tools.",
    "Documents": "Find and manage your documents.",
    "Images": "Browse your image collection.",
    "Videos": "Browse your video collection.",
    "Audio": "Browse your audio collection.",
    "Archives": "Manage ZIP, RAR, 7Z and TAR archives.",
    "AI Assistant": "Online and offline AI workspace.",
    "Settings": "Customize your Office Assistant."
};

function openPage(page) {
    pageTitle.textContent = page;
    pageDescription.textContent =
        descriptions[page] || "Office Assistant";

    document.querySelectorAll("nav button").forEach(button => {
        button.classList.toggle(
            "active",
            button.dataset.page === page
        );
    });
}

document.querySelectorAll("[data-page]").forEach(button => {
    button.addEventListener("click", () => {
        openPage(button.dataset.page);
    });
});

document.getElementById("themeButton").addEventListener("click", () => {
    document.body.classList.toggle("dark");
});

document.getElementById("openFolder").addEventListener("click", () => {
    if (window.Android && Android.chooseFolder) {
        Android.chooseFolder();
    } else {
        alert("Folder access is available in the Android app.");
    }
});
