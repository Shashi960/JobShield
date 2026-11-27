/*
 * JobShield — Client-Side Scripts (Java Spring Boot Version)
 * Handles sample text loading, form validation, AJAX fetch requests,
 * tab view switching (Analyze vs. History), and dynamic DOM rendering.
 */

// Preset samples representing distinct risk levels for evaluation & demonstration
const SAMPLES = {
    legitimate: `Position: Junior Python / Java Developer
Company: Apex Innovations Pvt. Ltd.
Location: Bengaluru (Hybrid)

About the Role:
We are seeking a motivated developer to join our backend engineering team. You will assist in writing REST APIs, working with databases, and collaborating in agile sprints.

Requirements:
- Bachelor's degree in Computer Science, MCA, or related discipline.
- Familiarity with Java, Spring Boot or Python, and SQL.
- Basic understanding of Git version control.

Selection Process:
1. Online technical coding test.
2. Technical interview with engineering leads.
3. HR discussion.

To apply, visit our careers portal at https://careers.apexinnovations.example.com. Apex Innovations does not charge any application or interview fees.`,

    moderate: `URGENT HIRING: Data Entry Operator & Back Office Executive!
Part-time / Work from home available. Earn Rs. 25,000 to Rs. 40,000 per month.
Only 5 seats left for this week's batch! Offer valid today only!

No prior experience or technical skills required. Flexible working hours (2-3 hours daily).
Candidates must have their own laptop and internet connection.

Immediate joining today!
Do not apply on job portals. Contact our HR manager exclusively via WhatsApp only at +91-9876543210 or msg me on Telegram @FastJobRecruiter.
Send your resume to quickhire101@gmail.com immediately to reserve your seat.`,

    high_risk: `CONFIRMED SELECTION NOTICE — Direct Appointment Letter!

Dear Candidate,
Congratulations! You have been selected for the post of Assistant Manager (Operations) with a guaranteed placement package of 6.5 LPA without interview.

Due to company policy and equipment dispatch, candidates must transfer a refundable security deposit of Rs. 4,500 for the company laptop and ID card kit before joining. In addition, a mandatory registration fee of Rs. 1,200 must be paid upfront.

Offer expires in 2 hours. Transfer money within 2 hours to avoid seat cancellation.
After making payment, send your bank account password and OTP to hr-onboarding@yahoo.com so our accounts department can verify salary credit link.`
};

