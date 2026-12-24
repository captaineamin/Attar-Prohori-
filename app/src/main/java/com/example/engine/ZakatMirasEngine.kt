package com.example.engine

import kotlin.math.roundToLong

/**
 * 100% Offline Zakat, Sadaqatul Fitr & Classical Miras (Islamic Inheritance) Calculator.
 */
object ZakatMirasEngine {

    const val NISAB_GOLD_GRAMS = 87.48
    const val NISAB_SILVER_GRAMS = 612.36

    data class ZakatInput(
        val cashAndBank: Double = 0.0,
        val goldGrams: Double = 0.0,
        val silverGrams: Double = 0.0,
        val investmentsAndShares: Double = 0.0,
        val businessInventory: Double = 0.0,
        val receivableDebts: Double = 0.0,
        val immediateLiabilities: Double = 0.0,
        val goldPricePerGram: Double = 11500.0,
        val silverPricePerGram: Double = 165.0,
        val useSilverNisab: Boolean = true,
        val familyMembersForFitr: Int = 1,
        val fitrPerPerson: Double = 115.0
    )

    data class ZakatResult(
        val grossAssets: Double,
        val netZakatableWealth: Double,
        val nisabThreshold: Double,
        val isZakatDue: Boolean,
        val zakatPayable: Double,
        val fitrPayable: Double,
        val totalCharitableDue: Double
    )

    private fun Double.finiteNonNegative(): Double = if (isFinite()) coerceAtLeast(0.0) else 0.0

    fun calculateZakat(input: ZakatInput): ZakatResult {
        val goldPrice = input.goldPricePerGram.finiteNonNegative()
        val silverPrice = input.silverPricePerGram.finiteNonNegative()
        val goldValue = input.goldGrams.finiteNonNegative() * goldPrice
        val silverValue = input.silverGrams.finiteNonNegative() * silverPrice
        val gross = (
            input.cashAndBank.finiteNonNegative() +
                goldValue +
                silverValue +
                input.investmentsAndShares.finiteNonNegative() +
                input.businessInventory.finiteNonNegative() +
                input.receivableDebts.finiteNonNegative()
            )
        val net = (gross - input.immediateLiabilities.finiteNonNegative()).coerceAtLeast(0.0)
        val nisab = if (input.useSilverNisab) {
            NISAB_SILVER_GRAMS * silverPrice
        } else {
            NISAB_GOLD_GRAMS * goldPrice
        }
        val isDue = net >= nisab && net > 0.0
        val zakat = if (isDue) net * 0.025 else 0.0
        val fitr = input.familyMembersForFitr.coerceAtLeast(0) * input.fitrPerPerson.finiteNonNegative()
        return ZakatResult(
            grossAssets = gross,
            netZakatableWealth = net,
            nisabThreshold = nisab,
            isZakatDue = isDue,
            zakatPayable = zakat,
            fitrPayable = fitr,
            totalCharitableDue = zakat + fitr
        )
    }

    enum class DeceasedSpouse {
        NONE,
        HUSBAND_DIED_LEAVE_WIFE,
        WIFE_DIED_LEAVE_HUSBAND
    }

    data class MirasInput(
        val netEstateValue: Double,
        val spouseState: DeceasedSpouse = DeceasedSpouse.NONE,
        val wifeCount: Int = 1,
        val fatherAlive: Boolean = false,
        val motherAlive: Boolean = false,
        val sonsCount: Int = 0,
        val daughtersCount: Int = 0,
        val fullBrothersCount: Int = 0,
        val fullSistersCount: Int = 0
    )

    data class HeirShare(
        val heirLabel: String,
        val count: Int,
        val shareFractionLabel: String,
        val percentage: Double,
        val totalAmount: Double,
        val perPersonAmount: Double,
        val ruleApplied: String
    )

    data class MirasResult(
        val shares: List<HeirShare>,
        val awlApplied: Boolean,
        val raddApplied: Boolean,
        val distributedTotal: Double,
        val note: String
    )

