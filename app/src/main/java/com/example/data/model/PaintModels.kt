package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PaintCategory(val title: String, val subtitle: String) {
    ALL("All Products", "Complete Mary Kom Paint Range"),
    WOOD_COATINGS("Wood Coatings", "Sealers & Base Wood Protection"),
    PAINT_THINNERS("Paint Thinners", "Industrial Solvents & Thinners"),
    MELAMINE_WOOD_COATINGS("Melamine Wood Coatings", "High-Clarity Wood Finishes"),
    OTHER_PRODUCTS("Other Products", "Matt & Satin Lacquer Finishes")
}

enum class PackUnit(val label: String, val shortLabel: String, val litresPerUnit: Int) {
    LITRE("1 Litre Tin", "Litre", 1),
    BUCKET("20L Bucket", "Bucket (20L)", 20),
    DRUM("200L Drum", "Drum (200L)", 200)
}

enum class PaymentMethod(val wireValue: String, val displayTitle: String, val subtitle: String) {
    COD("COD", "Cash on Delivery (COD)", "Pay cash or UPI upon delivery anywhere in India"),
    PAYTM("Paytm", "Paytm / UPI Payment", "Pay directly to Nitin Garg (9627439000) via Paytm/UPI")
}

enum class OrderStatus(val wireValue: String) {
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    DISPATCHED("Dispatched"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    companion object {
        fun fromWire(value: String): OrderStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: PENDING
    }
}

enum class InquiryStatus(val wireValue: String) {
    NEW("New"),
    CONTACTED("Contacted"),
    CLOSED("Closed");

