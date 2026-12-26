import io
import json
import re
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path
from unittest import mock

import ai_checks

JAVA = "src/main/kotlin/app/together/api/A.kt"
REVIEWED = "## Reviews\n| Round | Commit | Verdict | New findings | Still open |\n|---|---|---|---|---|\n| 1 | a1b2c3d | PASS | 0 | 0 |\n\n| Skill | Verdict | Why |\n|---|---|---|\n" + "".join(
    f"| {skill} | PASS | Every case was run and the result was right. |\n" for skill in ("design", "test", "tosspaper-testing", "frontend-dev-deploy", "customer-docs"))
BASE = {"pr-body", "design", "security", "review"}
STAGE = BASE | {"tosspaper-testing"}
CODE = STAGE | {"build", "test"}

PROOF = """```http
GET /v1/quotes/42
```

```http
HTTP/1.1 403 Forbidden

{"message":"Email not verified"}
```"""


class Rules(unittest.TestCase):
    def reasons(self, name, line="x", sign="+"):
        config, rules = ai_checks.load_rules()
        return ai_checks.triggered(config, rules, "fix: x", [{"filename": name, "status": "modified", "patch": f"{sign}{line}"}])

    def test_each_change_calls_for_its_skills(self):
        cases = [
            (JAVA, "x", CODE),
            (JAVA, "  launch { sweep() }", CODE | {"sre-monitoring"}),
            (JAVA, "  val client = HttpClient(CIO)", CODE | {"sre-monitoring"}),
            (JAVA, "  val slots = Semaphore(4)", CODE | {"sre-monitoring"}),
            ("src/main/resources/db/migration/V1__a.sql", "x", STAGE | {"build"}),
            ("Dockerfile", "x", STAGE),
            ("shared/build.gradle.kts", "x", BASE | {"build", "test"}),
            ("shared/src/commonTest/kotlin/ATest.kt", "x", BASE),
            (".github/workflows/deploy.yml", "  env: x", BASE | {"sre-canarying-releases"}),
            (".github/workflows/build.yml", "runs-on: ubuntu-latest", BASE),
            ("gradle/libs.versions.toml", "x", BASE | {"build"}),
            ("gradle.lockfile", "x", BASE | {"build"}),
            ("gradle/verification-metadata.xml", "x", BASE | {"build"}),
            ("scripts/a.py", "x", BASE | {"test"}),
            ("src/test/kotlin/ATest.kt", "post(", BASE),
            ("docs/a.md", "x", {"pr-body"}),
            ("README.md", "x", {"pr-body"}),
            (".specs/a/requirements.md", "x", BASE),
            ("specs/openapi.yaml", "x", BASE - {"design"}),
            ("specs/openapi.yaml", "  /v1/invites:", BASE - {"design"}),
        ]
        for name, line, expected in cases:
            with self.subTest(name=name, line=line):
                self.assertEqual(expected, set(self.reasons(name, line)))

    def test_skipping_on_a_billing_file_asks_the_user(self):
        config, rules = ai_checks.load_rules()
        for path, risky in [("src/main/kotlin/app/BillingRoutes.kt", True), ("src/main/kotlin/app/PaymentService.kt", True), ("scripts/check-coverage.sh", False),
                            ("src/main/resources/db/migration/V1__couples.sql", True), ("src/main/kotlin/app/Couples.kt", False)]:
            with self.subTest(path=path):
                self.assertEqual(risky, bool(re.search(config["risky_paths"], path)))
        body = f"## Skills\n{ai_checks.TEMPLATE}\n| build | w | Not used: a rename |"
        file = {"filename": "src/main/kotlin/app/billing/Plans.kt", "status": "modified", "patch": "+x"}
        _, findings = ai_checks.check(config, rules, "fix: x", body, [file])
        self.assertIn("ASK", [finding.verdict for finding in findings if finding.skill == "build"])

    def test_only_a_high_stakes_skip_asks_the_user(self):
        config, rules = ai_checks.load_rules()
        for path, skill, expected in [("src/main/kotlin/app/A.kt", "tosspaper-testing", "REVIEW"), ("src/main/kotlin/app/A.kt", "design", "REVIEW"), ("src/main/kotlin/app/A.kt", "security", "ASK"),
                                      ("src/main/kotlin/app/A.kt", "review", "ASK"), ("docs/a.md", "pr-body", "ASK"),
                                      ("src/main/kotlin/app/billing/Prices.kt", "tosspaper-testing", "ASK"), ("src/main/kotlin/app/payment/A.kt", "tosspaper-testing", "ASK")]:
            with self.subTest(path=path, skill=skill):
                body = f"## Skills\n{ai_checks.TEMPLATE}\n| {skill} | w | Not used: a renamed label |\n\n{REVIEWED}"
                _, findings = ai_checks.check(config, rules, "fix: x", body, [{"filename": path, "status": "modified", "patch": "+x"}])
                self.assertEqual([expected], [finding.verdict for finding in findings if finding.skill == skill])

    def verdict(self, name, skill, body):
        config, rules = ai_checks.load_rules()
        text = f"## Skills\n{ai_checks.TEMPLATE}\n| {skill} | w | Used: cases |\n\n{body}\n{REVIEWED}"
        _, findings = ai_checks.check(config, rules, "fix: x", text, [{"filename": name, "status": "modified", "patch": "+x"}])
        return next(finding.verdict for finding in findings if finding.skill == skill)

    def test_used_on_stage_is_checked_against_the_stage_section(self):
        cases = [
            ("| 1 | 200 | PASS |", "OK"),
            ("| 1 | email not verified: 403 | PASS |", "OK"),
            ("Not deployed yet.", "MISSING"),
            ("Not deployed yet. Screenshots from a local build.\n| 1 | PASS |", "MISSING"),
            ("Overall: waiting on the user for S-3.\n### 1. Filters: PASS\n| 1 | PASS |", "MISSING"),
            ("**Waiting on the user:** S-3\n| 1 | PASS |", "MISSING"),
            ("Pending the stage deploy.", "MISSING"),
            ("Not yet on stage. To record: S-1", "MISSING"),
            ("To record after deploy.", "MISSING"),
            ("Not deployed to stage.", "MISSING"),
            ("S-6 FAILS", "MISSING"),
            ("| 1 | 500 | FAIL: 500 |", "MISSING"),
            ("| 1 | 500 | **FAIL** |", "MISSING"),
            ("| 1 | 500 | ❌ FAIL |", "MISSING"),
            ("- Case 1: FAIL", "MISSING"),
            ("| 1 | 500 | FAIL, fixed after the run |", "MISSING"),
            ("", "MISSING"),
            ("### QF-2: A buyer whose email is not verified is refused\nThe answer says the email is not verified.", "OK"),
            (f"### QF-2: A buyer is refused\n{PROOF}\n\n```\nResult: FAIL\n```", "OK"),
            ("### S-6: Decline a quote: FAIL", "MISSING"),
            ("### S-6: Decline a quote\nS-6 FAILS with a 500.", "MISSING"),
            ("### S-6: Decline a quote\nResult: FAIL, the price changed.", "MISSING"),
            ("### S-6: Decline a quote\n#### S-9: FAIL", "MISSING"),
            ("### S-6: Decline a quote\n| 1 | 500 | FAIL |", "MISSING"),
            ("### S-6: Decline a quote\nNot verified on stage yet.", "MISSING"),
            ("### S-6: Decline a quote\nNo API call: not deployed yet.", "MISSING"),
            ("### S-6: Not verified", "MISSING"),
            ("| # | Case | Result |\n|---|---|---|\n| 1 | sends | Failed |", "MISSING"),
            ("| # | Case | Result |\n|---|---|---|\n| 1 | Failed payments are retried | PASS |", "OK"),
            ("| # | Case | Result |\n|---|---|---|\n| 1 | sends | 4 PASS / 1 unrelated FAIL |", "MISSING"),
            ("| # | Case | Result |\n|---|---|---|\n| 1 | sends | PASS |\n| 2 | locks | ERROR |", "MISSING"),
            ("| # | Case | Result |\n|---|---|---|\n| 1 | sends | PASS |\n| 2 | locks |  |", "MISSING"),
            ("| # | Case | Result |\n|---|---|---|\n| 1 | sends | PASS |\n| 2 | locks | Failed |", "MISSING"),
            ("| # | Case | Result |\n|---|---|---|\n| 1 | sends | PASS |\n| 2 | locks | NOT TESTED: no phone |", "OK"),
            ("| # | Case | Result |\n|---|---|---|\n| 1 | sends | Passed |", "OK"),
        ]
        for body, expected in cases:
            with self.subTest(body=body):
                self.assertEqual(expected, self.verdict(JAVA, "tosspaper-testing", f"## Staging verification\n{body}"))

    def test_a_script_needs_a_tests_report_with_no_failure(self):
        for body, expected in [("## Tests\n| Test | Result |\n|---|---|\n| a | PASS |", "OK"), ("## Tests\n| Test | Result |\n|---|---|\n| a | FAIL |", "MISSING"), ("", "MISSING"),
                               ("## Tests\n| Test | Result |\n|---|---|\n| a | Failed: 2 of 9 |", "MISSING"), ("## Tests\nTests ran.", "MISSING"),
                               ("## Tests\n| Test | Outcome |\n|---|---|\n| a | FAIL |", "MISSING"), ("## Tests\n| Test | Result |\n|---|---|\n| a | 57 passed, 2 FAILED |", "MISSING"),
                               ("## Tests\n| Test | What it proves | Result |\n|---|---|---|\n| a | Failed payments are retried | PASS |", "OK")]:
            with self.subTest(body=body):
                self.assertEqual(expected, self.verdict("scripts/a.py", "test", body))

    def test_each_part_of_the_description_is_checked(self):
        rows = "\n".join(f"| {skill} | w | Used: {'1 round, PASS' if skill == 'review' else 'cases'} |" for skill in ("design", "test", "tosspaper-testing", "review"))
        good = (f"Design: #12\n\n## Skills\n{ai_checks.TEMPLATE}\n{rows}\n\n## Requirements\n| ID | Requirement | Status |\n|---|---|---|\n"
                "| QF-2 | locked | PASS |\n\n## Tests\n| Test | What it proves | Result |\n|---|---|---|\n| a | b | PASS |\n\n## Staging verification\n"
                f"| 1 | 200 | PASS |\n\n### QF-2: A buyer whose email is not verified is refused\n{PROOF}\n\n{REVIEWED}\n| Entry | Verdict | Why |\n|---|---|---|\n| QF-2 | PASS | I sent the call and it was refused. |\n| a | PASS | I ran the test and it passed. |\n| 1 | PASS | I sent the call and it answered. |")
        config, rules = ai_checks.load_rules()

        def verdicts(text):
            _, findings = ai_checks.check(config, rules, "fix: x", text, [{"filename": JAVA, "status": "modified", "patch": "+x"}])
            return {finding.skill: finding.verdict for finding in findings}
        self.assertEqual({"OK"}, {verdicts(good)[skill] for skill in ("design", "test", "tosspaper-testing", "review")})
        for skill, old, new in [("design", "Design: #12", ""), ("test", "| a | b | PASS |", "| a | b | FAIL |"), ("test", "## Tests", "## Checks"),
                                ("tosspaper-testing", "| 200 | PASS |", "| 500 | FAIL |"), ("review", "| Round |", "| Turn |"), ("review", "| QF-2 | PASS |", "| QF-2 | FAIL |")]:
            with self.subTest(skill=skill, new=new):
                self.assertEqual("MISSING", verdicts(good.replace(old, new))[skill])

    def run_check(self, body, name, draft=False):
        with tempfile.TemporaryDirectory() as folder:
            paths = [Path(folder) / name for name in ("event", "files", "html", "artifact")]
            paths[0].write_text(json.dumps({"pull_request": {"title": "x", "body": body, "head": {"sha": "a1b2c3d4"}, "draft": draft}}))
            paths[1].write_text(json.dumps([{"filename": name, "status": "modified", "patch": "+x"}]))
            paths[2].write_text("")
            with mock.patch.dict("os.environ", GITHUB_STEP_SUMMARY=str(Path(folder) / "summary")), redirect_stdout(io.StringIO()) as out:
                return ai_checks.main(*map(str, paths)), out.getvalue(), paths[3].exists()

    def test_skipping_the_deploy_does_not_skip_the_requirement_or_its_proof(self):
        skipped = f"## Skills\n{ai_checks.TEMPLATE}\n| tosspaper-testing | w | Not used: tried against a stand-in |\n\n## Requirements\n"
        met = "| ID | Requirement | Result |\n|---|---|---|\n| QF-2 | The app shall lock a sent quote. | PASS |\n\n"
        for text, gap in [("None apply: one message is reworded.", "needs a table with the ID"), (met, "add the API request and its response for QF-2"), (f"{met}## Staging verification\n### QF-2: The quote locks\nNo API call: nothing the API answers changes.", "")]:
            with self.subTest(text=text):
                _, out, _ = self.run_check(skipped + text, JAVA)
                self.assertIn(f"Requirements met: {gap}" if gap else "| Requirements met | ✅ OK |", out.replace("## Requirements needs", "needs"))

    def test_a_deploy_the_author_chose_to_use_shows_its_proof(self):
        body = f"## Skills\n{ai_checks.TEMPLATE}\n| tosspaper-testing | w | Used: tried it |\n\n## Requirements\n| ID | Result |\n|---|---|\n| QF-2 | PASS |"
        self.assertIn("add the API request and its response for QF-2", self.run_check(body, "scripts/a.py")[1])

    def test_a_gap_fails_the_check_and_only_warns_on_a_draft(self):
        for draft, code, level in [(False, 1, "error"), (True, 0, "warning")]:
            with self.subTest(draft=draft):
                failed, out, published = self.run_check("## Skills\n| a |", JAVA, draft)
                self.assertEqual((code, True), (failed, published))
                self.assertIn(f"::{level} title=ai-checks::pr-body: no row", out)
                self.assertIn(f"::{level} title=ai-checks::Bugs: no result", out)

    def test_a_spec_passes_with_its_own_skills_and_checks(self):
        config, _ = ai_checks.load_rules()
        skills = "".join(f"| {skill} | w | Used: {'1 round, PASS' if skill == 'review' else 'the agreed plan'} |\n" for skill in sorted(BASE))
        reviewed = REVIEWED + "| pr-body | PASS | Every sentence was plain and easy to follow. |\n| security | PASS | Every connection was listed with how it is kept safe. |\n"
        results = "\n| Check | Result | Detail |\n|---|---|---|\n" + "".join(
            f"| {name} | {'PASS' if name in config['checks']['a spec'] else 'not applicable'} | documents only |\n" for name in config["checks"]["all"])
        body = f"## Skills\n{ai_checks.TEMPLATE}\n{skills}\n{reviewed}{results}"
        self.assertEqual([], re.findall("::error.*", self.run_check(body, ".specs/x/decisions.md")[1]))
        self.assertIn("Security: the result is FAIL", self.run_check(body.replace("| Security | PASS", "| Security | FAIL"), ".specs/x/decisions.md")[1])
        failed, out, _ = self.run_check(body.replace("a1b2c3d", "e5f6a7b"), ".specs/x/decisions.md")
        self.assertEqual((1, ["::error title=ai-checks::Latest commit: the last round must review the latest commit, a1b2c3d, but round 1 says e5f6a7b: run one more"]), (failed, re.findall("::error.*", out)))


if __name__ == "__main__":
    unittest.main()
