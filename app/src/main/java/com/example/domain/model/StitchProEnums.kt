package com.example.domain.model

enum class MeasurementUnit(val code: String, val label: String, val shortLabel: String) {
    INCHES("IN", "Inches (in)", "in"),
    CENTIMETERS("CM", "Centimetres (cm)", "cm");

    companion object {
        fun fromCode(code: String?): MeasurementUnit =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: INCHES
    }
}

enum class ThemeMode(val code: String, val label: String) {
    SYSTEM("SYSTEM", "System Default"),
    LIGHT("LIGHT", "Atelier Cream (Light)"),
    DARK("DARK", "Midnight Charcoal (Dark)");

    companion object {
        fun fromCode(code: String?): ThemeMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
    }
}

enum class ClothingCategory(val displayName: String) {
    NATIVE_WEAR("Native wear"),
    SENATOR("Senator outfits"),
    AGBADA("Agbada"),
    KAFTAN("Kaftan"),
    SUITS("Suits"),
    SHIRTS("Shirts"),
    TROUSERS("Trousers"),
    DRESSES("Dresses"),
    SKIRTS("Skirts"),
    BLOUSES("Blouses"),
    CHILDRENS("Children's clothing"),
    WEDDING("Wedding outfits"),
    UNIFORMS("Uniforms"),
    OTHER("Other custom designs");

    companion object {
        fun allNames(): List<String> = entries.map { it.displayName }
    }
}

enum class OrderStatus(
    val stepIndex: Int,
    val label: String,
    val isActiveProgress: Boolean
) {
    ORDER_RECEIVED(1, "Order Received", true),
    AWAITING_MATERIALS(2, "Awaiting Materials", true),
    READY_FOR_CUTTING(3, "Ready for Cutting", true),
    CUTTING_IN_PROGRESS(4, "Cutting in Progress", true),
    SEWING_IN_PROGRESS(5, "Sewing in Progress", true),
    FINISHING(6, "Finishing", true),
    QUALITY_CHECK(7, "Quality Check", true),
    READY_FOR_COLLECTION(8, "Ready for Collection", true),
    DELIVERED(9, "Delivered", false),
    CANCELLED(10, "Cancelled", false);

    companion object {
        val workflowSteps: List<OrderStatus> = entries.filter { it != CANCELLED }

        fun fromName(name: String?): OrderStatus =
            entries.firstOrNull { it.name == name || it.label.equals(name, ignoreCase = true) }
                ?: ORDER_RECEIVED
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    BANK_TRANSFER("Bank Transfer"),
    POS("POS"),
    OTHER("Other");

    companion object {
        fun allLabels(): List<String> = entries.map { it.label }
    }
}

enum class PaymentType(val label: String) {
    DEPOSIT("Deposit"),
    PART_PAYMENT("Part Payment"),
    FULL_PAYMENT("Full Payment"),
    AUTHORISED_ADJUSTMENT("Authorised Adjustment")
}

enum class InventoryCategory(val label: String) {
    FABRICS("Fabrics"),
    THREADS("Threads"),
    BUTTONS("Buttons"),
    ZIPS("Zips"),
    NEEDLES("Needles"),
    LININGS("Linings"),
    INTERFACING("Interfacing"),
    OTHER("Other accessories");

    companion object {
        fun allLabels(): List<String> = entries.map { it.label }
    }
}

enum class ExpenseCategory(val label: String) {
    FABRIC_PURCHASES("Fabric purchases"),
    THREAD_PURCHASES("Thread purchases"),
    ELECTRICITY("Electricity"),
    TRANSPORTATION("Transportation"),
    MACHINE_MAINTENANCE("Machine maintenance"),
    STAFF_PAYMENTS("Staff payments"),
    SHOP_RENT("Shop rent"),
    OTHER("Other expenses");

    companion object {
        fun allLabels(): List<String> = entries.map { it.label }
    }
}

enum class CurrencyOption(val symbol: String, val code: String, val label: String) {
    NGN("₦", "NGN", "Nigerian Naira (₦)"),
    USD("$", "USD", "US Dollar ($)"),
    GBP("£", "GBP", "British Pound (£)"),
    EUR("€", "EUR", "Euro (€)"),
    GHS("₵", "GHS", "Ghanaian Cedi (₵)"),
    KES("KSh", "KES", "Kenyan Shilling (KSh)"),
    ZAR("R", "ZAR", "South African Rand (R)");
}

data class CustomMeasurementField(
    val name: String,
    val value: String
)
