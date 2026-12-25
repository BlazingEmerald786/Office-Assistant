
const pageTitle = document.getElementById("pageTitle");
const pageDescription = document.getElementById("pageDescription");

const descriptions = {
    "Home": "Your file manager and office workspace.",
    "Files": "Browse files and folders on your device.",
    "Tools": "Document, PDF and media tools.",
    "Documents": "Your documents.",
    "Images": "Your images.",
    "Videos": "Your videos.",
    "Audio": "Your audio files.",
    "Archives": "ZIP, RAR, 7Z and TAR archives.",
    "AI Assistant": "Online and offline AI workspace.",
    "Settings": "Customize Office Assistant."
};

function openPage(page) {
    pageTitle.textContent = page;
    pageDescription.textContent =
        descriptions[page] || "Office Assistant";

    document.querySelectorAll("nav button").forEach(button => {
        button.classList.toggle(
            "active", button.dataset.page === page
        );
    });

    if (page === "Files") loadFiles();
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
    if (window.Android) Android.chooseFolder();
});

function folderSelected() {
    loadFiles();
    openPage("Files");
}

function loadFiles() {
    if (window.Android) Android.listFiles();
}

function showFiles(files) {
    const container = document.getElementById("fileList");
    if (!container) return;

    container.replaceChildren();

    if (!files.length) {
        container.textContent = "This folder is empty.";
        return;
    }

    files.forEach(file => {
        const item = document.createElement("button");
        item.className = "file-item";

        const icon = document.createElement("span");
        icon.textContent = file.directory ? "📁" : "📄";

        const name = document.createElement("span");
        name.textContent = file.name || "Unnamed file";

        item.append(icon, name);

        item.addEventListener("click", () => {
            if (file.directory) {
                item.textContent =
                    "Subfolder browsing will be added next.";
            } else {
                Android.openFile(file.uri);
            }
        });

        container.appendChild(item);
    });
}
