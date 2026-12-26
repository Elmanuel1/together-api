package app.together.api.support

import java.io.File

/** Reads one model's scenario table from .specs/couples-v1/test-scenarios.md. */
object Scenarios {
    private val FILE = File(".specs/couples-v1/test-scenarios.md")

    fun of(model: String, built: Collection<String>): List<Map<String, String>> {
        val lines = FILE.readLines()
        val start = lines.indexOfFirst { it.startsWith("## $model:") }
        require(start >= 0) { "No model $model in $FILE" }
        val table = lines.drop(start + 1).dropWhile { !it.startsWith("|") }.takeWhile { it.startsWith("|") }
        val header = cells(table[0])
        val rows = table.drop(2).map { header.zip(cells(it)).toMap() }.filter { row ->
            val cited = split(row["Proves"]) + split(row["Checks"])
            cited.isNotEmpty() && built.containsAll(cited)
        }
        // An empty list would register no tests and pass silently.
        require(rows.isNotEmpty()) { "No $model scenarios prove $built" }
        return rows
    }

    private fun cells(row: String) = row.split("|").drop(1).dropLast(1).map { it.trim() }

    private fun split(cell: String?) = cell.orEmpty().split(Regex(""",\s*""")).filter { it.isNotEmpty() }
}
