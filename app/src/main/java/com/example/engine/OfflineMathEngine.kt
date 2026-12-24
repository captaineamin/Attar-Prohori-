package com.example.engine

import com.example.data.local.MathDifficulty
import java.text.DecimalFormat
import java.util.Collections
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

data class SolveResult(
    val input: String,
    val finalAnswer: String,
    val stepsEn: List<String>,
    val stepsBn: List<String>,
    val isSuccess: Boolean,
    val errorMessage: String? = null
)

data class MathQuestion(
    val id: String,
    val topic: String,
    val difficulty: MathDifficulty,
    val expression: String,
    val promptEn: String,
    val promptBn: String,
    val answerValue: Double,
    val answerDisplay: String,
    val stepsEn: List<String>,
    val stepsBn: List<String>
)

data class MathTopicGuide(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val formulaSummary: String,
    val sampleExpression: String,
    val descriptionEn: String,
    val descriptionBn: String
)

object OfflineMathEngine {

    private val numFormat = DecimalFormat("#.######")
    private val recentSignatures: MutableSet<String> =
        Collections.synchronizedSet(LinkedHashSet<String>())
    private const val MAX_HISTORY = 400

    val allTopics: List<MathTopicGuide> = listOf(
        MathTopicGuide("Basic Arithmetic", "Basic Arithmetic", "মৌলিক পাটিগণিত", "a + b, a - b, a × b, a ÷ b", "25*16+18", "Core operations with order of operations (BODMAS).", "যোগ, বিয়োগ, গুণ, ভাগ এবং সরলীকরণ।"),
        MathTopicGuide("Fractions", "Fractions", "ভগ্নাংশ", "a/b + c/d = (ad + bc) / bd", "(3/4)+(5/8)", "Adding, subtracting, multiplying & simplifying fractions.", "ভগ্নাংশের যোগ-বিয়োগ ও লঘিষ্ঠ রূপ।"),
        MathTopicGuide("Percentage", "Percentage", "শতকরা", "P% of N = N × P / 100", "17% of 850", "Calculate discounts, ratios, and growth percentages.", "শতকরা হিসাব ও বাস্তব প্রয়োগ।"),
        MathTopicGuide("Ratio and Proportion", "Ratio & Proportion", "অনুপাত ও সমানুপাত", "a : b = c : d  ⇒  a×d = b×c", "24*5/3", "Solve direct and inverse proportions cleanly.", "সরল ও ব্যস্ত অনুপাতের সমস্যা।"),
        MathTopicGuide("Algebra", "Algebra", "বীজগণিত", "(a + b)² = a² + 2ab + b²", "(12+8)^2 - 4*12*8", "Algebraic expressions, identities, and evaluation.", "বীজগাণিতিক রাশি ও সূত্র প্রয়োগ।"),
        MathTopicGuide("Linear Equations", "Linear Equations", "একঘাত সমীকরণ", "ax + b = cx + d  ⇒  x = (d - b)/(a - c)", "5x-4=2x+11", "Isolate x step-by-step with inverse operations.", "ধাপে ধাপে এক চলকবিশিষ্ট সমীকরণ সমাধান।"),
        MathTopicGuide("Quadratic Equations", "Quadratic Equations", "দ্বিঘাত সমীকরণ", "x = (-b ± √(b² - 4ac)) / 2a", "x^2-5x+6=0", "Solve ax² + bx + c = 0 using the discriminant.", "নিশ্চায়ক ব্যবহার করে দ্বিঘাত সমীকরণ সমাধান।"),
        MathTopicGuide("Exponents", "Exponents", "সূচক ও ঘাত", "aᵐ × aⁿ = aᵐ⁺ⁿ,  (aᵐ)ⁿ = aᵐⁿ", "2^10", "Powers, scientific notation, and exponent laws.", "ঘাত ও সূচকের নিয়মাবলি।"),
        MathTopicGuide("Logarithms", "Logarithms", "লগারিদম", "log₁₀(10ⁿ) = n,  ln(eⁿ) = n", "log(100)", "Base-10 and natural logarithms offline.", "সাধারণ ও প্রাকৃতিক লগারিদম।"),
        MathTopicGuide("Square Roots", "Square Roots", "বর্গমূল", "√(a × b) = √a × √b", "sqrt(144)+sqrt(81)", "Perfect squares and radical simplification.", "পূর্ণবর্গ সংখ্যা ও বর্গমূল নির্ণয়।"),
        MathTopicGuide("Geometry", "Geometry", "জ্যামিতি", "Area Δ = ½bh, Circle = πr², c² = a² + b²", "sqrt(3^2+4^2)", "Pythagorean theorem, areas, and perimeters.", "পিথাগোরাসের উপপাদ্য, ক্ষেত্রফল ও পরিসীমা।"),
        MathTopicGuide("Trigonometry", "Trigonometry", "ত্রিকোণমিতি", "sin(30°) = 0.5,  sin²θ + cos²θ = 1", "2*sin(30)+cos(0)", "Degree-based sin, cos, tan and identities.", "সাইন, কস, ট্যান ও কোণের মান নির্ণয়।"),
        MathTopicGuide("Calculus", "Calculus", "ক্যালকুলাস", "d/dx(axⁿ) = a·n·xⁿ⁻¹", "d/dx(3x^2+5x-2)", "Polynomial derivatives using the power rule.", "অন্তরকলন ও পাওয়ার রুল প্রয়োগ।"),
        MathTopicGuide("Statistics", "Statistics", "পরিসংখ্যান", "Mean = Σx / n", "mean(12,18,24,30)", "Mean, median, and range of datasets.", "গড়, মধ্যক ও পরিসর নির্ণয়।"),
        MathTopicGuide("Mental Mathematics", "Mental Mathematics", "মানসিক গণিত", "99 × k = 100k - k", "99*14", "Fast mental arithmetic tricks for speed.", "দ্রুত হিসাব করার কৌশল।"),
        MathTopicGuide("Logical Mathematics", "Logical Mathematics", "যুক্তি ও ধারা", "aₙ = a₁ + (n - 1)d", "gcd(24,36)", "Sequences, GCD/LCM, factorials, and number puzzles.", "সংখ্যা ধারা, গ.সা.গু/ল.সা.গু ও গাণিতিক যুক্তি।")
    )

    fun clearHistory() {
        recentSignatures.clear()
    }

