/*
 * JobShield — Client-Side Scripts
 * Handles sample text loading, form validation, and UI enhancements.
 */

// Preset samples representing distinct risk levels for evaluation & demonstration
const SAMPLES = {
    legitimate: `Position: Junior Python Developer
Company: Apex Innovations Pvt. Ltd.
Location: Bengaluru (Hybrid)

About the Role:
We are seeking a motivated Junior Python Developer to join our backend engineering team. You will assist in writing REST APIs, working with PostgreSQL databases, and collaborating in agile sprints.

Requirements:
- Bachelor's degree in Computer Science, MCA, or related discipline.
- Familiarity with Python, Flask or Django, and SQL.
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
    const jobTextArea = document.getElementById("job_text");
    const sampleButtons = document.querySelectorAll(".btn-sample");

    // Add click event to each sample button
    sampleButtons.forEach((btn) => {
        btn.addEventListener("click", () => {
            const sampleType = btn.getAttribute("data-sample");
            if (SAMPLES[sampleType] && jobTextArea) {
                jobTextArea.value = SAMPLES[sampleType];
                jobTextArea.focus();
            }
        });
    });

    // Form submission validation
    const form = document.getElementById("job-form");
    if (form) {
        form.addEventListener("submit", (e) => {
            if (!jobTextArea.value.trim()) {
                e.preventDefault();
                alert("Please paste or type job advertisement text before analyzing.");
                jobTextArea.focus();
            }
        });
    }

    // Auto-scroll to results or limit banner if present on page load
    const limitBanner = document.getElementById("limit-banner");
    const resultsSection = document.getElementById("results");
    
    if (limitBanner) {
        limitBanner.scrollIntoView({ behavior: "smooth" });
    } else if (resultsSection) {
        resultsSection.scrollIntoView({ behavior: "smooth" });
    }
});
