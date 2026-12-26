"""Every trigger in rules.toml, each with a change that sets it off."""
import unittest

import ai_checks

KT = "src/main/kotlin/app/together/api/A.kt"
EXAMPLES = [
    ("the plan the work will follow", ".specs/a/requirements.md", "x"),
    ("a plan for who can see or change data", ".specs/a/requirements.md", "x"),
    ("a second look at the plan by someone who did not write it", ".specs/a/requirements.md", "x"),
    ("a description a reader can follow", "docs/a.md", "x"),
    ("agreeing the approach before building it", KT, "x"),
    ("keeping out anyone who should not see or change data", KT, "x"),
    ("a second look by someone who did not write it", KT, "x"),
    ("CI permissions", ".github/workflows/a.yml", "  id-token: write", {"sign": "-"}),
    ("a secret or token in CI", ".github/workflows/a.yml", "x: ${{ secrets.X }}"),
    ("an action CI runs", ".github/workflows/a.yml", "uses: a/b@1"),
    ("how a deploy runs", ".github/workflows/deploy.yml", "  env: x"),
    ("a scheduled automation", ".github/workflows/a.yml", "    - cron: '0 8 * * *'"),
    ("proof that each new behaviour works", "scripts/a.py", "x"),
    ("a new or changed endpoint", KT, '    post("/v1/invites") {'),
    ("a new API path", "specs/openapi.yaml", "  /v1/invites:"),
    ("who may call it", KT, '  authenticate("jwt") {', {"sign": "-"}),
    ("who may call it", KT, "        authenticate {", {"sign": "-"}),
    ("a new or changed endpoint", KT, "            get { call.respond(me) }"),
    ("a new or changed endpoint", KT, '    routing { get("/health") { call.respond(ok) } }'),
    ("a new or changed endpoint", KT, 'fun Route.me() = get("/me") { }'),
    ("a new or changed endpoint", KT, "    get<Me> { call.respond(me) }"),
    ("a new or changed endpoint", KT, "    get(Paths.ME) { call.respond(me) }"),
    ("a new or changed endpoint", KT, '    get(Regex("a")) { }'),
    ("a new or changed endpoint", KT, '    route(path = "/x") {'),
    ("a new or changed endpoint", KT, '    get(Regex("/user/(?<id>\\d+)")) {'),
    ("a new or changed endpoint", KT, '    get(Regex(foo("a"))) {'),
    ("a new or changed endpoint", KT, '    get(Regex(foo("(a)"))) {'),
    ("an upload", KT, "  call.receiveMultipart()"),
    ("a new outside call", KT, "  val client = HttpClient(CIO)"),
    ("watching a new outside call", KT, "  val client = HttpClient(CIO)"),
    ("a dependency or base image", "Dockerfile", "x"),
    ("building it the way the rest of the product is built", KT, "x"),
    ("a scheduled or background job", KT, "  launch { sweep() }"),
    ("new shared capacity (slots, pool, queue)", KT, "  val slots = Semaphore(4)"),
    ("an API contract loses a path, a field or a required entry", "specs/openapi.yaml", "  /v1/invites:", {"sign": "-"}),
    ("proof that each new behaviour works", KT, "x"),
    ("proof that it works on a running server, not only in tests", KT, "x"),
]


def triggered(name, line, title="fix: x", status="modified", sign="+"):
    config, rules = ai_checks.load_rules()
    found = ai_checks.triggered(config, rules, title, [{"filename": name, "status": status, "patch": f"{sign}{line}"}])
    return [rule for reasons in found.values() for rule in reasons]


class Triggers(unittest.TestCase):

    def test_each_example_sets_off_its_trigger(self):
        for why, name, line, *change in EXAMPLES:
            with self.subTest(why=why, name=name):
                self.assertIn(why, [rule.why for rule in triggered(name, line, **dict(*change))])

    def test_every_trigger_has_an_example(self):
        fired = [rule for _, name, line, *change in EXAMPLES for rule in triggered(name, line, **dict(*change))]
        _, rules = ai_checks.load_rules()
        self.assertEqual([], [rule for rule in rules if rule not in fired])
        self.assertEqual({rule.why for rule in rules}, {why for why, *_ in EXAMPLES})

    def test_every_review_must_end_in_a_round_that_passed(self):
        _, rules = ai_checks.load_rules()
        self.assertEqual([], [rule.why for rule in rules if rule.skill == "review" and not rule.rounds])

    def test_what_looks_like_a_trigger_and_is_not(self):
        plain = "keeping out anyone who should not see or change data"
        for name, line in [
            (".github/workflows/a.yml", "uses: ./.github/actions/a"),
            (KT, '    val target = "post"'),
            (KT, "    dsl.delete(EVENTS).where(EVENTS.ID.eq(id)).execute()"),
            (KT, "    val sequence = record.get(EVENTS.SEQ)"),
            (KT, "    fun delete(id: Long) {"),
            (KT, "    override fun get(key: String) = 1"),
            (KT, "    val n: Int get() = 1"),
            (KT, "    // post (the invite) later"),
            (KT, '    log.info("route (main)")'),
            (KT, "    /* get (x) */"),
            (KT, "    val x = 1 // get (x)"),
            (KT, '    log.info("the route (main)")'),
            (KT, "    fun <T> get(key: String): T"),
            (KT, "    private fun  get(id: Long) {"),
            (KT, "    val repo: UserRepo = get()"),
            (KT, "    fun remove(id: Int) = delete(id)"),
            (KT, "        delete(id)"),
            (KT, "    if (get(id) == null) {"),
            (KT, "    if (delete(id)) {"),
            (KT, "    while (get() != null) {"),
            (KT, '    require(delete(id) > 0) { "gone" }'),
        ]:
            with self.subTest(name=name, line=line):
                self.assertEqual([plain], [rule.why for rule in triggered(name, line) if rule.skill == "security"])


if __name__ == "__main__":
    unittest.main()
