"""
test_jobshield.py — Automated Test Suite for JobShield Day 2 Demonstration

Validates all core testing scenarios:
1. No obvious configured warning signs (Genuine Ad)
2. Registration fee request
3. Guaranteed placement claim
4. Multiple warning signs (Compound scam)
5. Empty / whitespace-only input
6. User authentication & personal history persistence
"""

import sys
import time
import app
import database
import risk_analyzer


def run_tests():
    print("=" * 70)
    print("JobShield — Automated Test Suite Execution")
    print("=" * 70)

    client = app.app.test_client()
    passed_count = 0
    total_tests = 7

    # -------------------------------------------------------------------------
    # Test Case 1: No obvious configured warning signs (Genuine Tech Job)
    # -------------------------------------------------------------------------
    print("\n[Test Case 1] Advertisement with no configured warning signs:")
    ad_clean = """
    Position: Software Engineer
    Company: TechCorp Solutions Ltd.
    Location: Pune, India
    
    Responsibilities:
    - Build and maintain backend services using Python and PostgreSQL.
    - Write unit tests and participate in code reviews.
    
    Requirements:
    - MCA or B.Tech degree with strong problem solving skills.
    - Experience with Git, Linux, and REST APIs.
    
    Please apply via our official portal at careers.techcorp.example.com.
    """
    res1 = risk_analyzer.analyze_job_text(ad_clean)
    print(f"  Formula check: Expected Score = 0 | Calculated Score = {res1['score']}")
    print(f"  Category: Expected = 'Low Risk' | Actual = '{res1['category']}'")
    print(f"  Indicators matched: {len(res1['findings'])}")

    assert res1["score"] == 0, "Score must be 0 for clean ad"
    assert res1["category"] == "Low Risk", "Category must be Low Risk"
    assert len(res1["findings"]) == 0, "Findings list must be empty"
    print("  -> Result: PASSED")
    passed_count += 1

    # -------------------------------------------------------------------------
    # Test Case 2: Advertisement requesting registration fee
    # -------------------------------------------------------------------------
    print("\n[Test Case 2] Advertisement requesting registration fee:")
    ad_fee = """
    Immediate Opening for Customer Support Executive.
    Candidate must pay a mandatory registration fee of Rs. 1,500 for interview badge
    and documentation processing prior to onboarding.
    """
    res2 = risk_analyzer.analyze_job_text(ad_fee)
    print(f"  Formula check: Expected Score = 30 | Calculated Score = {res2['score']}")
    print(f"  Category: Expected = 'Needs Verification' | Actual = '{res2['category']}'")
    print(f"  Matched Indicator: {res2['findings'][0]['name']}")
    print(f"  Evidence snippet: {res2['findings'][0]['matched_text']}")

    assert res2["score"] == 30, "Registration fee rule weight is 30"
    assert res2["category"] == "Needs Verification", "Score 30 falls in 25-49 range"
    assert any(f["id"] == "upfront_payment" for f in res2["findings"])
    print("  -> Result: PASSED")
    passed_count += 1

    # -------------------------------------------------------------------------
    # Test Case 3: Advertisement containing a guaranteed-placement claim
    # -------------------------------------------------------------------------
    print("\n[Test Case 3] Advertisement containing guaranteed-placement claim:")
    ad_guaranteed = """
    We offer 100% guaranteed placement in top MNCs. Direct joining letter without interview.
    Freshers welcome to join our fast-track executive programme.
    """
    res3 = risk_analyzer.analyze_job_text(ad_guaranteed)
    print(f"  Formula check: Expected Score = 20 | Calculated Score = {res3['score']}")
    print(f"  Category: Expected = 'Low Risk' (Threshold < 25) | Actual = '{res3['category']}'")
    print(f"  Matched Indicator: {res3['findings'][0]['name']}")
    print(f"  Evidence snippet: {res3['findings'][0]['matched_text']}")

    assert res3["score"] == 20, "Guaranteed placement rule weight is 20"
    assert res3["category"] == "Low Risk", "Score 20 is strictly < 25 threshold"
    assert any(f["id"] == "guaranteed_placement" for f in res3["findings"])
    print("  -> Result: PASSED")
    passed_count += 1

    # -------------------------------------------------------------------------
    # Test Case 4: Compound advertisement with multiple warning signs
    # -------------------------------------------------------------------------
    print("\n[Test Case 4] Advertisement containing multiple compound warning signs:")
    ad_compound = """
    URGENT NOTICE: Direct selection appointment letter issued.
    Guaranteed placement for Operations Manager.
    A refundable security deposit of Rs. 5,000 is required for laptop allocation.
    Also, pay registration fee of Rs. 1,000 today.
    Offer expires in 2 hours! Transfer money within 2 hours to avoid rejection.
    Share your bank account password and OTP with hr@yahoo.com to link payroll.
    """
    res4 = risk_analyzer.analyze_job_text(ad_compound)
    print(f"  Formula check: Raw Sum = 120 | Capped Expected = 100 | Actual = {res4['score']}")
    print(f"  Category: Expected = 'High Verification Risk' | Actual = '{res4['category']}'")
    print(f"  Indicators matched ({len(res4['findings'])}):")
    for f in res4["findings"]:
        print(f"    - {f['name']} (+{f['weight']} pts)")

    assert res4["score"] == 100, "Score must be capped at 100"
    assert res4["category"] == "High Verification Risk", "Score >= 50 is High Verification Risk"
    assert len(res4["findings"]) >= 4, "Should detect multiple compound red flags"
    print("  -> Result: PASSED")
    passed_count += 1

    # -------------------------------------------------------------------------
    # Test Case 5: Empty or whitespace-only input (End-to-End HTTP test)
    # -------------------------------------------------------------------------
    print("\n[Test Case 5] Empty / invalid input through web interface:")
    resp_empty = client.post("/analyze", data={"job_text": "   \n\t  "})
    html_empty = resp_empty.data.decode("utf-8")
    
    assert resp_empty.status_code == 200, "Should return 200 with form re-rendered"
    assert "Please enter or paste job advertisement text" in html_empty
    assert "Assessment Results" not in html_empty
    print("  Web Server Response: Gracefully rejected with alert banner")
    print("  -> Result: PASSED")
    passed_count += 1

    # -------------------------------------------------------------------------
    # Test Case 6: User Authentication & Personal History Persistence
    # -------------------------------------------------------------------------
    print("\n[Test Case 6] User Authentication (Registration, Login, History Isolation):")
    test_user = f"mcastudent_{int(time.time())}"
    # Register user
    r_reg = client.post("/register", data={"username": test_user, "password": "securepassword123"}, follow_redirects=True)
    assert r_reg.status_code == 200
    assert test_user in r_reg.data.decode("utf-8")
    print(f"  - Registered '{test_user}' and verified active session")

    # Analyze as logged in user
    r_ad = client.post("/analyze", data={"job_text": "Urgent joining. Pay Rs 2000 registration fee."}, follow_redirects=True)
    assert r_ad.status_code == 200
    assert "Your Saved Verification History" in r_ad.data.decode("utf-8")
    print("  - Conducted analysis; verified personal history binding")

    # Logout
    r_out = client.get("/logout", follow_redirects=True)
    assert "Sign In" in r_out.data.decode("utf-8")
    print("  - Successfully logged out")
    print("  -> Result: PASSED")
    passed_count += 1

    # -------------------------------------------------------------------------
    # Test Case 7: 2-Free-Check Limit for Unregistered Guests
    # -------------------------------------------------------------------------
    print("\n[Test Case 7] 2-Free-Check Limit Enforcement for Guests:")
    guest_client = app.app.test_client()
    
    # Check 1
    g1 = guest_client.post("/analyze", data={"job_text": "Software Job 1"}, follow_redirects=True)
    assert "Assessment Results" in g1.data.decode("utf-8")
    print("  - Guest check 1: Allowed")

    # Check 2
    g2 = guest_client.post("/analyze", data={"job_text": "Software Job 2"}, follow_redirects=True)
    assert "Assessment Results" in g2.data.decode("utf-8")
    print("  - Guest check 2: Allowed")

    # Check 3 (Limit reached)
    g3 = guest_client.post("/analyze", data={"job_text": "Software Job 3"}, follow_redirects=True)
    assert "Free Checks Limit Reached" in g3.data.decode("utf-8")
    assert "Assessment Results" not in g3.data.decode("utf-8")
    print("  - Guest check 3: Blocked with sign-in prompt")
    print("  -> Result: PASSED")
    passed_count += 1

    # -------------------------------------------------------------------------
    # Summary
    # -------------------------------------------------------------------------
    print("\n" + "=" * 70)
    print(f"TEST SUITE COMPLETE: {passed_count}/{total_tests} Tests Passed.")
    print("=" * 70)


if __name__ == "__main__":
    run_tests()
