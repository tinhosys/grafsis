package br.com.grafsis.app.data

import org.json.JSONObject
import kotlin.math.max

data class Material3D(
    val id: String,
    val label: String,
    val pricePerKg: Double,
    val factor: Double
)

data class Quality3D(
    val id: String,
    val label: String,
    val factor: Double
)

data class ColorOption3D(
    val qty: Int,
    val extraPct: Double,
    val label: String
)

data class Pricing3DConfig(
    val machineHourRate: Double = Pricing3D.MACHINE_HOUR_RATE,
    val wastePercent: Double = Pricing3D.WASTE_PERCENT,
    val defaultMarkupPercent: Double = Pricing3D.DEFAULT_MARKUP_PERCENT,
    val materials: List<Material3D> = Pricing3D.materials
)

data class Calc3DResult(
    val unitCost: Double,
    val unitSale: Double,
    val totalSale: Double,
    val finalTotal: Double,
    val discountPct: Double,
    val discountInvalid: Boolean,
    val materialCost: Double,
    val machineCost: Double,
    val totalHours: Double
)

object Pricing3D {
    const val MACHINE_HOUR_RATE = 8.00
    const val WASTE_PERCENT = 10.0
    const val DEFAULT_MARKUP_PERCENT = 120.0

    val materials = listOf(
        Material3D("PLA", "PLA (Padrão / Uso Geral)", 110.0, 1.00),
        Material3D("PETG", "PETG (Resistente / Externo)", 135.0, 1.15),
        Material3D("ABS", "ABS (Alta Temp. / Técnico)", 145.0, 1.25),
        Material3D("TPU", "TPU / PTU (Flexível)", 190.0, 1.40),
        Material3D("PLA_SILK", "PLA Silk / Especial", 155.0, 1.20),
        Material3D("RESINA", "Resina SLA (Alta Precisão)", 240.0, 1.50)
    )

    val defaultConfig = Pricing3DConfig(
        machineHourRate = MACHINE_HOUR_RATE,
        wastePercent = WASTE_PERCENT,
        defaultMarkupPercent = DEFAULT_MARKUP_PERCENT,
        materials = materials
    )

    val qualities = listOf(
        Quality3D("rascunho", "Rascunho (0.28mm)", 0.90),
        Quality3D("padrao", "Padrão (0.20mm)", 1.00),
        Quality3D("alta", "Alta Qualidade (0.12mm)", 1.25),
        Quality3D("ultra", "Ultra Fina (0.08mm)", 1.45)
    )

    val colors = listOf(
        ColorOption3D(1, 0.0, "1 Cor (Monocromático)"),
        ColorOption3D(2, 15.0, "2 Cores (+15% purga)"),
        ColorOption3D(3, 25.0, "3 Cores (+25% AMS)"),
        ColorOption3D(4, 35.0, "4 Cores (+35% AMS)"),
        ColorOption3D(5, 50.0, "5+ Cores (+50% Multi)")
    )

    fun configToJson(config: Pricing3DConfig): JSONObject {
        val matsObj = JSONObject()
        config.materials.forEach { m ->
            matsObj.put(
                m.id,
                JSONObject().apply {
                    put("label", m.label)
                    put("pricePerKg", m.pricePerKg)
                    put("factor", m.factor)
                }
            )
        }
        return JSONObject().apply {
            put("machineHourRate", config.machineHourRate)
            put("wastePercent", config.wastePercent)
            put("defaultMarkupPercent", config.defaultMarkupPercent)
            put("materials", matsObj)
        }
    }

    fun configFromJson(json: JSONObject?): Pricing3DConfig {
        if (json == null) return defaultConfig
        val matsJson = json.optJSONObject("materials")
        val mergedMats = materials.map { def ->
            val savedMat = matsJson?.optJSONObject(def.id)
            if (savedMat != null) {
                def.copy(
                    pricePerKg = savedMat.optDouble("pricePerKg", def.pricePerKg).takeIf { !it.isNaN() && it > 0 } ?: def.pricePerKg,
                    factor = savedMat.optDouble("factor", def.factor).takeIf { !it.isNaN() && it > 0 } ?: def.factor
                )
            } else {
                def
            }
        }
        return Pricing3DConfig(
            machineHourRate = json.optDouble("machineHourRate", MACHINE_HOUR_RATE).takeIf { !it.isNaN() && it >= 0 } ?: MACHINE_HOUR_RATE,
            wastePercent = json.optDouble("wastePercent", WASTE_PERCENT).takeIf { !it.isNaN() && it >= 0 } ?: WASTE_PERCENT,
            defaultMarkupPercent = json.optDouble("defaultMarkupPercent", DEFAULT_MARKUP_PERCENT).takeIf { !it.isNaN() && it >= 0 } ?: DEFAULT_MARKUP_PERCENT,
            materials = mergedMats
        )
    }

    fun calculate(
        material: Material3D,
        quality: Quality3D,
        color: ColorOption3D,
        grams: Double,
        hours: Double,
        minutes: Double,
        qty: Int,
        markupPercent: Double = DEFAULT_MARKUP_PERCENT,
        customFinalTotal: Double? = null,
        config: Pricing3DConfig = defaultConfig
    ): Calc3DResult {
        val safeGrams = max(0.0, grams)
        val totalHours = max(0.0, hours) + (max(0.0, minutes) / 60.0)
        val safeQty = max(1, qty)

        val effectiveGrams = safeGrams * (1.0 + max(0.0, config.wastePercent) / 100.0)
        val materialCost = (effectiveGrams / 1000.0) * material.pricePerKg
        val machineCost = totalHours * max(0.0, config.machineHourRate)
        val baseCost = (materialCost + machineCost) * material.factor * quality.factor
        val colorMult = 1.0 + (color.extraPct / 100.0)
        val unitCost = baseCost * colorMult
        val unitSale = unitCost * (1.0 + max(0.0, markupPercent) / 100.0)
        val totalSale = unitSale * safeQty

        var finalTotal = totalSale
        var discountPct = 0.0
        var discountInvalid = false

        if (customFinalTotal != null && customFinalTotal > 0.0 && totalSale > 0.0) {
            finalTotal = customFinalTotal
            if (customFinalTotal < totalSale) {
                discountPct = ((totalSale - customFinalTotal) / totalSale) * 100.0
                if (discountPct > 50.0001) {
                    discountInvalid = true
                }
            }
        }

        return Calc3DResult(
            unitCost = unitCost,
            unitSale = unitSale,
            totalSale = totalSale,
            finalTotal = finalTotal,
            discountPct = discountPct,
            discountInvalid = discountInvalid,
            materialCost = materialCost,
            machineCost = machineCost,
            totalHours = totalHours
        )
    }
}