    companion object {
        fun fromWire(value: String): InquiryStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: NEW
    }
}

@Immutable
data class PaintProduct(
    val id: String,
    val name: String,
    val category: PaintCategory,
    val pricePerLitre: Int,
    @DrawableRes val imageRes: Int,
    val badge: String,
    val finishType: String,
    val description: String,
    val highlights: List<String>
) {
    fun priceForUnit(unit: PackUnit): Int = pricePerLitre * unit.litresPerUnit
}

@Immutable
data class CartItem(
    val product: PaintProduct,
    val unit: PackUnit,
    val quantity: Int
) {
    val lineKey: String get() = "${product.id}_${unit.name}"
    val totalLitres: Int get() = unit.litresPerUnit * quantity
    val totalPrice: Int get() = product.priceForUnit(unit) * quantity

    fun toLineItemWire(): String =
        "${product.id}|${product.name}|${unit.shortLabel}|$quantity|${product.priceForUnit(unit)}|$totalPrice"

    fun toReadableLine(): String =
        "${product.name} ($quantity × ${unit.shortLabel} = ${totalLitres}L) — ₹$totalPrice"
}

@Immutable
@Keep
@IgnoreExtraProperties
data class PaintOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val addressLine: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val itemsSummary: String = "",
    val lineItems: List<String> = emptyList(),
    val itemCount: Long = 0L,
    val totalLitres: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.COD.wireValue,
    val status: String = OrderStatus.PENDING.wireValue,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class PaintInquiry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val inquiryNumber: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val city: String = "",
    val state: String = "",
    val productInterest: String = "",
    val estimatedQuantity: String = "",
    val message: String = "",
    val status: String = InquiryStatus.NEW.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class ShippingProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val addressLine: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
data class StoreOwnerConfig(
    val ownerName: String = "Nitin Garg",
    val ownerPhone: String = "9627439000",
    val shopName: String = "Mary Kom Paint",
    val shopLocation: String = "Hapur, Uttar Pradesh",
    val ownerAdminEmail: String = "nitingarg148@gmail.com"
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object ProductCatalog {
    val products: List<PaintProduct> = listOf(
        // 1. Wood Coatings
        PaintProduct(
            id = "pu_sealer",
            name = "P U Sealer",
            category = PaintCategory.WOOD_COATINGS,
            pricePerLitre = 230,
            imageRes = R.drawable.img_wood_coatings,
            badge = "Best Seller",
            finishType = "Polyurethane Wood Base",
            description = "High-build polyurethane wood sealer engineered for deep grain filling, fast sanding, and superior topcoat holdout on teak, sheesham, and veneer.",
            highlights = listOf(
                "Fast-drying & easy smooth sanding",
                "Seals open wood pores evenly",
                "Ideal base before PU or Melamine finish"
            )
        ),
        PaintProduct(
            id = "melamine_wood_coating",
            name = "Melamine Wood Coating",
            category = PaintCategory.WOOD_COATINGS,
            pricePerLitre = 200,
            imageRes = R.drawable.img_wood_coatings,
            badge = "Interior Pro",
            finishType = "2K Wood Coating",
            description = "Tough, stain-resistant melamine wood coating for furniture, doors, and cabinetry. Delivers rich depth and long-lasting scratch resistance.",
            highlights = listOf(
                "Heat, water & household stain resistant",
                "Crystal-clear film builds natural wood grain",
                "Available in 1L, 20L Bucket & 200L Drum"
            )
        ),
        // 2. Paint Thinners
        PaintProduct(
            id = "epoxy_thinner",
            name = "Epoxy Thinner",
            category = PaintCategory.PAINT_THINNERS,
            pricePerLitre = 90,
            imageRes = R.drawable.img_paint_thinners,
            badge = "Industrial Grade",
            finishType = "Epoxy Solvent",
            description = "Balanced pure epoxy thinner for smooth viscosity reduction, clean spray atomization, and uniform curing of epoxy primers and topcoats.",
            highlights = listOf(
                "Zero moisture blush & clean evaporation",
                "Enhances brush & spray flow",
                "Factory direct Hapur pricing"
            )
        ),
        PaintProduct(
            id = "paint_thinners",
            name = "Paint Thinners",
            category = PaintCategory.PAINT_THINNERS,
            pricePerLitre = 90,
            imageRes = R.drawable.img_paint_thinners,
            badge = "Multi-Purpose",
            finishType = "Universal Thinner",
            description = "All-purpose commercial paint thinner formulated for enamels, NC finishes, and industrial tool & spray-gun cleaning.",
            highlights = listOf(
                "Smooth dilution for enamels & primers",
                "Powerful gun & brush cleaning action",
                "Bulk Drum & Bucket supply ready"
            )
        ),
        PaintProduct(
            id = "melamyne_glossy",
            name = "Melamyne Glossy",
            category = PaintCategory.PAINT_THINNERS,
            pricePerLitre = 200,
            imageRes = R.drawable.img_paint_thinners,
            badge = "High Sheen",
            finishType = "Glossy Melamine Blend",
            description = "Precision-blended glossy melamine thinner/reducer designed to preserve mirror gloss, leveling, and clarity in melamine spray applications.",
            highlights = listOf(
                "Prevents pinholing and orange-peel",
                "Boosts mirror-gloss surface leveling",
                "Consistent Hapur batch quality"
            )
        ),
        PaintProduct(
            id = "retarder_thinner",
            name = "Retarder Thinner",
            category = PaintCategory.PAINT_THINNERS,
            pricePerLitre = 100,
            imageRes = R.drawable.img_paint_thinners,
            badge = "Humidity Control",
            finishType = "Slow-Evaporating Solvent",
            description = "Slow-drying retarder thinner that prevents blushing in humid weather and extends wet-edge open time for flawless lacquer & PU spray finishes.",
            highlights = listOf(
                "Eliminates monsoon fogging / blushing",
                "Improves flow-out in high heat",
                "Essential for mirror-smooth spray jobs"
            )
        ),
        // 3. Melamine Wood Coatings
        PaintProduct(
            id = "melamine_clear_glossy",
            name = "Melamine Clear (Glossy)",
            category = PaintCategory.MELAMINE_WOOD_COATINGS,
            pricePerLitre = 200,
            imageRes = R.drawable.img_melamine_finishes,
            badge = "Mirror Gloss",
            finishType = "Clear High-Gloss",
            description = "Ultra-clear glossy melamine topcoat that highlights natural wood figure with a brilliant, hard, glass-like protective finish.",
            highlights = listOf(
                "Non-yellowing high-clarity resin",
                "Hard scratch-resistant glossy film",
                "Ideal for dining tables, doors & panels"
            )
        ),
        PaintProduct(
            id = "melamine_paint",
            name = "Melamine Paint",
            category = PaintCategory.MELAMINE_WOOD_COATINGS,
            pricePerLitre = 175,
            imageRes = R.drawable.img_melamine_finishes,
            badge = "Value Pick",
            finishType = "Melamine Protective Coat",
            description = "Durable commercial melamine paint delivering reliable hardness, smooth leveling, and economical coverage for large carpentry & furniture projects.",
            highlights = listOf(
                "Smooth spray & brush applicability",
                "Strong adhesion on sealed wood",
                "Best value ₹175 / Litre factory rate"
            )
        ),
        // 4. Other Products
        PaintProduct(
            id = "melamine_matt",
            name = "Melamine Matt",
            category = PaintCategory.OTHER_PRODUCTS,
            pricePerLitre = 200,
            imageRes = R.drawable.img_melamine_finishes,
            badge = "Velvet Matt",
            finishType = "Dead-Matt Wood Finish",
            description = "Contemporary low-sheen melamine matt finish that gives architectural wood furniture an elegant, natural, glare-free velvety look.",
            highlights = listOf(
                "Soft zero-glare architectural sheen",
                "Resistant to water rings & hot cups",
                "Even matting without chalkiness"
            )
        ),
        PaintProduct(
            id = "satin_lacque_paint",
            name = "Satin Lacque paint",
            category = PaintCategory.OTHER_PRODUCTS,
            pricePerLitre = 150,
            imageRes = R.drawable.img_wood_coatings,
            badge = "Silky Satin",
            finishType = "Satin Lacquer",
            description = "Fast-drying satin lacquer paint combining silky mid-sheen richness with smooth touch and dependable protection for wood & craftwork.",
            highlights = listOf(
                "Rapid touch-dry turnaround",
                "Silky satin glow between matt & gloss",
                "Great for wardrobes, trim & mouldings"
            )
        )
    )
}