    /**
     * Resolves classical Sunni Miras (Faraid + Asabah + Awl + Radd) offline.
     */
    fun calculateMiras(input: MirasInput): MirasResult {
        val estate = input.netEstateValue.finiteNonNegative()
        val sons = input.sonsCount.coerceAtLeast(0)
        val daughters = input.daughtersCount.coerceAtLeast(0)
        val hasChildren = sons > 0 || daughters > 0
        val siblingsCount = input.fullBrothersCount.coerceAtLeast(0) + input.fullSistersCount.coerceAtLeast(0)

        data class RawEntry(
            val label: String,
            val count: Int,
            val fixedShare: Double,
            val isSpouse: Boolean,
            val rule: String,
            val fractionStr: String
        )

        val entries = ArrayList<RawEntry>()

        // 1. Spouse fixed share (does NOT receive Radd)
        when (input.spouseState) {
            DeceasedSpouse.WIFE_DIED_LEAVE_HUSBAND -> {
                val share = if (hasChildren) 0.25 else 0.50
                val frac = if (hasChildren) "1/4" else "1/2"
                entries.add(RawEntry("Husband", 1, share, true, if (hasChildren) "Children present" else "No descendants", frac))
            }
            DeceasedSpouse.HUSBAND_DIED_LEAVE_WIFE -> {
                val wives = input.wifeCount.coerceIn(1, 4)
                val share = if (hasChildren) 0.125 else 0.25
                val frac = if (hasChildren) "1/8" else "1/4"
                entries.add(RawEntry(if (wives > 1) "Wives" else "Wife", wives, share, true, if (hasChildren) "Children present" else "No descendants", frac))
            }
            DeceasedSpouse.NONE -> Unit
        }

        // 2. Parents fixed shares
        if (input.fatherAlive) {
            val fatherFixed = 1.0 / 6.0
            entries.add(RawEntry("Father", 1, fatherFixed, false, if (sons > 0) "Fixed 1/6 (son present)" else "1/6 + Asabah if residual", "1/6"))
        }
        if (input.motherAlive) {
            val reduced = hasChildren || siblingsCount >= 2
            val motherShare = if (reduced) 1.0 / 6.0 else 1.0 / 3.0
            entries.add(RawEntry("Mother", 1, motherShare, false, if (reduced) "1/6 (child or 2+ siblings)" else "1/3 (no child / <2 siblings)", if (reduced) "1/6" else "1/3"))
        }

        // 3. Daughters without Sons (fixed share)
        if (daughters > 0 && sons == 0) {
            val daughterShare = if (daughters == 1) 0.5 else (2.0 / 3.0)
            entries.add(
                RawEntry(
                    if (daughters == 1) "Daughter" else "Daughters",
                    daughters,
                    daughterShare,
                    false,
                    if (daughters == 1) "Sole daughter (1/2)" else "Multiple daughters (2/3)",
                    if (daughters == 1) "1/2" else "2/3"
                )
            )
        }

        // 4. Kalalah Siblings if no children and no father
        val brothers = input.fullBrothersCount.coerceAtLeast(0)
        val sisters = input.fullSistersCount.coerceAtLeast(0)
        if (!hasChildren && !input.fatherAlive && brothers == 0 && sisters > 0) {
            val sShare = if (sisters == 1) 0.5 else (2.0 / 3.0)
            entries.add(
                RawEntry(
                    if (sisters == 1) "Full Sister" else "Full Sisters",
                    sisters,
                    sShare,
                    false,
                    "Kalalah fixed share",
                    if (sisters == 1) "1/2" else "2/3"
                )
            )
        }

        val fixedSum = entries.sumOf { it.fixedShare }
        var awlApplied = false
        var raddApplied = false
        val finalShares = LinkedHashMap<String, Double>()
        val finalMeta = LinkedHashMap<String, Triple<Int, String, String>>()

        entries.forEach { e ->
            finalShares[e.label] = e.fixedShare
            finalMeta[e.label] = Triple(e.count, e.fractionStr, e.rule)
        }

        if (fixedSum > 1.0 + 1e-6) {
            // Awl: proportional normalization across all fixed heirs
            awlApplied = true
            for ((k, v) in finalShares) {
                finalShares[k] = v / fixedSum
            }
        } else {
            val residual = (1.0 - fixedSum).coerceAtLeast(0.0)
            if (residual > 1e-6) {
                when {
                    // Sons & Daughters share residual 2:1 as Asabah
                    sons > 0 -> {
                        val totalUnits = (sons * 2) + daughters
                        val sonTotal = residual * (sons * 2.0 / totalUnits.toDouble())
                        finalShares["Son" + if (sons > 1) "s" else ""] = sonTotal
                        finalMeta["Son" + if (sons > 1) "s" else ""] = Triple(sons, "Asabah", "2:1 residual with children")
                        if (daughters > 0) {
                            val dTotal = residual * (daughters.toDouble() / totalUnits.toDouble())
                            finalShares["Daughter" + if (daughters > 1) "s" else ""] = dTotal
                            finalMeta["Daughter" + if (daughters > 1) "s" else ""] = Triple(daughters, "Asabah", "2:1 residual with sons")
                        }
                    }
                    // Father takes residual as Asabah when no sons
                    input.fatherAlive -> {
                        finalShares["Father"] = (finalShares["Father"] ?: 0.0) + residual
                        finalMeta["Father"] = Triple(1, "1/6 + Asabah", "Fixed 1/6 plus remaining residue")
                    }
                    // Full siblings when no children & no father
                    !hasChildren && !input.fatherAlive && brothers > 0 -> {
                        val units = (brothers * 2) + sisters
                        val bShare = residual * (brothers * 2.0 / units.toDouble())
                        val bLabel = if (brothers > 1) "Full Brothers" else "Full Brother"
                        finalShares[bLabel] = bShare
                        finalMeta[bLabel] = Triple(brothers, "Asabah", "Kalalah residual (2:1)")
                        if (sisters > 0) {
                            val sShare = residual * (sisters.toDouble() / units.toDouble())
                            val sLabel = if (sisters > 1) "Full Sisters" else "Full Sister"
                            finalShares[sLabel] = sShare
                            finalMeta[sLabel] = Triple(sisters, "Asabah", "Kalalah residual with brother")
                        }
                    }
                    // Radd: return surplus proportionally to non-spouse blood Quranic heirs
                    else -> {
                        val nonSpouseEntries = entries.filter { !it.isSpouse }
                        val nonSpouseSum = nonSpouseEntries.sumOf { finalShares[it.label] ?: 0.0 }
                        if (nonSpouseSum > 1e-6) {
                            raddApplied = true
                            val targetNonSpouse = 1.0 - entries.filter { it.isSpouse }.sumOf { finalShares[it.label] ?: 0.0 }
                            nonSpouseEntries.forEach { e ->
                                val cur = finalShares[e.label] ?: 0.0
                                finalShares[e.label] = cur * (targetNonSpouse / nonSpouseSum)
                                val meta = finalMeta[e.label] ?: Triple(e.count, e.fractionStr, e.rule)
                                finalMeta[e.label] = Triple(meta.first, "${meta.second} + Radd", "${meta.third} (Radd surplus)")
                            }
                        }
                    }
                }
            }
        }

        val shareList = finalShares.entries.map { (label, frac) ->
            val meta = finalMeta[label] ?: Triple(1, "-", "")
            val amt = estate * frac
            HeirShare(
                heirLabel = label,
                count = meta.first,
                shareFractionLabel = meta.second,
                percentage = (frac * 10000.0).roundToLong() / 100.0,
                totalAmount = amt,
                perPersonAmount = if (meta.first > 0) amt / meta.first else amt,
                ruleApplied = meta.third
            )
        }

        val totalDist = shareList.sumOf { it.totalAmount }
        val note = when {
            shareList.isEmpty() -> "Select at least one eligible heir to compute shares."
            awlApplied -> "Awl applied: total fixed shares exceeded 100%, so shares were proportionally balanced."
            raddApplied -> "Radd applied: remaining surplus returned proportionally to eligible blood heirs (excluding spouse)."
            else -> "Standard Faraid & Asabah distribution calculated offline."
        }

        return MirasResult(
            shares = shareList,
            awlApplied = awlApplied,
            raddApplied = raddApplied,
            distributedTotal = totalDist,
            note = note
        )
    }
}