    fun solve(rawInput: String): SolveResult {
        var cleaned = rawInput.trim()
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("√", "sqrt")

        if (cleaned.isEmpty()) {
            return SolveResult(rawInput, "", emptyList(), emptyList(), false, "Enter a math expression or equation.")
        }

        return try {
            // Support "17% of 850"
            val pctOfMatch = Regex("^(-?\\d+(?:\\.\\d+)?)%\\s+of\\s+(-?\\d+(?:\\.\\d+)?)$", RegexOption.IGNORE_CASE)
                .matchEntire(cleaned)
            if (pctOfMatch != null) {
                val p = pctOfMatch.groupValues[1].toDouble()
                val n = pctOfMatch.groupValues[2].toDouble()
                val ans = n * p / 100.0
                return SolveResult(
                    input = rawInput,
                    finalAnswer = formatNumber(ans),
                    stepsEn = listOf(
                        "Convert ${formatNumber(p)}% to fraction: ${formatNumber(p)} / 100",
                        "Multiply by ${formatNumber(n)}: ${formatNumber(n)} × ${formatNumber(p)} ÷ 100 = ${formatNumber(ans)}"
                    ),
                    stepsBn = listOf(
                        "${formatNumber(p)}% = ${formatNumber(p)} / 100",
                        "${formatNumber(n)} × ${formatNumber(p)} ÷ 100 = ${formatNumber(ans)}"
                    ),
                    isSuccess = true
                )
            }

            // Support gcd(a, b) and lcm(a, b)
            val gcdMatch = Regex("^(gcd|lcm)\\(\\s*(-?\\d+)\\s*,\\s*(-?\\d+)\\s*\\)$", RegexOption.IGNORE_CASE)
                .matchEntire(cleaned)
            if (gcdMatch != null) {
                val fn = gcdMatch.groupValues[1].lowercase()
                val a = gcdMatch.groupValues[2].toLong()
                val b = gcdMatch.groupValues[3].toLong()
                val g = gcd(a, b)
                return if (fn == "gcd") {
                    SolveResult(
                        rawInput, "$g",
                        listOf("Find greatest common divisor of $a and $b", "GCD($a, $b) = $g"),
                        listOf("$a ও $b-এর গ.সা.গু নির্ণয়", "গ.সা.গু($a, $b) = $g"),
                        true
                    )
                } else {
                    val l = if (a == 0L || b == 0L) 0L else abs(a * b) / g
                    SolveResult(
                        rawInput, "$l",
                        listOf("LCM($a, $b) = |$a × $b| ÷ GCD($a, $b)", "= ${abs(a * b)} ÷ $g = $l"),
                        listOf("ল.সা.গু($a, $b) = |$a × $b| ÷ গ.সা.গু($a, $b)", "= ${abs(a * b)} ÷ $g = $l"),
                        true
                    )
                }
            }

            // Support factorials like "5!"
            val factMatch = Regex("^(\\d+)!$").matchEntire(cleaned.replace(" ", ""))
            if (factMatch != null) {
                val n = factMatch.groupValues[1].toInt()
                if (n > 20) throw IllegalArgumentException("Factorial supported up to 20!")
                var prod = 1L
                val expansion = (n downTo 1).joinToString(" × ")
                for (i in 2..n) prod *= i
                return SolveResult(
                    rawInput, "$prod",
                    listOf("$n! = ${if (n == 0) "1" else expansion}", "= $prod"),
                    listOf("$n! = ${if (n == 0) "১" else expansion}", "= $prod"),
                    true
                )
            }

            cleaned = normalizePercentTokens(cleaned)

            when {
                cleaned.lowercase().startsWith("d/dx(") && cleaned.endsWith(")") -> solveDerivative(cleaned)
                (cleaned.lowercase().startsWith("mean(") || cleaned.lowercase().startsWith("median(")) && cleaned.endsWith(")") ->
                    solveStats(cleaned)
                cleaned.contains("=") -> solveEquation(cleaned)
                isPureFractionBinary(cleaned) -> solveFractionBinary(cleaned)
                else -> solveArithmeticExpression(cleaned, rawInput)
            }
        } catch (e: Exception) {
            SolveResult(
                input = rawInput,
                finalAnswer = "",
                stepsEn = emptyList(),
                stepsBn = emptyList(),
                isSuccess = false,
                errorMessage = e.message ?: "Could not parse expression"
            )
        }
    }

    private fun normalizePercentTokens(expr: String): String {
        return expr.replace(Regex("(\\d+(?:\\.\\d+)?)%")) { m ->
            "(${m.groupValues[1]}/100)"
        }
    }

    private fun insertImplicitMultiplication(expr: String): String {
        var s = expr.replace(" ", "")
        // Number followed by '(' or letter (excluding scientific/function names handled cleanly)
        s = s.replace(Regex("(\\d)([a-zA-Z(])"), "$1*$2")
        // ')' followed by '(' or digit or letter
        s = s.replace(Regex("\\)(\\d|[a-zA-Z(])"), ")*$1")
        // 'x' followed by '(' or digit
        s = s.replace(Regex("([xX])(\\(|\\d)"), "$1*$2")
        return s
    }

    private fun isPureFractionBinary(expr: String): Boolean {
        val regex = Regex("^\\(?(-?\\d+)\\s*/\\s*(\\d+)\\)?\\s*([+\\-*/])\\s*\\(?(-?\\d+)\\s*/\\s*(\\d+)\\)?$")
        return regex.matches(expr.replace(" ", ""))
    }

    private fun gcd(a: Long, b: Long): Long {
        var x = abs(a)
        var y = abs(b)
        while (y != 0L) {
            val t = x % y
            x = y
            y = t
        }
        return if (x == 0L) 1L else x
    }

    private fun solveFractionBinary(expr: String): SolveResult {
        val compact = expr.replace(" ", "")
        val regex = Regex("^\\(?(-?\\d+)/(\\d+)\\)?([+\\-*/])\\(?(-?\\d+)/(\\d+)\\)?$")
        val match = regex.matchEntire(compact) ?: return solveArithmeticExpression(expr, expr)
        val n1 = match.groupValues[1].toLong()
        val d1 = match.groupValues[2].toLong()
        val op = match.groupValues[3]
        val n2 = match.groupValues[4].toLong()
        val d2 = match.groupValues[5].toLong()
        if (d1 == 0L || d2 == 0L) throw IllegalArgumentException("Division by zero")

        val stepsEn = mutableListOf<String>()
        val stepsBn = mutableListOf<String>()
        stepsEn += "Expression: ($n1/$d1) $op ($n2/$d2)"
        stepsBn += "রাশি: ($n1/$d1) $op ($n2/$d2)"

        val (resNum, resDen) = when (op) {
            "+", "-" -> {
                val lcm = (d1 * d2) / gcd(d1, d2)
                val m1 = n1 * (lcm / d1)
                val m2 = n2 * (lcm / d2)
                val combined = if (op == "+") m1 + m2 else m1 - m2
                stepsEn += "Find common denominator LCM($d1, $d2) = $lcm"
                stepsBn += "সাধারণ হর ল.সা.গু($d1, $d2) = $lcm"
                stepsEn += "Rewrite as ($m1 $op $m2) / $lcm = $combined / $lcm"
                stepsBn += "রূপান্তর: ($m1 $op $m2) / $lcm = $combined / $lcm"
                combined to lcm
            }
            "*" -> {
                val num = n1 * n2
                val den = d1 * d2
                stepsEn += "Multiply numerators and denominators: ($n1 × $n2) / ($d1 × $d2) = $num/$den"
                stepsBn += "লব ও হর গুণ: ($n1 × $n2) / ($d1 × $d2) = $num/$den"
                num to den
            }
            "/" -> {
                if (n2 == 0L) throw IllegalArgumentException("Division by zero")
                val num = n1 * d2
                val den = d1 * n2
                stepsEn += "Multiply by reciprocal: ($n1/$d1) × ($d2/$n2) = $num/$den"
                stepsBn += "বিপরীত ভগ্নাংশ দিয়ে গুণ: ($n1/$d1) × ($d2/$n2) = $num/$den"
                num to den
            }
            else -> 0L to 1L
        }

        val g = gcd(resNum, resDen)
        val simpN = (resNum / g) * if (resDen < 0) -1 else 1
        val simpD = abs(resDen / g)
        val decimal = numFormat.format(simpN.toDouble() / simpD.toDouble())
        val ansStr = if (simpD == 1L) "$simpN" else "$simpN/$simpD (≈ $decimal)"

        stepsEn += "Simplify fraction: $ansStr"
        stepsBn += "লঘিষ্ঠ রূপ: $ansStr"
        return SolveResult(expr, ansStr, stepsEn, stepsBn, true)
    }