document.addEventListener("DOMContentLoaded", () => {
    // Form and Text Input Elements
    const jobTextArea = document.getElementById("job_text");
    const sampleButtons = document.querySelectorAll(".btn-sample");
    const clearBtn = document.getElementById("clear-btn");
    const form = document.getElementById("job-form");
    const analyzeBtn = document.getElementById("analyze-btn");
    const alertBanner = document.getElementById("alert-banner");
    const alertMessage = document.getElementById("alert-message");
    const resultsCard = document.getElementById("results-card");
    const authNav = document.getElementById("auth-nav");
    const quotaBadge = document.getElementById("quota-badge");
    const limitBanner = document.getElementById("limit-banner");

    // Top Tabs & Views
    const tabAnalyze = document.getElementById("tab-analyze");
    const tabHistory = document.getElementById("tab-history");
    const tabHistoryBadge = document.getElementById("tab-history-badge");
    const viewAnalyze = document.getElementById("view-analyze");
    const viewHistory = document.getElementById("view-history");

    // History View Specific Elements
    const historyTbody = document.getElementById("history-tbody");
    const historyTableWrapper = document.getElementById("history-table-wrapper");
    const historyEmpty = document.getElementById("history-empty");
    const historyGuestLock = document.getElementById("history-guest-lock");
    const historyStats = document.getElementById("history-stats");
    const statTotal = document.getElementById("stat-total");
    const statHigh = document.getElementById("stat-high");
    const statMed = document.getElementById("stat-med");
    const statLow = document.getElementById("stat-low");
    const refreshHistoryBtn = document.getElementById("refresh-history-btn");
    const newAnalysisBtn = document.getElementById("new-analysis-btn");
    const emptyAnalyzeBtn = document.getElementById("empty-analyze-btn");
    const gotoHistoryBtn = document.getElementById("goto-history-btn");
    const historySaveNotification = document.getElementById("history-save-notification");

    let currentUser = null;

    // Initialize Page State
    checkAuthStatus();
    setupTabNavigation();
    setupInputModesAndUploads();
    setupReportExportActions();

    // -------------------------------------------------------------
    // Tab Navigation Management (Analyze vs. History at Top)
    // -------------------------------------------------------------
    function setupTabNavigation() {
        if (tabAnalyze) {
            tabAnalyze.addEventListener("click", () => switchTab("analyze"));
        }
        if (tabHistory) {
            tabHistory.addEventListener("click", () => switchTab("history"));
        }
        if (newAnalysisBtn) {
            newAnalysisBtn.addEventListener("click", () => {
                switchTab("analyze");
                if (jobTextArea) jobTextArea.focus();
            });
        }
        if (emptyAnalyzeBtn) {
            emptyAnalyzeBtn.addEventListener("click", () => {
                switchTab("analyze");
                if (jobTextArea) jobTextArea.focus();
            });
        }
        if (refreshHistoryBtn) {
            refreshHistoryBtn.addEventListener("click", () => {
                refreshHistoryBtn.textContent = "↻ Loading...";
                loadUserHistory().finally(() => {
                    refreshHistoryBtn.textContent = "↻ Refresh";
                });
            });
        }
        if (gotoHistoryBtn) {
            gotoHistoryBtn.addEventListener("click", () => {
                switchTab("history");
            });
        }
    }

    function switchTab(viewName) {
        if (viewName === "history") {
            tabAnalyze.classList.remove("active");
            tabHistory.classList.add("active");
            viewAnalyze.style.display = "none";
            viewHistory.style.display = "block";
            loadUserHistory();
            window.scrollTo({ top: 0, behavior: "smooth" });
        } else {
            tabHistory.classList.remove("active");
            tabAnalyze.classList.add("active");
            viewHistory.style.display = "none";
            viewAnalyze.style.display = "block";
        }
    }

    // -------------------------------------------------------------
    // Authentication & Quota Management
    // -------------------------------------------------------------
    async function checkAuthStatus() {
        try {
            const res = await fetch("/api/auth/me");
            const data = await res.json();
            if (data.authenticated) {
                currentUser = data;
                renderAuthenticatedNav(data.username);
                // Preload history count for the tab badge
                loadUserHistory();
            } else {
                currentUser = null;
                await renderGuestNav();
            }
        } catch (e) {
            console.error("Auth status check failed:", e);
        }
    }

    function renderAuthenticatedNav(username) {
        authNav.innerHTML = `
            <span class="user-greeting">Signed in as: <strong>${escapeHtml(username)}</strong></span>
            <button id="logout-btn" class="nav-btn nav-btn-outline" style="cursor: pointer;">Sign Out</button>
        `;
        document.getElementById("logout-btn").addEventListener("click", async () => {
            await fetch("/api/auth/logout", { method: "POST" });
            window.location.reload();
        });

        quotaBadge.className = "quota-badge quota-unlimited";
        quotaBadge.textContent = "Unlimited Checks (Logged In)";
        limitBanner.style.display = "none";
    }

    async function renderGuestNav() {
        authNav.innerHTML = `
            <a href="/login.html" class="nav-btn nav-btn-outline">Sign In</a>
            <a href="/register.html" class="nav-btn nav-btn-primary">Register</a>
        `;
        try {
            const qRes = await fetch("/api/quota");
            const qData = await qRes.json();
            updateGuestQuotaBadge(qData.checks_remaining);
        } catch (e) {
            console.error("Quota fetch failed:", e);
        }
    }

    function updateGuestQuotaBadge(remaining) {
        if (remaining === null || remaining === undefined) return;
        if (remaining <= 0) {
            quotaBadge.className = "quota-badge quota-exhausted";
            quotaBadge.innerHTML = "Free Trial: <strong>0</strong> of 2 free checks left";
        } else {
            quotaBadge.className = "quota-badge quota-active";
            quotaBadge.innerHTML = `Free Trial: <strong>${remaining}</strong> of 2 free checks left`;
        }
    }

    // -------------------------------------------------------------
    // History Persistence & Table Rendering
    // -------------------------------------------------------------
    async function loadUserHistory() {
        if (!currentUser) {
            if (historyGuestLock) historyGuestLock.style.display = "block";
            if (historyTableWrapper) historyTableWrapper.style.display = "none";
            if (historyEmpty) historyEmpty.style.display = "none";
            if (historyStats) historyStats.style.display = "none";
            if (tabHistoryBadge) tabHistoryBadge.style.display = "none";
            return;
        }

        if (historyGuestLock) historyGuestLock.style.display = "none";

        try {
            const res = await fetch("/api/history");
            const history = await res.json();

            if (Array.isArray(history) && history.length > 0) {
                renderHistoryTable(history);
                updateHistoryStats(history);
                if (historyTableWrapper) historyTableWrapper.style.display = "block";
                if (historyStats) historyStats.style.display = "grid";
                if (historyEmpty) historyEmpty.style.display = "none";

                if (tabHistoryBadge) {
                    tabHistoryBadge.textContent = history.length;
                    tabHistoryBadge.style.display = "inline-block";
                }
            } else {
                if (historyTableWrapper) historyTableWrapper.style.display = "none";
                if (historyStats) historyStats.style.display = "none";
                if (historyEmpty) historyEmpty.style.display = "block";
                if (tabHistoryBadge) tabHistoryBadge.style.display = "none";
            }
        } catch (e) {
            console.error("History fetch failed:", e);
        }
    }

    function updateHistoryStats(items) {
        if (!statTotal) return;
        const total = items.length;
        const high = items.filter((x) => x.score >= 50).length;
        const med = items.filter((x) => x.score >= 25 && x.score < 50).length;
        const low = items.filter((x) => x.score < 25).length;

        statTotal.textContent = total;
        statHigh.textContent = high;
        statMed.textContent = med;
        statLow.textContent = low;
    }

    function renderHistoryTable(items) {
        if (!historyTbody) return;
        historyTbody.innerHTML = "";
        items.forEach((item) => {
            const tr = document.createElement("tr");

            // Format date string nicely
            let formattedTime = "--:--";
            if (item.createdAt) {
                // If ISO-8601 string: 2026-11-03T09:25:00
                const parts = item.createdAt.split("T");
                if (parts.length === 2) {
                    const datePart = parts[0];
                    const timePart = parts[1].substring(0, 5);
                    formattedTime = `${datePart} ${timePart}`;
                } else {
                    formattedTime = item.createdAt.substring(0, 16);
                }
            }

            tr.innerHTML = `
                <td class="history-time">${escapeHtml(formattedTime)}</td>
                <td class="history-snippet">${escapeHtml(item.snippet)}</td>
                <td class="history-score-cell"><strong>${item.score}</strong>/100</td>
                <td>
                    <span class="history-badge history-badge-${escapeHtml(item.categorySlug)}">
                        ${escapeHtml(item.category)}
                    </span>
                </td>
                <td class="history-flags-cell">${item.indicatorCount} flag${item.indicatorCount === 1 ? "" : "s"}</td>
            `;
            historyTbody.appendChild(tr);
        });
    }

    // -------------------------------------------------------------
    // Preset Demo Buttons & Clear
    // -------------------------------------------------------------
    sampleButtons.forEach((btn) => {
        btn.addEventListener("click", () => {
            const sampleType = btn.getAttribute("data-sample");
            if (SAMPLES[sampleType] && jobTextArea) {
                jobTextArea.value = SAMPLES[sampleType];
                hideAlert();
                jobTextArea.focus();
            }
        });
    });

    if (clearBtn) {
        clearBtn.addEventListener("click", () => {
            jobTextArea.value = "";
            hideAlert();
            resultsCard.style.display = "none";
        });
    }

    function showAlert(msg) {
        alertMessage.textContent = msg;
        alertBanner.style.display = "block";
        alertBanner.scrollIntoView({ behavior: "smooth" });
    }

    function hideAlert() {
        alertBanner.style.display = "none";
    }

    // -------------------------------------------------------------
    // Handle Form Submit via Fetch API (AJAX to Spring Boot REST)
    // -------------------------------------------------------------
    if (form) {
        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            hideAlert();

            const text = jobTextArea.value.trim();
            if (!text) {
                showAlert("Please enter or paste job advertisement text before clicking Analyze.");
                return;
            }

            analyzeBtn.disabled = true;
            analyzeBtn.textContent = "Analyzing Indicators...";

            try {
                const response = await fetch("/api/analyze", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ job_text: text })
                });

                const data = await response.json();

                if (!response.ok) {
                    if (data.limit_reached) {
                        limitBanner.style.display = "block";
                        resultsCard.style.display = "none";
                        updateGuestQuotaBadge(0);
                        limitBanner.scrollIntoView({ behavior: "smooth" });
                    } else {
                        showAlert(data.error || "An error occurred while analyzing the job posting.");
                    }
                    return;
                }

                // Successful analysis
                limitBanner.style.display = "none";
                if (!currentUser) {
                    updateGuestQuotaBadge(data.checks_remaining);
                }

                // Render Results
                renderResults(data);

                // Refresh personal history if user is logged in
                if (currentUser) {
                    loadUserHistory();
                }

            } catch (err) {
                showAlert("Could not connect to the JobShield server. Please ensure the backend is running.");
            } finally {
                analyzeBtn.disabled = false;
                analyzeBtn.textContent = "Analyze Advertisement";
            }
        });
    }

    function renderResults(result) {
        // Update Score Badge
        const scoreBadge = document.getElementById("score-badge");
        scoreBadge.className = "score-badge risk-" + result.categorySlug;
        document.getElementById("score-number").textContent = result.score;
        document.getElementById("score-label").textContent = result.category;

        // Update Summary & Recommendation
        document.getElementById("category-heading").textContent = "Risk Classification: " + result.category;
        document.getElementById("summary-text").textContent = result.summary;
        document.getElementById("recommendation-text").textContent = result.recommendation;
        document.getElementById("info-score-title").textContent = "The Risk Score (" + result.score + "/100)";

        // Show History Save Notification if user is logged in
        if (historySaveNotification) {
            historySaveNotification.style.display = currentUser ? "inline-flex" : "none";
        }

        // Update Findings
        const findingsList = document.getElementById("findings-list");
        const noFindingsBox = document.getElementById("no-findings-box");
        const findingsTitle = document.getElementById("findings-title");

        findingsList.innerHTML = "";
        findingsTitle.textContent = "Detected Indicators (" + result.findings.length + ")";

        if (result.findings.length === 0) {
            noFindingsBox.style.display = "block";
        } else {
            noFindingsBox.style.display = "none";
            result.findings.forEach((item) => {
                const li = document.createElement("li");
                li.className = "finding-item risk-border-" + item.severity;
                li.innerHTML = `
                    <div class="finding-header">
                        <span class="indicator-name">${escapeHtml(item.name)}</span>
                        <span class="badge badge-${escapeHtml(item.severity)}">${capitalize(item.severity)} Severity (+${item.weight} pts)</span>
                    </div>
                    <p class="indicator-desc">${escapeHtml(item.description)}</p>
                    <div class="evidence-box">
                        <span class="evidence-label">Matched Evidence:</span>
                        <code>${escapeHtml(item.matchedText)}</code>
                    </div>
                `;
                findingsList.appendChild(li);
            });
        }

        // Show results and scroll smoothly into view
        resultsCard.style.display = "block";
        resultsCard.scrollIntoView({ behavior: "smooth" });
    }

    function escapeHtml(str) {
        if (!str) return "";
        return str
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#039;");
    }

    function capitalize(str) {
        if (!str) return "";
        return str.charAt(0).toUpperCase() + str.slice(1);
    }

    // -------------------------------------------------------------
    // Input Modes (Text vs PDF vs Screenshot) & File Handlers
    // -------------------------------------------------------------
    function setupInputModesAndUploads() {
        const modeTextBtn = document.getElementById("mode-text-btn");
        const modePdfBtn = document.getElementById("mode-pdf-btn");
        const modeScreenshotBtn = document.getElementById("mode-screenshot-btn");

        const panelPdf = document.getElementById("panel-pdf");
        const panelScreenshot = document.getElementById("panel-screenshot");
        const samplesToolbar = document.getElementById("samples-toolbar");
        const extractedBadge = document.getElementById("extracted-badge");
        const extractedBadgeText = document.getElementById("extracted-badge-text");

        // PDF elements
        const pdfDropzone = document.getElementById("pdf-dropzone");
        const pdfFileInput = document.getElementById("pdf-file-input");
        const pdfBrowseBtn = document.getElementById("pdf-browse-btn");
        const pdfStatus = document.getElementById("pdf-status");
        const pdfStatusText = document.getElementById("pdf-status-text");

        // Screenshot elements
        const screenshotDropzone = document.getElementById("screenshot-dropzone");
        const screenshotFileInput = document.getElementById("screenshot-file-input");
        const screenshotBrowseBtn = document.getElementById("screenshot-browse-btn");
        const screenshotPreviewContainer = document.getElementById("screenshot-preview-container");
        const screenshotPreviewImg = document.getElementById("screenshot-preview-img");
        const removePreviewBtn = document.getElementById("remove-preview-btn");
        const ocrStatus = document.getElementById("ocr-status");
        const ocrStatusText = document.getElementById("ocr-status-text");

        function switchInputMode(mode) {
            [modeTextBtn, modePdfBtn, modeScreenshotBtn].forEach(b => b && b.classList.remove("active"));

            if (mode === "pdf") {
                if (modePdfBtn) modePdfBtn.classList.add("active");
                if (panelPdf) panelPdf.style.display = "block";
                if (panelScreenshot) panelScreenshot.style.display = "none";
                if (samplesToolbar) samplesToolbar.style.display = "none";
            } else if (mode === "screenshot") {
                if (modeScreenshotBtn) modeScreenshotBtn.classList.add("active");
                if (panelPdf) panelPdf.style.display = "none";
                if (panelScreenshot) panelScreenshot.style.display = "block";
                if (samplesToolbar) samplesToolbar.style.display = "none";
            } else {
                if (modeTextBtn) modeTextBtn.classList.add("active");
                if (panelPdf) panelPdf.style.display = "none";
                if (panelScreenshot) panelScreenshot.style.display = "none";
                if (samplesToolbar) samplesToolbar.style.display = "flex";
            }
        }

        if (modeTextBtn) modeTextBtn.addEventListener("click", () => switchInputMode("text"));
        if (modePdfBtn) modePdfBtn.addEventListener("click", () => switchInputMode("pdf"));
        if (modeScreenshotBtn) modeScreenshotBtn.addEventListener("click", () => switchInputMode("screenshot"));

        // PDF Upload & Extraction
        if (pdfBrowseBtn && pdfFileInput) {
            pdfBrowseBtn.addEventListener("click", () => pdfFileInput.click());
            pdfFileInput.addEventListener("change", (e) => {
                if (e.target.files && e.target.files[0]) {
                    handlePdfFile(e.target.files[0]);
                }
            });
        }

        if (pdfDropzone) {
            ["dragenter", "dragover"].forEach(eventName => {
                pdfDropzone.addEventListener(eventName, (e) => {
                    e.preventDefault();
                    pdfDropzone.classList.add("dragover");
                });
            });
            ["dragleave", "drop"].forEach(eventName => {
                pdfDropzone.addEventListener(eventName, (e) => {
                    e.preventDefault();
                    pdfDropzone.classList.remove("dragover");
                });
            });
            pdfDropzone.addEventListener("drop", (e) => {
                if (e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files[0]) {
                    handlePdfFile(e.dataTransfer.files[0]);
                }
            });
        }

        async function handlePdfFile(file) {
            if (!file.name.toLowerCase().endsWith(".pdf")) {
                showAlert("Please upload a file with .pdf extension.");
                return;
            }

            hideAlert();
            if (pdfStatus) {
                pdfStatus.style.display = "inline-flex";
                if (pdfStatusText) pdfStatusText.textContent = `Extracting text from ${file.name} using Apache PDFBox...`;
            }

            const formData = new FormData();
            formData.append("file", file);

            try {
                const res = await fetch("/api/extract-pdf", {
                    method: "POST",
                    body: formData
                });
                const data = await res.json();

                if (!res.ok || !data.success) {
                    showAlert(data.error || "Could not extract text from PDF.");
                    return;
                }

                jobTextArea.value = data.text;
                if (extractedBadge && extractedBadgeText) {
                    extractedBadgeText.textContent = `Extracted ${data.char_count} characters from "${file.name}". Text loaded below — click Analyze Advertisement!`;
                    extractedBadge.style.display = "flex";
                }

                switchInputMode("text");
                jobTextArea.focus();
                jobTextArea.scrollIntoView({ behavior: "smooth" });
            } catch (err) {
                showAlert("Error connecting to server to parse PDF document.");
            } finally {
                if (pdfStatus) pdfStatus.style.display = "none";
                if (pdfFileInput) pdfFileInput.value = "";
            }
        }

        // Screenshot Upload & OCR Extraction
        if (screenshotBrowseBtn && screenshotFileInput) {
            screenshotBrowseBtn.addEventListener("click", () => screenshotFileInput.click());
            screenshotFileInput.addEventListener("change", (e) => {
                if (e.target.files && e.target.files[0]) {
                    handleScreenshotFile(e.target.files[0]);
                }
            });
        }

        if (screenshotDropzone) {
            ["dragenter", "dragover"].forEach(eventName => {
                screenshotDropzone.addEventListener(eventName, (e) => {
                    e.preventDefault();
                    screenshotDropzone.classList.add("dragover");
                });
            });
            ["dragleave", "drop"].forEach(eventName => {
                screenshotDropzone.addEventListener(eventName, (e) => {
                    e.preventDefault();
                    screenshotDropzone.classList.remove("dragover");
                });
            });
            screenshotDropzone.addEventListener("drop", (e) => {
                if (e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files[0]) {
                    handleScreenshotFile(e.dataTransfer.files[0]);
                }
            });
        }

        // Clipboard Paste Listener (Ctrl + V anywhere to extract screenshot)
        window.addEventListener("paste", (e) => {
            const items = (e.clipboardData || e.originalEvent.clipboardData).items;
            for (let i = 0; i < items.length; i++) {
                if (items[i].type.indexOf("image") !== -1) {
                    const blob = items[i].getAsFile();
                    switchInputMode("screenshot");
                    handleScreenshotFile(blob);
                    break;
                }
            }
        });

        if (removePreviewBtn) {
            removePreviewBtn.addEventListener("click", () => {
                if (screenshotPreviewContainer) screenshotPreviewContainer.style.display = "none";
                if (screenshotPreviewImg) screenshotPreviewImg.src = "";
            });
        }

        async function handleScreenshotFile(file) {
            hideAlert();

            // Preview thumbnail
            const reader = new FileReader();
            reader.onload = (e) => {
                if (screenshotPreviewImg && screenshotPreviewContainer) {
                    screenshotPreviewImg.src = e.target.result;
                    screenshotPreviewContainer.style.display = "inline-block";
                }
            };
            reader.readAsDataURL(file);

            if (ocrStatus) {
                ocrStatus.style.display = "inline-flex";
                if (ocrStatusText) ocrStatusText.textContent = "Scanning screenshot for recruitment text via OCR...";
            }

            try {
                // Ensure Tesseract.js is loaded
                if (typeof Tesseract === "undefined") {
                    await loadScript("https://cdn.jsdelivr.net/npm/tesseract.js@5/dist/tesseract.min.js");
                }

                const worker = await Tesseract.createWorker("eng");
                const ret = await worker.recognize(file);
                await worker.terminate();

                const text = ret.data.text.trim();
                if (!text) {
                    showAlert("OCR completed but could not detect readable English text in the screenshot.");
                    return;
                }

                jobTextArea.value = text;
                if (extractedBadge && extractedBadgeText) {
                    extractedBadgeText.textContent = `Extracted ${text.length} characters from screenshot via OCR. Review text below and click Analyze!`;
                    extractedBadge.style.display = "flex";
                }

                switchInputMode("text");
                jobTextArea.focus();
                jobTextArea.scrollIntoView({ behavior: "smooth" });
            } catch (err) {
                showAlert("OCR scan failed or was interrupted: " + err.message);
            } finally {
                if (ocrStatus) ocrStatus.style.display = "none";
                if (screenshotFileInput) screenshotFileInput.value = "";
            }
        }
    }

    // -------------------------------------------------------------
    // Export Actions (PDF Report & Screenshot Download)
    // -------------------------------------------------------------
    function setupReportExportActions() {
        const downloadPdfBtn = document.getElementById("download-pdf-btn");
        const downloadScreenshotBtn = document.getElementById("download-screenshot-btn");

        // 1. Download PDF Report (Uses clean print-to-PDF stylesheet)
        if (downloadPdfBtn) {
            downloadPdfBtn.addEventListener("click", () => {
                window.print();
            });
        }

        // 2. Save as Image Screenshot (Captures results-card using html2canvas)
        if (downloadScreenshotBtn) {
            downloadScreenshotBtn.addEventListener("click", async () => {
                const target = document.getElementById("results-card");
                if (!target || target.style.display === "none") {
                    showAlert("Please analyze a job advertisement before saving a screenshot.");
                    return;
                }

                const origText = downloadScreenshotBtn.innerHTML;
                downloadScreenshotBtn.innerHTML = "<span>📸 Capturing...</span>";
                downloadScreenshotBtn.disabled = true;

                try {
                    if (typeof html2canvas === "undefined") {
                        await loadScript("https://cdn.jsdelivr.net/npm/html2canvas@1.4.1/dist/html2canvas.min.js");
                    }

                    const canvas = await html2canvas(target, {
                        scale: 2,
                        useCORS: true,
                        backgroundColor: "#ffffff"
                    });

                    const link = document.createElement("a");
                    link.download = `JobShield_Verification_Report_${Date.now()}.png`;
                    link.href = canvas.toDataURL("image/png");
                    link.click();
                } catch (err) {
                    showAlert("Could not generate screenshot: " + err.message);
                } finally {
                    downloadScreenshotBtn.innerHTML = origText;
                    downloadScreenshotBtn.disabled = false;
                }
            });
        }
    }

    // Helper: Dynamic script loader for on-demand libraries
    function loadScript(src) {
        return new Promise((resolve, reject) => {
            if (document.querySelector(`script[src="${src}"]`)) {
                resolve();
                return;
            }
            const s = document.createElement("script");
            s.src = src;
            s.onload = () => resolve();
            s.onerror = () => reject(new Error(`Failed to load script ${src}`));
            document.head.appendChild(s);
        });
    }
});
