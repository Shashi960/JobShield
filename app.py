from flask import Flask, render_template, request, redirect, url_for, session
from risk_analyzer import analyze_job_text
import database

app = Flask(__name__)
# Secret key needed for secure client-side session cookies
app.secret_key = "jobshield-interim-demo-secret-key-2026"

# Maximum number of free analyses allowed for unregistered guests
GUEST_FREE_CHECK_LIMIT = 2

# Initialize local SQLite database tables on app start
database.init_db()


def get_current_user():
    """Returns the currently logged-in user dictionary from session, or None."""
    return session.get("user")


def get_guest_checks_remaining(current_user):
    """
    Returns the number of free checks remaining for a guest.
    Returns None if user is signed in (unlimited access).
    """
    if current_user:
        return None
    used = session.get("guest_scan_count", 0)
    return max(0, GUEST_FREE_CHECK_LIMIT - used)


@app.route("/", methods=["GET"])
def index():
    """Renders the main page with an empty form and recent history."""
    current_user = get_current_user()
    user_id = current_user["id"] if current_user else None
    history = database.get_recent_analyses(user_id=user_id, limit=6)
    checks_left = get_guest_checks_remaining(current_user)
    
    return render_template(
        "index.html",
        result=None,
        job_text="",
        error_message=None,
        limit_reached=False,
        checks_remaining=checks_left,
        history=history,
        user=current_user
    )


@app.route("/analyze", methods=["POST"])
def analyze():
    """
    Receives job advertisement text from the form,
    validates it, enforces the 2-free-check limit for guests,
    passes it through the risk analyzer, logs to history,
    and renders the results.
    """
    current_user = get_current_user()
    user_id = current_user["id"] if current_user else None
    history = database.get_recent_analyses(user_id=user_id, limit=6)
    checks_left = get_guest_checks_remaining(current_user)

    job_text = request.form.get("job_text", "").strip()

    # 1. Handle empty or whitespace-only input cleanly
    if not job_text:
        return render_template(
            "index.html",
            result=None,
            job_text="",
            error_message="Please enter or paste job advertisement text before clicking Analyze.",
            limit_reached=False,
            checks_remaining=checks_left,
            history=history,
            user=current_user
        )

    # 2. Length safety check (prevent excessive payloads)
    if len(job_text) > 100000:
        return render_template(
            "index.html",
            result=None,
            job_text=job_text[:2000],
            error_message="The submitted advertisement text is too large (maximum 100,000 characters). Please provide a concise job posting excerpt.",
            limit_reached=False,
            checks_remaining=checks_left,
            history=history,
            user=current_user
        )

    # 3. Check guest trial limit (Only 2 free checks for unregistered guests)
    if not current_user:
        used_scans = session.get("guest_scan_count", 0)
        if used_scans >= GUEST_FREE_CHECK_LIMIT:
            # Free trial exhausted -> prompt to sign in or register
            return render_template(
                "index.html",
                result=None,
                job_text=job_text,
                error_message=None,
                limit_reached=True,
                checks_remaining=0,
                history=history,
                user=None
            )
        # Increment guest scan counter
        session["guest_scan_count"] = used_scans + 1
        checks_left = GUEST_FREE_CHECK_LIMIT - session["guest_scan_count"]

    # 4. Run the rule-based risk evaluation
    result = analyze_job_text(job_text)

    # 5. Save record to SQLite history (linked to user if logged in)
    database.save_analysis(
        text=job_text,
        score=result["score"],
        category=result["category"],
        category_slug=result["category_slug"],
        indicator_count=len(result["findings"]),
        user_id=user_id
    )

    # Refresh history to include the latest analysis
    updated_history = database.get_recent_analyses(user_id=user_id, limit=6)

    # Render template with analysis results, retained text, updated counter and history
    return render_template(
        "index.html",
        result=result,
        job_text=job_text,
        error_message=None,
        limit_reached=False,
        checks_remaining=checks_left,
        history=updated_history,
        user=current_user
    )


# -----------------------------------------------------------------------------
# User Authentication Routes (Login, Register, Logout)
# -----------------------------------------------------------------------------

@app.route("/register", methods=["GET", "POST"])
def register():
    """Allows a new candidate or evaluator to register an account."""
    if request.method == "POST":
        username = request.form.get("username", "").strip()
        password = request.form.get("password", "")

        success, message = database.create_user(username, password)
        if success:
            # Automatically log the user in after successful registration
            user = database.authenticate_user(username, password)
            if user:
                session["user"] = user
            return redirect(url_for("index"))
        else:
            return render_template("register.html", error_message=message)

    return render_template("register.html", error_message=None)


@app.route("/login", methods=["GET", "POST"])
def login():
    """Authenticates an existing user."""
    if request.method == "POST":
        username = request.form.get("username", "").strip()
        password = request.form.get("password", "")

        user = database.authenticate_user(username, password)
        if user:
            session["user"] = user
            return redirect(url_for("index"))
        else:
            return render_template(
                "login.html",
                error_message="Invalid username or password. Please try again."
            )

    return render_template("login.html", error_message=None)


@app.route("/logout", methods=["GET"])
def logout():
    """Clears the session and redirects to the homepage."""
    session.pop("user", None)
    return redirect(url_for("index"))


if __name__ == "__main__":
    app.run(debug=True, port=5000)