    private fun solveDerivative(expr: String): SolveResult {
        val inner = expr.substringAfter("(").substringBeforeLast(")").replace(" ", "").replace("*", "")
        val normalized = inner.replace("-", "+-")
        val rawTerms = normalized.split("+").filter { it.isNotEmpty() }
        val derivedTerms = mutableListOf<String>()
        val stepsEn = mutableListOf("Differentiate term by term: d/dx($inner)")
        val stepsBn = mutableListOf("প্রতিটি পদের অন্তরকলন: d/dx($inner)")

        for (term in rawTerms) {
            if (!term.contains("x", ignoreCase = true)) {
                stepsEn += "d/dx($term) = 0"
                stepsBn += "d/dx($term) = 0"
                continue
            }
            val parts = term.lowercase().split("x")
            val coefStr = parts[0]
            val coef = when (coefStr) {
                "", "+" -> 1.0
                "-" -> -1.0
                else -> coefStr.toDouble()
            }
            val expPart = parts.getOrNull(1) ?: ""
            val exp = if (expPart.startsWith("^")) expPart.substring(1).toInt() else 1
            val newCoef = coef * exp
            val newExp = exp - 1
            val formattedTerm = when (newExp) {
                0 -> formatNumber(newCoef)
                1 -> "${formatNumber(newCoef)}x"
                else -> "${formatNumber(newCoef)}x^$newExp"
            }
            stepsEn += "Power rule on $term → $formattedTerm"
            stepsBn += "$term-এ পাওয়ার রুল → $formattedTerm"
            derivedTerms += formattedTerm
        }

        val answer = if (derivedTerms.isEmpty()) "0" else derivedTerms.joinToString(" + ").replace("+ -", "- ")
        return SolveResult(expr, answer, stepsEn, stepsBn, true)
    }

    private fun solveStats(expr: String): SolveResult {
        val inner = expr.substringAfter("(").substringBeforeLast(")")
        val nums = inner.split(",").mapNotNull { it.trim().toDoubleOrNull() }
        if (nums.isEmpty()) throw IllegalArgumentException("Provide comma-separated numbers, e.g. mean(10, 20, 30)")
        val sum = nums.sum()
        val mean = sum / nums.size
        val sorted = nums.sorted()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2]
        else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val range = sorted.last() - sorted.first()

