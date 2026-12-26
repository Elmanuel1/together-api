"""The fixes made in this repository to the copy of tosspaper's check."""
import io
import json
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path
from unittest import mock

import ai_checks
import pr_body

KT = "src/main/kotlin/app/together/api/A.kt"


class Fixes(unittest.TestCase):

    def detail(self, skill, body, name=KT):
        config, rules = ai_checks.load_rules()
        _, findings = ai_checks.check(config, rules, "x", body, [{"filename": name, "status": "modified", "patch": "+x"}])
        return next(finding.detail for finding in findings if finding.skill == skill)

    def test_a_tests_table_where_nothing_passed_proves_nothing(self):
        rows = f"## Skills\n{ai_checks.TEMPLATE}\n| test | w | Used: cases |\n\n## Tests\n| Test | What it proves | Result |\n|---|---|---|\n"
        none = "says used, but ## Tests does not show a pass"
        self.assertEqual(none, self.detail("test", rows + "| a | b | NOT TESTED: no phone |\n| c | d | NOT RUN |"))
        self.assertNotEqual(none, self.detail("test", rows + "| a | b | NOT TESTED: no phone |\n| c | d | PASS |"))

    def run_check(self, body):
        with tempfile.TemporaryDirectory() as folder:
            paths = [Path(folder) / name for name in ("event", "files", "html", "artifact")]
            paths[0].write_text(json.dumps({"pull_request": {"title": "x", "body": body, "head": {"sha": "a1b2c3d4"}, "draft": False}}))
            paths[1].write_text(json.dumps([{"filename": KT, "status": "modified", "patch": "+x"}]))
            paths[2].write_text("")
            with mock.patch.dict("os.environ", GITHUB_STEP_SUMMARY=str(Path(folder) / "summary")), redirect_stdout(io.StringIO()) as out:
                ai_checks.main(*map(str, paths))
                return out.getvalue()

    def test_a_skipped_review_asks_for_no_review_checks(self):
        out = self.run_check(f"## Skills\n{ai_checks.TEMPLATE}\n| review | w | Not used: a one-word fix |")
        self.assertIn("review: skipping this needs the user", out)
        self.assertNotIn("Bugs: no result", out)
        self.assertIn("Bugs: no result", self.run_check(f"## Skills\n{ai_checks.TEMPLATE}\n| review | w | Used: |"))

    def test_a_skipped_review_with_the_users_ok_asks_no_reviewer_why(self):
        body = f"## Skills\n{ai_checks.TEMPLATE}\n| review | w | Not used: a typo (user OK 2026-12-26) |\n| pr-body | w | Used: this |"
        self.assertNotIn("pr-body: the reviewer has not said why", self.run_check(body))

    def test_a_heading_inside_a_code_block_does_not_end_the_section(self):
        body = "## Staging verification\n```bash\n## seed data\npsql -c 'select 1'\n```\n| Case | Result |\n|---|---|\n| refund | FAIL |\n\n## Next\nx"
        text = pr_body.section(body, "Staging verification")
        self.assertIn("| refund | FAIL |", text)
        self.assertNotIn("## Next", text)
        self.assertTrue(text.startswith("\n```bash\n## seed data"))
        for fence, close in (("~~~", "~~~"), ("``` bash", "```"), ("````sql", "````")):
            other = body.replace("```bash", fence, 1).replace("```\n| Case", close + "\n| Case", 1)
            self.assertIn("| refund | FAIL |", pr_body.section(other, "Staging verification"), fence)

    def test_a_block_can_show_another_block(self):
        import evidence
        for outer in ("````", "~~~"):
            body = f"## Staging verification\n{outer}markdown\nExample:\n```\n## Next\n```\n{outer}\n| Case | Result |\n|---|---|\n| refund | FAIL |\n\n## Next\nx"
            self.assertIn("| refund | FAIL |", pr_body.section(body, "Staging verification"), outer)
        self.assertNotIn("## Next", pr_body.section("## A\n```\n~~~\n## Next\n```\nend\n## Next\n", "A").split("end")[1])
        shown = evidence.show("before\n````\n```\ninner\n```\n````\nafter", [])
        self.assertEqual(1, shown.count("<pre>"))
        self.assertIn("inner", shown.split("<pre>")[1])
        self.assertIn("after", shown.split("</pre>")[1])

    def test_with_review_skipped_every_other_skip_needs_the_user(self):
        body = f"## Skills\n{ai_checks.TEMPLATE}\n| review | w | Not used: hotfix (user OK 2026-12-26) |\n| test | w | Not used: later |"
        config, rules = ai_checks.load_rules()
        _, findings = ai_checks.check(config, rules, "x", body, [{"filename": KT, "status": "modified", "patch": "+x"}])
        self.assertEqual("ASK", next(finding.verdict for finding in findings if finding.skill == "test"))

    def test_a_failed_requirement_fails_the_requirements_check(self):
        import checks
        config, _ = ai_checks.load_rules()
        body = "## Requirements\n| ID | Result |\n|---|---|\n| API-1 | PASS |\n| API-2 | FAIL |"
        found = checks.judge_requirements(config, [{"filename": KT, "status": "modified", "patch": "+x"}], body, set())
        self.assertEqual(["MISSING"], [check.verdict for check in found])
        self.assertIn("API-2", found[0].detail)

    def test_a_card_shows_the_reviewers_state_not_the_authors_word(self):
        import page
        import pr_body
        from reviews import ENTRY_COLUMNS
        case = pr_body.cases("## Requirements\n| ID | Result |\n|---|---|\n| QF-1 | PASS |", "Requirements")[0]
        failed = pr_body.table("| Entry | Verdict | Why |\n|---|---|---|\n| QF-1 | FAIL | It opened. |", ENTRY_COLUMNS)
        claims = {"QF-1": 1}
        self.assertIn(">Failed<", page.case_card("Requirements", case, failed, claims, {}, [])[1])
        self.assertIn(">Waiting for the reviewer<", page.case_card("Requirements", case, [], claims, {}, [])[1])

    def test_a_heading_inside_a_code_block_starts_no_proof_block(self):
        import evidence
        body = ("## Requirements\n| ID | Result |\n|---|---|\n| QF-1 | PASS |\n| QF-2 | PASS |\n\n## Staging verification\n"
                "### QF-1: the quote locks\n```bash\n### QF-2: seed data\ncurl -X POST /quotes\n```\n### QF-2: the second\nsecond proof\n")
        found = evidence.blocks(body)
        self.assertIn("curl -X POST /quotes", found["QF-1"])
        self.assertNotIn("curl", found.get("QF-2", ""))
        self.assertIn("second proof", found["QF-2"])

    def test_a_table_inside_a_code_block_is_no_answer(self):
        example = "```\n| Check | Result | Detail |\n|---|---|---|\n| Security | PASS | x |\n```\n"
        self.assertEqual([], list(pr_body.tables(example)))
        self.assertEqual([], pr_body.table(example, ["Check"]))
        self.assertEqual([["Security", "PASS", "y"]], pr_body.table(example + "| Check | Result | Detail |\n|---|---|---|\n| Security | PASS | y |", ["Check"]))

    def test_a_count_of_no_failures_is_a_pass(self):
        for said in ("PASS, 0 FAILED", "12 PASSED, 0 FAILED", "PASS, 0 failed", "PASS (0 FAILED)", "12 PASSED, 0 tests FAILED",
                     "PASS [0 FAILED]", "12 PASSED: 0 FAILED", "PASS, 0 FAILURES",
                     "12 PASSED, FAILED: 0", "12 PASSED 0 FAILED", "PASS, 0 failing", "PASS, FAILURES = 0", "PASS, FAILING: 0"):
            self.assertEqual("passed", pr_body.outcome(said), said)
        for said in ("12 PASSED, 1 FAILED", "4 PASS / 1 unrelated FAIL", "10 PASSED, 0 FAILED, FAIL on retry",
                     "PASS on 1.0, 2.0 FAILED", "PASS on Java 25.0 FAILED", "PASS: case 0 FAILED", "PASS, retry 0 FAILED",
                     "PASS, 2 FAILURES", "PASS, 3 failures", "PASS, 1 FAILURE", "PASS, 2 FAILS",
                     "PASS, 1 failing", "PASS, FAILED: 0.5", "PASS, FAILED: 01", "PASS, FAILING: 3", "PASS, FAILING"):
            self.assertEqual("failed", pr_body.outcome(said), said)

    def test_a_heading_that_only_starts_with_the_name_is_another_section(self):
        body = "## Requirements met\nsummary\n\n## Requirements\n| ID | Result |\n|---|---|\n| QF-1 | PASS |\n\n## Staging verification: PASS\nok"
        self.assertEqual(["QF-1"], [case.name for case in pr_body.cases(body, "Requirements")])
        self.assertIn("ok", pr_body.section(body, "Staging verification"))

    def test_e_g_and_i_e_are_plain_words(self):
        import reviews
        for words in ("It covers every case, e.g. an empty quote.", "Only one, i.e. the last.", "Made in the U.S. and sold here."):
            self.assertIsNone(reviews.CODE.search(words), words)
        for code in ("page.py changed", "ai_checks.main returns", "`x`", "files changed", "I read page.py.", "It is in rules.md.", "the step at main.c."):
            self.assertIsNotNone(reviews.CODE.search(code), code)

    def test_a_large_file_without_its_patch_counts_only_the_side_that_changed(self):
        config, rules = ai_checks.load_rules()

        def why(**counts):
            file = {"filename": "specs/openapi.yaml", "status": "modified", "patch": None, **counts}
            return [rule.why for reasons in ai_checks.triggered(config, rules, "x", [file]).values() for rule in reasons]
        loses = "an API contract loses a path, a field or a required entry"
        self.assertNotIn(loses, why(additions=900, deletions=0))
        self.assertIn(loses, why(additions=0, deletions=40))
        self.assertIn("a new API path", why(additions=900, deletions=0))


if __name__ == "__main__":
    unittest.main()
