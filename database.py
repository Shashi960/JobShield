"""
database.py — SQLite storage for JobShield users and analysis history.

Uses Python standard library 'sqlite3' and 'werkzeug.security' for password hashing.
"""

import sqlite3
import os
from typing import List, Dict, Any, Optional, Tuple
from werkzeug.security import generate_password_hash, check_password_hash

DB_FILE = os.path.join(os.path.dirname(__file__), "jobshield.db")


def get_connection():
    """Returns a SQLite connection with row factory configured."""
    conn = sqlite3.connect(DB_FILE)
    conn.row_factory = sqlite3.Row
    return conn


def init_db():
    """Initializes the SQLite database tables if not present."""
    try:
        with get_connection() as conn:
            cursor = conn.cursor()
            
            # Users table
            cursor.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT UNIQUE NOT NULL,
                    password_hash TEXT NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
            """)

            # Analysis history table
            cursor.execute("""
                CREATE TABLE IF NOT EXISTS analysis_history (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    snippet TEXT NOT NULL,
                    score INTEGER NOT NULL,
                    category TEXT NOT NULL,
                    category_slug TEXT NOT NULL,
                    indicator_count INTEGER NOT NULL,
                    FOREIGN KEY (user_id) REFERENCES users (id)
                )
            """)

            # Safely check if user_id column exists in existing analysis_history table
            cursor.execute("PRAGMA table_info(analysis_history)")
            columns = [row["name"] for row in cursor.fetchall()]
            if "user_id" not in columns:
                cursor.execute("ALTER TABLE analysis_history ADD COLUMN user_id INTEGER REFERENCES users(id)")

            conn.commit()
    except Exception as e:
        print(f"[Warning] Failed to initialize database: {e}")


def create_user(username: str, password: str) -> Tuple[bool, str]:
    """
    Registers a new user with a hashed password.
    Returns (True, "Success message") or (False, "Error message").
    """
    username = username.strip()
    if not username or len(username) < 3:
        return False, "Username must be at least 3 characters long."
    if not password or len(password) < 4:
        return False, "Password must be at least 4 characters long."

    password_hash = generate_password_hash(password)

    try:
        with get_connection() as conn:
            cursor = conn.cursor()
            cursor.execute(
                "INSERT INTO users (username, password_hash) VALUES (?, ?)",
                (username, password_hash)
            )
            conn.commit()
            return True, "Account registered successfully."
    except sqlite3.IntegrityError:
        return False, "That username is already taken. Please choose another."
    except Exception as e:
        return False, f"Registration error: {e}"


def authenticate_user(username: str, password: str) -> Optional[Dict[str, Any]]:
    """
    Verifies user credentials.
    Returns user dict on success, None on failure.
    """
    username = username.strip()
    try:
        with get_connection() as conn:
            cursor = conn.cursor()
            cursor.execute(
                "SELECT id, username, password_hash FROM users WHERE LOWER(username) = LOWER(?)",
                (username,)
            )
            row = cursor.fetchone()
            if row and check_password_hash(row["password_hash"], password):
                return {"id": row["id"], "username": row["username"]}
            return None
    except Exception as e:
        print(f"[Warning] Authentication error: {e}")
        return None


def save_analysis(
    text: str, 
    score: int, 
    category: str, 
    category_slug: str, 
    indicator_count: int,
    user_id: Optional[int] = None
) -> bool:
    """
    Saves an analysis record to the database, optionally linking to a logged-in user.
    """
    try:
        clean_text = " ".join(text.split())
        snippet = clean_text[:80] + ("..." if len(clean_text) > 80 else "")

        with get_connection() as conn:
            cursor = conn.cursor()
            cursor.execute("""
                INSERT INTO analysis_history (user_id, snippet, score, category, category_slug, indicator_count)
                VALUES (?, ?, ?, ?, ?, ?)
            """, (user_id, snippet, score, category, category_slug, indicator_count))
            conn.commit()
            return True
    except Exception as e:
        print(f"[Warning] Could not save analysis to history: {e}")
        return False


def get_recent_analyses(user_id: Optional[int] = None, limit: int = 8) -> List[Dict[str, Any]]:
    """
    Retrieves the most recent analysis entries.
    If user_id is provided, filters by that user.
    Otherwise, returns global recent analyses.
    """
    try:
        with get_connection() as conn:
            cursor = conn.cursor()
            if user_id is not None:
                cursor.execute("""
                    SELECT id, created_at, snippet, score, category, category_slug, indicator_count
                    FROM analysis_history
                    WHERE user_id = ?
                    ORDER BY id DESC
                    LIMIT ?
                """, (user_id, limit))
            else:
                cursor.execute("""
                    SELECT id, created_at, snippet, score, category, category_slug, indicator_count
                    FROM analysis_history
                    ORDER BY id DESC
                    LIMIT ?
                """, (limit,))
            rows = cursor.fetchall()
            return [dict(row) for row in rows]
    except Exception as e:
        print(f"[Warning] Could not retrieve analysis history: {e}")
        return []