        val stepsEn = listOf(
            "Dataset (${nums.size} values): ${nums.joinToString(", ") { formatNumber(it) }}",
            "Sum = ${formatNumber(sum)}",
            "Mean = ${formatNumber(sum)} ÷ ${nums.size} = ${formatNumber(mean)}",
            "Median = ${formatNumber(median)}, Range = ${formatNumber(range)}"
        )
        val stepsBn = listOf(
            "উপাত্ত (${nums.size}টি সংখ্যা): ${nums.joinToString(", ") { formatNumber(it) }}",
            "সমষ্টি = ${formatNumber(sum)}",
            "গড় = ${formatNumber(sum)} ÷ ${nums.size} = ${formatNumber(mean)}",
            "মধ্যক = ${formatNumber(median)}, পরিসর = ${formatNumber(range)}"
        )
        val isMedianOnly = expr.lowercase().startsWith("median(")
        val ans = if (isMedianOnly) formatNumber(median) else "Mean = ${formatNumber(mean)}, Median = ${formatNumber(median)}"
        return SolveResult(expr, ans, stepsEn, stepsBn, true)
    }

    private fun solveEquation(expr: String): SolveResult {
        val compact = expr.replace(" ", "").lowercase()
        val sides = compact.split("=")
        if (sides.size != 2 || sides[0].isEmpty() || sides[1].isEmpty()) {
            throw IllegalArgumentException("Invalid equation format")
        }

        val leftPoly = parseQuadraticPoly(sides[0])
        val rightPoly = parseQuadraticPoly(sides[1])

        val a = leftPoly.a - rightPoly.a
        val b = leftPoly.b - rightPoly.b
        val c = leftPoly.c - rightPoly.c

        val stepsEn = mutableListOf<String>()
        val stepsBn = mutableListOf<String>()
        stepsEn += expr
        stepsBn += expr

        if (abs(a) < 1e-9) {
            if (abs(b) < 1e-9) {
                return if (abs(c) < 1e-9) {
                    SolveResult(expr, "Infinite solutions", stepsEn + "0 = 0 (Identity)", stepsBn + "০ = ০ (অভেদ)", true)
                } else {
                    SolveResult(expr, "No solution", stepsEn + "Contradiction", stepsBn + "সমাধান নেই", true)
                }
            }
            val rhsConst = -c
            if (abs(rightPoly.b) < 1e-9 && abs(leftPoly.c) > 1e-9) {
                val leftConstStr = if (leftPoly.c >= 0) " - ${formatNumber(leftPoly.c)}" else " + ${formatNumber(-leftPoly.c)}"
                stepsEn += "${formatNumber(b)}x = ${formatNumber(rightPoly.c)}$leftConstStr"
                stepsBn += "${formatNumber(b)}x = ${formatNumber(rightPoly.c)}$leftConstStr"
            } else {
                stepsEn += "Collect x terms on left: ${formatNumber(b)}x = ${formatNumber(rhsConst)}"
                stepsBn += "চলক একপাশে আনি: ${formatNumber(b)}x = ${formatNumber(rhsConst)}"
            }
            if (abs(b - 1.0) > 1e-9) {
                stepsEn += "${formatNumber(b)}x = ${formatNumber(rhsConst)}"
                stepsBn += "${formatNumber(b)}x = ${formatNumber(rhsConst)}"
                stepsEn += "x = ${formatNumber(rhsConst)} ÷ ${formatNumber(b)}"
                stepsBn += "x = ${formatNumber(rhsConst)} ÷ ${formatNumber(b)}"
            }
            val x = rhsConst / b
            return SolveResult(expr, "x = ${formatNumber(x)}", stepsEn, stepsBn, true)
        } else {
            stepsEn += "Standard form: ${formatNumber(a)}x² + (${formatNumber(b)})x + (${formatNumber(c)}) = 0"
            stepsBn += "আদর্শ রূপ: ${formatNumber(a)}x² + (${formatNumber(b)})x + (${formatNumber(c)}) = 0"
            val d = b * b - 4.0 * a * c
            stepsEn += "Discriminant Δ = b² - 4ac = ${formatNumber(d)}"
            stepsBn += "নিশ্চায়ক Δ = b² - 4ac = ${formatNumber(d)}"
            return if (d < 0) {
                stepsEn += "Δ < 0, no real roots"
                stepsBn += "Δ < 0, বাস্তব মূল নেই"
                SolveResult(expr, "No real roots", stepsEn, stepsBn, true)
            } else if (abs(d) < 1e-9) {
                val x = -b / (2.0 * a)
                stepsEn += "x = -b / 2a = ${formatNumber(x)}"
                stepsBn += "x = -b / 2a = ${formatNumber(x)}"
                SolveResult(expr, "x = ${formatNumber(x)}", stepsEn, stepsBn, true)
            } else {
                val sqrtD = sqrt(d)
                val x1 = (-b + sqrtD) / (2.0 * a)
                val x2 = (-b - sqrtD) / (2.0 * a)
                stepsEn += "x = (${formatNumber(-b)} ± ${formatNumber(sqrtD)}) ÷ ${formatNumber(2 * a)}"
                stepsBn += "x = (${formatNumber(-b)} ± ${formatNumber(sqrtD)}) ÷ ${formatNumber(2 * a)}"
                SolveResult(expr, "x = ${formatNumber(x1)}, ${formatNumber(x2)}", stepsEn, stepsBn, true)
            }
        }
    }

    private data class QuadPoly(val a: Double, val b: Double, val c: Double)

    private fun parseQuadraticPoly(side: String): QuadPoly {
        var s = side.replace("*", "")
        if (!s.startsWith("+") && !s.startsWith("-")) s = "+$s"
        val normalized = s.replace("-", "+-")
        val terms = normalized.split("+").filter { it.isNotEmpty() }
        var a = 0.0
        var b = 0.0
        var c = 0.0
        for (term in terms) {
            when {
                term.contains("x^2") -> a += parseCoef(term.substringBefore("x^2"))
                term.contains("x") -> b += parseCoef(term.substringBefore("x"))
                else -> c += evaluateSimple(term)
            }
        }
        return QuadPoly(a, b, c)
    }

    private fun parseCoef(s: String): Double = when (s) {
        "", "+" -> 1.0
        "-" -> -1.0
        else -> s.toDouble()
    }

    private fun solveArithmeticExpression(expr: String, displayInput: String): SolveResult {
        val normalized = insertImplicitMultiplication(expr)
        val stepsEn = mutableListOf<String>()
        val stepsBn = mutableListOf<String>()
        stepsEn += "Evaluate: $displayInput"
        stepsBn += "রাশি: $displayInput"

        val result = evaluateExpressionWithSteps(normalized, stepsEn, stepsBn)
        val formatted = formatNumber(result)
        stepsEn += "Final value = $formatted"
        stepsBn += "চূড়ান্ত মান = $formatted"
        return SolveResult(displayInput, formatted, stepsEn, stepsBn, true)
    }

    fun evaluateSimple(expr: String): Double {
        return Parser(insertImplicitMultiplication(expr)).parse()
    }

    private fun evaluateExpressionWithSteps(
        expr: String,
        stepsEn: MutableList<String>,
        stepsBn: MutableList<String>
    ): Double {
        val lower = expr.lowercase().replace(" ", "")
        when {
            lower.startsWith("sqrt(") && lower.endsWith(")") && lower.count { it == '(' } == 1 -> {
                val inner = lower.substringAfter("sqrt(").substringBeforeLast(")")
                val innerVal = Parser(inner).parse()
                if (innerVal < 0) throw IllegalArgumentException("Square root of negative number")
                val res = sqrt(innerVal)
                stepsEn += "Square root of ${formatNumber(innerVal)} = ${formatNumber(res)}"
                stepsBn += "${formatNumber(innerVal)}-এর বর্গমূল = ${formatNumber(res)}"
                return res
            }
            lower.startsWith("sin(") && lower.endsWith(")") && lower.count { it == '(' } == 1 -> {
                val deg = Parser(lower.substringAfter("sin(").substringBeforeLast(")")).parse()
                val res = sin(Math.toRadians(deg))
                stepsEn += "Convert ${formatNumber(deg)}° to radians & compute sin = ${formatNumber(res)}"
                stepsBn += "${formatNumber(deg)}° কোণে sin-এর মান = ${formatNumber(res)}"
                return res
            }
            lower.startsWith("cos(") && lower.endsWith(")") && lower.count { it == '(' } == 1 -> {
                val deg = Parser(lower.substringAfter("cos(").substringBeforeLast(")")).parse()
                val res = cos(Math.toRadians(deg))
                stepsEn += "cos(${formatNumber(deg)}°) = ${formatNumber(res)}"
                stepsBn += "cos(${formatNumber(deg)}°) = ${formatNumber(res)}"
                return res
            }
            lower.startsWith("tan(") && lower.endsWith(")") && lower.count { it == '(' } == 1 -> {
                val deg = Parser(lower.substringAfter("tan(").substringBeforeLast(")")).parse()
                val res = tan(Math.toRadians(deg))
                stepsEn += "tan(${formatNumber(deg)}°) = ${formatNumber(res)}"
                stepsBn += "tan(${formatNumber(deg)}°) = ${formatNumber(res)}"
                return res
            }
            lower.startsWith("log(") && lower.endsWith(")") && lower.count { it == '(' } == 1 -> {
                val v = Parser(lower.substringAfter("log(").substringBeforeLast(")")).parse()
                if (v <= 0) throw IllegalArgumentException("Logarithm requires positive input")
                val res = log10(v)
                stepsEn += "log₁₀(${formatNumber(v)}) = ${formatNumber(res)}"
                stepsBn += "log₁₀(${formatNumber(v)}) = ${formatNumber(res)}"
                return res
            }
            lower.startsWith("ln(") && lower.endsWith(")") && lower.count { it == '(' } == 1 -> {
                val v = Parser(lower.substringAfter("ln(").substringBeforeLast(")")).parse()
                if (v <= 0) throw IllegalArgumentException("Natural log requires positive input")
                val res = ln(v)
                stepsEn += "ln(${formatNumber(v)}) = ${formatNumber(res)}"
                stepsBn += "ln(${formatNumber(v)}) = ${formatNumber(res)}"
                return res
            }
        }

        val value = Parser(expr).parse()
        if (expr.contains("^")) {
            stepsEn += "Compute exponentiation first (BODMAS)"
            stepsBn += "প্রথমে সূচকের মান নির্ণয় (BODMAS)"
        } else if (expr.contains("*") || expr.contains("/")) {
            stepsEn += "Apply multiplication/division before addition/subtraction"
            stepsBn += "যোগ-বিয়োগের আগে গুণ-ভাগের কাজ সম্পন্ন"
        }
        return value
    }

    private class Parser(raw: String) {
        private val str = raw.replace(" ", "")
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            pos++
            ch = if (pos < str.length) str[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < str.length) throw RuntimeException("Unexpected character: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> {
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Division by zero")
                        x /= d
                    }
                    eat('%'.code) -> {
                        val d = parseFactor()
                        x %= d
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw RuntimeException("Missing ')'")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = str.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) {
                while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                val func = str.substring(startPos, pos).lowercase()
                if (func == "pi") {
                    x = PI
                } else if (func == "e") {
                    x = Math.E
                } else {
                    x = parseFactor()
                    x = when (func) {
                        "sqrt" -> {
                            if (x < 0) throw IllegalArgumentException("Square root of negative")
                            sqrt(x)
                        }
                        "sin" -> sin(Math.toRadians(x))
                        "cos" -> cos(Math.toRadians(x))
                        "tan" -> tan(Math.toRadians(x))
                        "log" -> log10(x)
                        "ln" -> ln(x)
                        "abs" -> abs(x)
                        else -> throw RuntimeException("Unknown function: $func")
                    }
                }
            } else {
                throw RuntimeException("Unexpected token at position $pos")
            }

            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }
            return x
        }
    }

    fun formatNumber(value: Double): String {
        val rounded = if (abs(value - value.roundToInt()) < 1e-7) {
            value.roundToInt().toDouble()
        } else {
            value
        }
        return if (rounded == rounded.toLong().toDouble()) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.4f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    /**
     * Generates mentally solvable arithmetic (+, -, ×) questions specifically for Smart Alarm,
     * keeping wake-up dismissal fast without equations, fractions, logs, or calculus.
     */
    fun generateAlarmBatch(
        count: Int,
        difficulty: MathDifficulty,
        baseSeed: Long? = null
    ): List<MathQuestion> {
        val batchSignatures = HashSet<String>()
        val result = ArrayList<MathQuestion>(count)
        for (i in 0 until count) {
            val q = generateAlarmQuestion(
                difficulty = difficulty,
                seed = baseSeed?.plus(i * 1009L),
                extraExclusions = batchSignatures
            )
            batchSignatures.add(signatureOf(q))
            result.add(q)
        }
        return result
    }

    fun generateAlarmQuestion(
        difficulty: MathDifficulty,
        seed: Long? = null,
        extraExclusions: Set<String> = emptySet()
    ): MathQuestion {
        var attempt = 0
        var latest: MathQuestion? = null
        while (attempt < 35) {
            val effectiveSeed = if (seed != null) seed + attempt * 7919L else System.nanoTime() + attempt * 31337L
            val rng = Random(effectiveSeed)
            val candidate = generateAlarmCandidate(difficulty, rng)
            latest = candidate
            val sig = signatureOf(candidate)
            val alreadyRecent = seed == null && synchronized(recentSignatures) { sig in recentSignatures }
            if (sig !in extraExclusions && !alreadyRecent) {
                if (seed == null) recordSignature(sig)
                return candidate
            }
            attempt++
        }
        val fallback = latest ?: generateAlarmCandidate(difficulty, Random(System.nanoTime()))
        if (seed == null) recordSignature(signatureOf(fallback))
        return fallback
    }

    private fun generateAlarmCandidate(difficulty: MathDifficulty, rng: Random): MathQuestion {
        val id = "alm_${rng.nextInt(100000, 999999)}_${rng.nextInt(100, 999)}"
        return when (difficulty) {
            MathDifficulty.EASY -> {
                when (rng.nextInt(3)) {
                    0 -> {
                        val a = rng.nextInt(12, 85)
                        val b = rng.nextInt(11, 75)
                        val ans = a + b
                        MathQuestion(id, "Mental Alarm", difficulty, "$a + $b", "Mental add: $a + $b", "মুখে যোগ করো: $a + $b", ans.toDouble(), "$ans", listOf("$a + $b = $ans"), listOf("$a + $b = $ans"))
                    }
                    1 -> {
                        val b = rng.nextInt(12, 65)
                        val ans = rng.nextInt(11, 79)
                        val a = b + ans
                        MathQuestion(id, "Mental Alarm", difficulty, "$a - $b", "Mental subtract: $a - $b", "মুখে বিয়োগ করো: $a - $b", ans.toDouble(), "$ans", listOf("$a - $b = $ans"), listOf("$a - $b = $ans"))
                    }
                    else -> {
                        val a = rng.nextInt(3, 13)
                        val b = rng.nextInt(3, 13)
                        val ans = a * b
                        MathQuestion(id, "Mental Alarm", difficulty, "$a × $b", "Mental multiply: $a × $b", "মুখে গুণ করো: $a × $b", ans.toDouble(), "$ans", listOf("$a × $b = $ans"), listOf("$a × $b = $ans"))
                    }
                }
            }
            MathDifficulty.MEDIUM -> {
                when (rng.nextInt(4)) {
                    0 -> {
                        val a = rng.nextInt(35, 165)
                        val b = rng.nextInt(25, 145)
                        val ans = a + b
                        MathQuestion(id, "Mental Alarm", difficulty, "$a + $b", "Mental add: $a + $b", "মুখে যোগ করো: $a + $b", ans.toDouble(), "$ans", listOf("$a + $b = $ans"), listOf("$a + $b = $ans"))
                    }
                    1 -> {
                        val b = rng.nextInt(24, 95)
                        val ans = rng.nextInt(18, 99)
                        val a = b + ans
                        MathQuestion(id, "Mental Alarm", difficulty, "$a - $b", "Mental subtract: $a - $b", "মুখে বিয়োগ করো: $a - $b", ans.toDouble(), "$ans", listOf("$a - $b = $ans"), listOf("$a - $b = $ans"))
                    }
                    2 -> {
                        val a = rng.nextInt(11, 26)
                        val b = rng.nextInt(4, 13)
                        val ans = a * b
                        MathQuestion(id, "Mental Alarm", difficulty, "$a × $b", "Mental multiply: $a × $b", "মুখে গুণ করো: $a × $b", ans.toDouble(), "$ans", listOf("$a × $b = $ans"), listOf("$a × $b = $ans"))
                    }
                    else -> {
                        val a = rng.nextInt(4, 12)
                        val b = rng.nextInt(4, 12)
                        val c = rng.nextInt(6, 35)
                        val ans = a * b + c
                        MathQuestion(id, "Mental Alarm", difficulty, "$a × $b + $c", "Mental solve: $a × $b + $c", "মুখে হিসাব করো: $a × $b + $c", ans.toDouble(), "$ans", listOf("$a × $b = ${a * b}, + $c = $ans"), listOf("$a × $b = ${a * b}, + $c = $ans"))
                    }
                }
            }
            else -> {
                when (rng.nextInt(3)) {
                    0 -> {
                        val a = rng.nextInt(12, 34)
                        val b = rng.nextInt(6, 16)
                        val ans = a * b
                        MathQuestion(id, "Mental Alarm", difficulty, "$a × $b", "Mental multiply: $a × $b", "মুখে গুণ করো: $a × $b", ans.toDouble(), "$ans", listOf("$a × $b = $ans"), listOf("$a × $b = $ans"))
                    }
                    1 -> {
                        val a = rng.nextInt(6, 15)
                        val b = rng.nextInt(6, 14)
                        val c = rng.nextInt(8, minOf(45, a * b - 2))
                        val ans = a * b - c
                        MathQuestion(id, "Mental Alarm", difficulty, "$a × $b - $c", "Mental solve: $a × $b - $c", "মুখে হিসাব করো: $a × $b - $c", ans.toDouble(), "$ans", listOf("$a × $b = ${a * b}, - $c = $ans"), listOf("$a × $b = ${a * b}, - $c = $ans"))
                    }
                    else -> {
                        val a = rng.nextInt(120, 480)
                        val b = rng.nextInt(75, 320)
                        val c = rng.nextInt(15, 95)
                        val ans = a + b - c
                        MathQuestion(id, "Mental Alarm", difficulty, "$a + $b - $c", "Mental solve: $a + $b - $c", "মুখে হিসাব করো: $a + $b - $c", ans.toDouble(), "$ans", listOf("${a + b} - $c = $ans"), listOf("${a + b} - $c = $ans"))
                    }
                }
            }
        }
    }

    fun generateBatch(
        count: Int,
        difficulty: MathDifficulty,
        topic: String? = null,
        baseSeed: Long? = null
    ): List<MathQuestion> {
        val batchSignatures = HashSet<String>()
        val result = ArrayList<MathQuestion>(count)
        for (i in 0 until count) {
            val q = generateQuestion(
                difficulty = difficulty,
                topic = topic,
                seed = baseSeed?.plus(i * 1009L),
                extraExclusions = batchSignatures
            )
            batchSignatures.add(signatureOf(q))
            result.add(q)
        }
        return result
    }

    fun generateQuestion(
        difficulty: MathDifficulty,
        topic: String? = null,
        seed: Long? = null,
        extraExclusions: Set<String> = emptySet()
    ): MathQuestion {
        var attempt = 0
        var latest: MathQuestion? = null
        while (attempt < 35) {
            val effectiveSeed = if (seed != null) seed + attempt * 7919L else System.nanoTime() + attempt * 31337L
            val rng = Random(effectiveSeed)
            val candidate = generateCandidate(difficulty, topic, rng)
            latest = candidate
            val sig = signatureOf(candidate)
            val alreadyRecent = seed == null && synchronized(recentSignatures) { sig in recentSignatures }
            if (sig !in extraExclusions && !alreadyRecent) {
                if (seed == null) {
                    recordSignature(sig)
                }
                return candidate
            }
            attempt++
        }
        val fallback = latest ?: generateCandidate(difficulty, topic, Random(System.nanoTime()))
        if (seed == null) recordSignature(signatureOf(fallback))
        return fallback
    }

    private fun signatureOf(q: MathQuestion): String =
        "${q.topic}:${q.expression.replace(" ", "").lowercase()}"

    private fun recordSignature(sig: String) {
        synchronized(recentSignatures) {
            if (recentSignatures.size >= MAX_HISTORY) {
                val it = recentSignatures.iterator()
                if (it.hasNext()) {
                    it.next()
                    it.remove()
                }
            }
            recentSignatures.add(sig)
        }
    }

    private fun generateCandidate(
        difficulty: MathDifficulty,
        topic: String?,
        rng: Random
    ): MathQuestion {
        val id = "q_${rng.nextInt(100000, 999999)}_${rng.nextInt(100, 999)}"

        if (topic != null) {
            return when (topic) {
                "Basic Arithmetic" -> genArithmetic(difficulty, rng, id)
                "Fractions" -> genFraction(difficulty, rng, id)
                "Percentage" -> genPercentage(difficulty, rng, id)
                "Ratio and Proportion" -> genRatio(rng, id)
                "Algebra" -> genAlgebra(difficulty, rng, id)
                "Linear Equations" -> genLinear(difficulty, rng, id)
                "Quadratic Equations" -> genQuadratic(rng, id)
                "Exponents" -> genExponent(difficulty, rng, id)
                "Logarithms" -> genLogarithm(rng, id)
                "Square Roots" -> genSquareRoot(difficulty, rng, id)
                "Geometry" -> genGeometry(difficulty, rng, id)
                "Trigonometry" -> genTrig(rng, id)
                "Calculus" -> genCalculus(rng, id)
                "Statistics" -> genStatistics(rng, id)
                "Mental Mathematics" -> genMentalMath(rng, id)
                "Logical Mathematics" -> genLogicalMath(rng, id)
                else -> genArithmetic(difficulty, rng, id)
            }
        }

        return when (difficulty) {
            MathDifficulty.EASY -> genArithmetic(MathDifficulty.EASY, rng, id)
            MathDifficulty.MEDIUM -> when (rng.nextInt(4)) {
                0, 1 -> genArithmetic(MathDifficulty.MEDIUM, rng, id)
                2 -> genFraction(MathDifficulty.MEDIUM, rng, id)
                else -> genMentalMath(rng, id)
            }
            MathDifficulty.HARD -> when (rng.nextInt(5)) {
                0 -> genPercentage(MathDifficulty.HARD, rng, id)
                1 -> genLinear(MathDifficulty.HARD, rng, id)
                2 -> genRatio(rng, id)
                3 -> genSquareRoot(MathDifficulty.HARD, rng, id)
                else -> genFraction(MathDifficulty.HARD, rng, id)
            }
            MathDifficulty.ADVANCED -> when (rng.nextInt(6)) {
                0 -> genLinear(MathDifficulty.ADVANCED, rng, id)
                1 -> genQuadratic(rng, id)
                2 -> genExponent(MathDifficulty.ADVANCED, rng, id)
                3 -> genLogarithm(rng, id)
                4 -> genTrig(rng, id)
                else -> genCalculus(rng, id)
            }
            MathDifficulty.EXTREME -> when (rng.nextInt(5)) {
                0 -> genAlgebra(MathDifficulty.EXTREME, rng, id)
                1 -> genQuadratic(rng, id)
                2 -> genCalculus(rng, id)
                3 -> genLogicalMath(rng, id)
                else -> {
                    val a = rng.nextInt(3, 12)
                    val b = rng.nextInt(3, 12)
                    val x = rng.nextInt(2, 19)
                    val c = rng.nextInt(5, 45)
                    val rhs = a * x + b * b - c
                    MathQuestion(
                        id, "Algebra", MathDifficulty.EXTREME, "${a}x + ${b}² - $c = $rhs",
                        "Find x: ${a}x + ${b}² - $c = $rhs",
                        "x-এর মান বের করো: ${a}x + ${b}² - $c = $rhs",
                        x.toDouble(), "$x",
                        listOf("Compute ${b}² = ${b * b}", "${a}x + ${b * b - c} = $rhs", "${a}x = ${rhs - (b * b - c)} ⇒ x = $x"),
                        listOf("প্রথমে ${b}² = ${b * b}", "${a}x + ${b * b - c} = $rhs", "${a}x = ${rhs - (b * b - c)} ⇒ x = $x")
                    )
                }
            }
        }
    }

    private fun genArithmetic(difficulty: MathDifficulty, rng: Random, id: String): MathQuestion {
        return when (difficulty) {
            MathDifficulty.EASY -> {
                val a = rng.nextInt(14, 195)
                val b = rng.nextInt(11, 145)
                if (rng.nextBoolean()) {
                    val ans = a + b
                    MathQuestion(id, "Basic Arithmetic", difficulty, "$a + $b", "Solve: $a + $b", "সমাধান করো: $a + $b", ans.toDouble(), "$ans", listOf("$a + $b = $ans"), listOf("$a + $b = $ans"))
                } else {
                    val high = maxOf(a, b) + rng.nextInt(5, 40)
                    val low = minOf(a, b)
                    val ans = high - low
                    MathQuestion(id, "Basic Arithmetic", difficulty, "$high - $low", "Solve: $high - $low", "সমাধান করো: $high - $low", ans.toDouble(), "$ans", listOf("$high - $low = $ans"), listOf("$high - $low = $ans"))
                }
            }
            else -> {
                when (rng.nextInt(3)) {
                    0 -> {
                        val a = rng.nextInt(12, 48)
                        val b = rng.nextInt(6, 26)
                        val ans = a * b
                        MathQuestion(id, "Basic Arithmetic", difficulty, "$a × $b", "Solve: $a × $b", "সমাধান করো: $a × $b", ans.toDouble(), "$ans", listOf("$a × $b = $ans"), listOf("$a × $b = $ans"))
                    }
                    1 -> {
                        val b = rng.nextInt(4, 24)
                        val ans = rng.nextInt(7, 39)
                        val a = b * ans
                        MathQuestion(id, "Basic Arithmetic", difficulty, "$a ÷ $b", "Solve: $a ÷ $b", "সমাধান করো: $a ÷ $b", ans.toDouble(), "$ans", listOf("$a ÷ $b = $ans"), listOf("$a ÷ $b = $ans"))
                    }
                    else -> {
                        val a = rng.nextInt(10, 50)
                        val b = rng.nextInt(3, 14)
                        val c = rng.nextInt(4, 12)
                        val ans = a + b * c
                        MathQuestion(
                            id, "Basic Arithmetic", difficulty, "$a + $b × $c",
                            "Solve (BODMAS): $a + $b × $c", "সরল করো: $a + $b × $c",
                            ans.toDouble(), "$ans",
                            listOf("Multiply first: $b × $c = ${b * c}", "Add: $a + ${b * c} = $ans"),
                            listOf("আগে গুণ: $b × $c = ${b * c}", "যোগ: $a + ${b * c} = $ans")
                        )
                    }
                }
            }
        }
    }

    private fun genLinear(difficulty: MathDifficulty, rng: Random, id: String): MathQuestion {
        return if (difficulty == MathDifficulty.ADVANCED || rng.nextBoolean()) {
            // Two-sided: ax + b = cx + d
            val cCoef = rng.nextInt(2, 7)
            val aCoef = cCoef + rng.nextInt(2, 8)
            val x = rng.nextInt(2, 22)
            val b = rng.nextInt(3, 25)
            val d = (aCoef - cCoef) * x + b
            val expr = "${aCoef}x + $b = ${cCoef}x + $d"
            MathQuestion(
                id, "Linear Equations", difficulty, expr,
                "Solve for x: $expr", "x নির্ণয় করো: $expr",
                x.toDouble(), "$x",
                listOf("Subtract ${cCoef}x: ${aCoef - cCoef}x + $b = $d", "${aCoef - cCoef}x = ${d - b}", "x = $x"),
                listOf("${cCoef}x বিয়োগ করে: ${aCoef - cCoef}x + $b = $d", "${aCoef - cCoef}x = ${d - b}", "x = $x")
            )
        } else {
            val a = rng.nextInt(2, 14)
            val x = rng.nextInt(2, 24)
            val b = rng.nextInt(4, 45)
            val rhs = a * x + b
            val expr = "${a}x + $b = $rhs"
            MathQuestion(
                id, "Linear Equations", difficulty, expr,
                "Solve for x: $expr", "সমীকরণ সমাধান করো: $expr",
                x.toDouble(), "$x",
                listOf("$expr", "${a}x = $rhs - $b", "${a}x = ${a * x}", "x = ${a * x} ÷ $a = $x"),
                listOf("$expr", "${a}x = $rhs - $b", "${a}x = ${a * x}", "x = ${a * x} ÷ $a = $x")
            )
        }
    }

    private fun genQuadratic(rng: Random, id: String): MathQuestion {
        val r1 = rng.nextInt(1, 14)
        val r2 = rng.nextInt(1, 14)
        val sum = r1 + r2
        val prod = r1 * r2
        val larger = maxOf(r1, r2)
        val expr = "x² - ${sum}x + $prod = 0"
        return MathQuestion(
            id, "Quadratic Equations", MathDifficulty.ADVANCED, expr,
            "Find the largest root x of: $expr",
            "$expr সমীকরণের বৃহত্তর মূল x কত?",
            larger.toDouble(), "$larger",
            listOf("Factorize: (x - $r1)(x - $r2) = 0", "Roots: $r1 and $r2", "Largest root = $larger"),
            listOf("উৎপাদকে বিশ্লেষণ: (x - $r1)(x - $r2) = 0", "মূল: $r1 এবং $r2", "বৃহত্তর মূল = $larger")
        )
    }

    private fun genFraction(difficulty: MathDifficulty, rng: Random, id: String): MathQuestion {
        val den = listOf(2, 4, 5, 8, 10, 20).random(rng)
        val n1 = rng.nextInt(1, den * 3)
        val n2 = rng.nextInt(1, den * 3)
        val isAdd = rng.nextBoolean()
        val (num1, num2) = if (isAdd) n1 to n2 else maxOf(n1, n2) + 1 to minOf(n1, n2)
        val op = if (isAdd) "+" else "-"
        val ans = (if (isAdd) num1 + num2 else num1 - num2).toDouble() / den.toDouble()
        val formatted = formatNumber(ans)
        return MathQuestion(
            id, "Fractions", difficulty, "$num1/$den $op $num2/$den",
            "Calculate (decimal): $num1/$den $op $num2/$den",
            "দশমিকে মান বের করো: $num1/$den $op $num2/$den",
            ans, formatted,
            listOf("($num1 $op $num2) / $den = ${if (isAdd) num1 + num2 else num1 - num2} / $den", "= $formatted"),
            listOf("($num1 $op $num2) / $den = ${if (isAdd) num1 + num2 else num1 - num2} / $den", "= $formatted")
        )
    }

    private fun genPercentage(difficulty: MathDifficulty, rng: Random, id: String): MathQuestion {
        val pct = rng.nextInt(1, 19) * 5 // 5% to 95%
        val base = rng.nextInt(2, 45) * 20
        val ans = (base * pct) / 100
        return MathQuestion(
            id, "Percentage", difficulty, "$pct% of $base",
            "What is $pct% of $base?", "$base-এর $pct% কত?",
            ans.toDouble(), "$ans",
            listOf("$base × ($pct ÷ 100) = $ans"),
            listOf("$base × ($pct ÷ 100) = $ans")
        )
    }

    private fun genRatio(rng: Random, id: String): MathQuestion {
        val ratioA = rng.nextInt(2, 11)
        val ratioB = rng.nextInt(2, 13)
        val k = rng.nextInt(3, 22)
        val given = ratioA * k
        val ans = ratioB * k
        return MathQuestion(
            id, "Ratio and Proportion", MathDifficulty.HARD, "$ratioA:$ratioB = $given:x",
            "If $ratioA : $ratioB = $given : x, find x",
            "যদি $ratioA : $ratioB = $given : x হয়, তবে x কত?",
            ans.toDouble(), "$ans",
            listOf("$ratioA × x = $ratioB × $given", "x = (${ratioB * given}) ÷ $ratioA = $ans"),
            listOf("$ratioA × x = $ratioB × $given", "x = (${ratioB * given}) ÷ $ratioA = $ans")
        )
    }

    private fun genAlgebra(difficulty: MathDifficulty, rng: Random, id: String): MathQuestion {
        val a = rng.nextInt(2, 12)
        val b = rng.nextInt(3, 15)
        val x = rng.nextInt(2, 12)
        val ans = a * x * x + b * x
        return MathQuestion(
            id, "Algebra", difficulty, "${a}x² + ${b}x (x = $x)",
            "Evaluate ${a}x² + ${b}x when x = $x",
            "x = $x হলে ${a}x² + ${b}x-এর মান কত?",
            ans.toDouble(), "$ans",
            listOf("${a}($x)² + $b($x) = ${a * x * x} + ${b * x} = $ans"),
            listOf("${a}($x)² + $b($x) = ${a * x * x} + ${b * x} = $ans")
        )
    }

    private fun genSquareRoot(difficulty: MathDifficulty, rng: Random, id: String): MathQuestion {
        return if (rng.nextBoolean()) {
            val root = rng.nextInt(4, 48)
            val sq = root * root
            MathQuestion(
                id, "Square Roots", difficulty, "√$sq",
                "Find √$sq", "√$sq-এর মান কত?",
                root.toDouble(), "$root",
                listOf("$root × $root = $sq", "√$sq = $root"),
                listOf("$root × $root = $sq", "√$sq = $root")
            )
        } else {
            val r1 = rng.nextInt(3, 20)
            val r2 = rng.nextInt(3, 20)
            val ans = r1 + r2
            MathQuestion(
                id, "Square Roots", difficulty, "√${r1 * r1} + √${r2 * r2}",
                "Evaluate √${r1 * r1} + √${r2 * r2}", "মান বের করো: √${r1 * r1} + √${r2 * r2}",
                ans.toDouble(), "$ans",
                listOf("√${r1 * r1} = $r1 and √${r2 * r2} = $r2", "$r1 + $r2 = $ans"),
                listOf("√${r1 * r1} = $r1 এবং √${r2 * r2} = $r2", "$r1 + $r2 = $ans")
            )
        }
    }

    private fun genExponent(difficulty: MathDifficulty, rng: Random, id: String): MathQuestion {
        val base = rng.nextInt(2, 10)
        val exp = rng.nextInt(2, if (base <= 4) 7 else 5)
        val ans = base.toDouble().pow(exp).toInt()
        return MathQuestion(
            id, "Exponents", difficulty, "$base^$exp",
            "Calculate $base^$exp", "$base^$exp-এর মান কত?",
            ans.toDouble(), "$ans",
            listOf("$base multiplied $exp times = $ans"),
            listOf("$base কে $exp বার গুণ করলে হয় = $ans")
        )
    }

    private fun genLogarithm(rng: Random, id: String): MathQuestion {
        val base = listOf(2, 3, 4, 5, 10).random(rng)
        val exp = rng.nextInt(1, if (base == 10) 6 else 5)
        val value = base.toDouble().pow(exp).toInt()
        return MathQuestion(
            id, "Logarithms", MathDifficulty.ADVANCED, "log_$base($value)",
            "Evaluate log base $base of $value", "$base-ভিত্তিক log($value)-এর মান কত?",
            exp.toDouble(), "$exp",
            listOf("$value = $base^$exp", "log_$base($base^$exp) = $exp"),
            listOf("$value = $base^$exp", "log_$base($base^$exp) = $exp")
        )
    }

    private fun genTrig(rng: Random, id: String): MathQuestion {
        val k = rng.nextInt(1, 9)
        val variants = listOf(
            Triple("${k}·sin(30°)", k * 0.5, "$k × 0.5 = ${formatNumber(k * 0.5)}"),
            Triple("${k}·cos(60°)", k * 0.5, "$k × 0.5 = ${formatNumber(k * 0.5)}"),
            Triple("${k}·tan(45°)", k.toDouble(), "$k × 1 = $k"),
            Triple("${k}·sin(90°) + cos(0°)", (k + 1).toDouble(), "$k × 1 + 1 = ${k + 1}"),
            Triple("sin(30°) + cos(60°) + $k", (k + 1).toDouble(), "0.5 + 0.5 + $k = ${k + 1}")
        )
        val pick = variants.random(rng)
        return MathQuestion(
            id, "Trigonometry", MathDifficulty.ADVANCED, pick.first,
            "Evaluate ${pick.first}", "${pick.first}-এর মান কত?",
            pick.second, formatNumber(pick.second),
            listOf(pick.third), listOf(pick.third)
        )
    }

    private fun genGeometry(difficulty: MathDifficulty, rng: Random, id: String): MathQuestion {
        return when (rng.nextInt(3)) {
            0 -> {
                val b = rng.nextInt(4, 28) * 2
                val h = rng.nextInt(4, 24)
                val area = (b * h) / 2
                MathQuestion(
                    id, "Geometry", difficulty, "Δ base=$b, height=$h",
                    "Find triangle area with base=$b and height=$h",
                    "ভূমি=$b ও উচ্চতা=$h হলে ত্রিভুজের ক্ষেত্রফল কত?",
                    area.toDouble(), "$area",
                    listOf("Area = ½ × $b × $h = $area"),
                    listOf("ক্ষেত্রফল = ½ × $b × $h = $area")
                )
            }
            1 -> {
                val scale = rng.nextInt(1, 10)
                val triples = listOf(Triple(3, 4, 5), Triple(5, 12, 13), Triple(8, 15, 17)).random(rng)
                val a = triples.first * scale
                val b = triples.second * scale
                val c = triples.third * scale
                MathQuestion(
                    id, "Geometry", difficulty, "√($a² + $b²)",
                    "Find right-triangle hypotenuse for sides $a and $b",
                    "সমকোণী ত্রিভুজের দুটি বাহু $a ও $b হলে অতিভুজ কত?",
                    c.toDouble(), "$c",
                    listOf("c² = $a² + $b² = ${a * a + b * b}", "c = √${a * a + b * b} = $c"),
                    listOf("c² = $a² + $b² = ${a * a + b * b}", "c = √${a * a + b * b} = $c")
                )
            }
            else -> {
                val l = rng.nextInt(6, 30)
                val w = rng.nextInt(4, 22)
                val perim = 2 * (l + w)
                MathQuestion(
                    id, "Geometry", difficulty, "Rectangle ${l}×${w} perimeter",
                    "Find perimeter of rectangle with length=$l, width=$w",
                    "দৈর্ঘ্য=$l ও প্রস্থ=$w হলে আয়তক্ষেত্রের পরিসীমা কত?",
                    perim.toDouble(), "$perim",
                    listOf("Perimeter = 2 × ($l + $w) = $perim"),
                    listOf("পরিসীমা = ২ × ($l + $w) = $perim")
                )
            }
        }
    }

    private fun genCalculus(rng: Random, id: String): MathQuestion {
        val a = rng.nextInt(2, 8)
        val b = rng.nextInt(2, 12)
        val c = rng.nextInt(1, 15)
        val xVal = rng.nextInt(1, 7)
        // d/dx(ax^2 + bx + c) = 2ax + b
        val ans = 2 * a * xVal + b
        return MathQuestion(
            id, "Calculus", MathDifficulty.ADVANCED, "d/dx(${a}x² + ${b}x + $c) at x=$xVal",
            "Find derivative of ${a}x² + ${b}x + $c at x = $xVal",
            "x = $xVal বিন্দুতে ${a}x² + ${b}x + $c-এর অন্তরক সহগ কত?",
            ans.toDouble(), "$ans",
            listOf("d/dx = ${2 * a}x + $b", "Substitute x=$xVal: ${2 * a}($xVal) + $b = $ans"),
            listOf("অন্তরকলন = ${2 * a}x + $b", "x=$xVal বসিয়ে: ${2 * a}($xVal) + $b = $ans")
        )
    }

    private fun genStatistics(rng: Random, id: String): MathQuestion {
        val meanTarget = rng.nextInt(10, 45)
        val d1 = rng.nextInt(2, 9)
        val d2 = rng.nextInt(2, 9)
        val nums = listOf(meanTarget - d1, meanTarget + d1, meanTarget - d2, meanTarget + d2).shuffled(rng)
        return MathQuestion(
            id, "Statistics", MathDifficulty.MEDIUM, "mean(${nums.joinToString(", ")})",
            "Find the mean of: ${nums.joinToString(", ")}",
            "গড় নির্ণয় করো: ${nums.joinToString(", ")}",
            meanTarget.toDouble(), "$meanTarget",
            listOf("Sum = ${nums.sum()}", "Mean = ${nums.sum()} ÷ 4 = $meanTarget"),
            listOf("সমষ্টি = ${nums.sum()}", "গড় = ${nums.sum()} ÷ ৪ = $meanTarget")
        )
    }

    private fun genMentalMath(rng: Random, id: String): MathQuestion {
        return when (rng.nextInt(3)) {
            0 -> {
                val k = rng.nextInt(12, 88)
                val ans = 99 * k
                MathQuestion(
                    id, "Mental Mathematics", MathDifficulty.MEDIUM, "99 × $k",
                    "Mental trick: 99 × $k", "দ্রুত হিসাব করো: ৯৯ × $k",
                    ans.toDouble(), "$ans",
                    listOf("100 × $k - $k = ${100 * k} - $k = $ans"),
                    listOf("১০০ × $k - $k = ${100 * k} - $k = $ans")
                )
            }
            1 -> {
                val tens = rng.nextInt(2, 10)
                val n = tens * 10 + 5
                val ans = n * n
                MathQuestion(
                    id, "Mental Mathematics", MathDifficulty.MEDIUM, "$n²",
                    "Square of number ending in 5: $n²", "বর্গ বের করো: $n²",
                    ans.toDouble(), "$ans",
                    listOf("${tens} × ${tens + 1} = ${tens * (tens + 1)}, append 25 → $ans"),
                    listOf("${tens} × ${tens + 1} = ${tens * (tens + 1)}, শেষে ২৫ বসিয়ে → $ans")
                )
            }
            else -> {
                val k = rng.nextInt(4, 32)
                val rhs = k * 4
                val ans = 25 * rhs
                MathQuestion(
                    id, "Mental Mathematics", MathDifficulty.MEDIUM, "25 × $rhs",
                    "Fast multiply: 25 × $rhs", "দ্রুত গুণ করো: ২৫ × $rhs",
                    ans.toDouble(), "$ans",
                    listOf("25 × 4 × $k = 100 × $k = $ans"),
                    listOf("২৫ × ৪ × $k = ১০০ × $k = $ans")
                )
            }
        }
    }

    private fun genLogicalMath(rng: Random, id: String): MathQuestion {
        val start = rng.nextInt(3, 25)
        val diff = rng.nextInt(3, 14)
        val seq = List(4) { start + it * diff }
        val nextTerm = start + 4 * diff
        return MathQuestion(
            id, "Logical Mathematics", MathDifficulty.HARD, "${seq.joinToString(", ")}, ?",
            "Find next number in sequence: ${seq.joinToString(", ")}, ?",
            "ধারাটির পরবর্তী সংখ্যা কত: ${seq.joinToString(", ")}, ?",
            nextTerm.toDouble(), "$nextTerm",
            listOf("Common difference d = +$diff", "${seq.last()} + $diff = $nextTerm"),
            listOf("প্রতি ধাপে বৃদ্ধি +$diff", "${seq.last()} + $diff = $nextTerm")
        )
    }

    fun isAnswerCorrect(userInput: String, expectedValue: Double): Boolean {
        val cleaned = userInput.trim()
        if (cleaned.isEmpty()) return false
        val parsed = try {
            if (cleaned.contains("/")) {
                val p = cleaned.split("/")
                if (p.size == 2) p[0].toDouble() / p[1].toDouble() else Double.NaN
            } else {
                cleaned.toDouble()
            }
        } catch (_: Exception) {
            Double.NaN
        }
        if (parsed.isNaN()) return false
        return abs(parsed - expectedValue) < 0.01
    }
}
