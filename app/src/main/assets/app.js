
const pageTitle = document.getElementById("pageTitle");
const pageDescription = document.getElementById("pageDescription");
const container = document.getElementById("fileList");

const descriptions = {
    Home: "Your file manager and office workspace.",
    Files: "Browse and manage your files.",
    Tools: "Document and media tools.",
    Documents: "Your documents.",
    Images: "Your images.",
    Videos: "Your videos.",
    Audio: "Your audio files.",
    Archives: "ZIP, RAR, 7Z and TAR archives.",
    "AI Assistant": "Online and offline AI workspace.",
    Settings: "Customize Office Assistant."
};

function openPage(page) {
    pageTitle.textContent = page;
    pageDescription.textContent =
        descriptions[page] || "Office Assistant";

    document.querySelectorAll("nav button").forEach(button => {
        button.classList.toggle("active",
            button.dataset.page === page);
    });

    if (page === "Files" && window.Android) {
        Android.listFiles();
    }
}

document.querySelectorAll("[data-page]").forEach(button => {
    button.addEventListener("click", () =>
        openPage(button.dataset.page));
});

document.getElementById("themeButton").addEventListener("click", () => {
    document.body.classList.toggle("dark");
});

document.getElementById("openFolder").addEventListener("click", () => {
    Android.chooseFolder();
});
document.getElementById("openFile").addEventListener("click", () => {
    Android.chooseFile();
});

function folderSelected() {
    openPage("Files");
    Android.listFiles();
}

function loadFiles() {
    Android.listFiles();
}

function showFiles(files) {
    container.replaceChildren();

    const toolbar = document.createElement("div");
    toolbar.className = "file-toolbar";

    const create = document.createElement("button");
    create.textContent = "+ New folder";
    create.onclick = () => {
        const name = prompt("Folder name:");
        if (name) Android.createFolder(name);
    };

    const root = document.createElement("button");
    root.textContent = "Home folder";
    root.onclick = () => Android.goToRoot();

    toolbar.append(create, root);
    container.append(toolbar);

    if (!files.length) {
        const empty = document.createElement("p");
        empty.textContent = "This folder is empty.";
        container.append(empty);
        return;
    }

    files.forEach(file => {
        const row = document.createElement("div");
        row.className = "file-item";

        const open = document.createElement("button");
        open.className = "file-open";
        open.textContent =
            (file.directory ? "📁 " : "📄 ") + file.name;

        open.onclick = () => {
            if (file.directory) {
                Android.navigateFolder(file.name);
            } else {
                Android.openFile(file.uri);
            }
        };

        const rename = document.createElement("button");
        rename.textContent = "Rename";
        rename.onclick = () => {
            const name = prompt("New name:", file.name);
            if (name) Android.renameFile(file.name, name);
        };

        const remove = document.createElement("button");
        remove.textContent = "Delete";
        remove.onclick = () => {
            if (confirm("Delete " + file.name + "?")) {
                Android.deleteFile(file.name);
            }
        };

        row.append(open, rename, remove);
        container.append(row);
    });
}
function showPreview(uri, mime, name) {
    const preview = document.getElementById("mediaPreview");
    const content = document.getElementById("previewContent");
    const title = document.getElementById("previewTitle");

    if (!preview || !content || !title) return;

    title.textContent = name;
    content.replaceChildren();

    let media;

    if (mime.startsWith("image/")) {
        media = document.createElement("img");
        media.style.maxWidth = "100%";
        media.style.maxHeight = "60vh";
    } else if (mime.startsWith("video/")) {
        media = document.createElement("video");
        media.controls = true;
        media.style.maxWidth = "100%";
    } else if (mime.startsWith("audio/")) {
        media = document.createElement("audio");
        media.controls = true;
        media.style.width = "100%";
    } else {
        return;
    }

    media.src = "https://officeassistant.local/media";
    content.appendChild(media);
    preview.hidden = false;
    preview.scrollIntoView({ behavior: "smooth" });
}

function closePreview() {
    const preview = document.getElementById("mediaPreview");
    const content = document.getElementById("previewContent");

    content.replaceChildren();
    preview.hidden = true;
}
