package io.appfactory.chromatruelab.domain.colors

import io.appfactory.chromatruelab.domain.color.ColorScience
import io.appfactory.chromatruelab.domain.model.CatalogColorEntry
import io.appfactory.chromatruelab.domain.model.ColorCatalogSource

/**
 * Curated architectural and interior paint-shade catalog across 6 decorative families.
 */
object PaintFamilyCatalog {
    val entries: List<CatalogColorEntry> by lazy {
        whitesAndOffWhites() +
            greigesAndTaupes() +
            botanicalGreens() +
            coastalBlues() +
            warmEarthAndClay() +
            heritageAccents()
    }

    private fun paint(
        code: String,
        name: String,
        hex: Int,
        family: String,
    ): CatalogColorEntry = CatalogColorEntry(
        code = code,
        name = name,
        argb = hex,
        source = ColorCatalogSource.PAINT_FAMILY,
        familyTag = family,
        lab = ColorScience.argbToLab(hex),
    )

    private fun whitesAndOffWhites(): List<CatalogColorEntry> = listOf(
        paint("PT-01", "Swiss Coffee", 0xFFEEECE2.toInt(), "Whites & Off-Whites"),
        paint("PT-02", "Alabaster", 0xFFEDEAE0.toInt(), "Whites & Off-Whites"),
        paint("PT-03", "Chantilly Lace", 0xFFF4F6F2.toInt(), "Whites & Off-Whites"),
        paint("PT-04", "Simply White", 0xFFF4F3EA.toInt(), "Whites & Off-Whites"),
        paint("PT-05", "Pure White", 0xFFEDECE6.toInt(), "Whites & Off-Whites"),
        paint("PT-06", "Cloud White", 0xFFF1EFE7.toInt(), "Whites & Off-Whites"),
        paint("PT-07", "Dove Wing", 0xFFE6E4DC.toInt(), "Whites & Off-Whites"),
        paint("PT-08", "Creamy Linen", 0xFFEFE8D8.toInt(), "Whites & Off-Whites"),
        paint("PT-09", "Warm Chalk", 0xFFE8E2D5.toInt(), "Whites & Off-Whites"),
        paint("PT-10", "Gallery Plaster", 0xFFE4DED1.toInt(), "Whites & Off-Whites"),
        paint("PT-11", "Milk Glass", 0xFFF0F2EE.toInt(), "Whites & Off-Whites"),
        paint("PT-12", "Soft Ivory", 0xFFF3ECD8.toInt(), "Whites & Off-Whites"),
        paint("PT-13", "Crisp Linen", 0xFFF5F2E9.toInt(), "Whites & Off-Whites"),
        paint("PT-14", "Porcelain Veil", 0xFFEBEAE4.toInt(), "Whites & Off-Whites"),
        paint("PT-15", "Cotton Mist", 0xFFEAECE8.toInt(), "Whites & Off-Whites"),
    )

    private fun greigesAndTaupes(): List<CatalogColorEntry> = listOf(
        paint("PT-16", "Revere Pewter", 0xFFCCC7BA.toInt(), "Greiges & Taupes"),
        paint("PT-17", "Agreeable Gray", 0xFFD0CBC1.toInt(), "Greiges & Taupes"),
        paint("PT-18", "Accessible Beige", 0xFFD1C7B8.toInt(), "Greiges & Taupes"),
        paint("PT-19", "Pale Oak", 0xFFDDD8CD.toInt(), "Greiges & Taupes"),
        paint("PT-20", "Edgecomb Gray", 0xFFD7D1C5.toInt(), "Greiges & Taupes"),
        paint("PT-21", "Classic Gray", 0xFFDEDBD2.toInt(), "Greiges & Taupes"),
        paint("PT-22", "Balboa Mist", 0xFFCFCAC0.toInt(), "Greiges & Taupes"),
        paint("PT-23", "Chelsea Gray", 0xFF8A8882.toInt(), "Greiges & Taupes"),
        paint("PT-24", "Kendall Charcoal", 0xFF676661.toInt(), "Greiges & Taupes"),
        paint("PT-25", "Warm Stone", 0xFFAFA79B.toInt(), "Greiges & Taupes"),
        paint("PT-26", "Driftwood Taupe", 0xFF9F9689.toInt(), "Greiges & Taupes"),
        paint("PT-27", "Limestone Dust", 0xFFC4BEB4.toInt(), "Greiges & Taupes"),
        paint("PT-28", "Putty Grey", 0xFFB5AFA4.toInt(), "Greiges & Taupes"),
        paint("PT-29", "Mushroom Taupe", 0xFF9B8F82.toInt(), "Greiges & Taupes"),
        paint("PT-30", "Smoked Quartz", 0xFF777068.toInt(), "Greiges & Taupes"),
    )

    private fun botanicalGreens(): List<CatalogColorEntry> = listOf(
        paint("PT-31", "Sage Mist", 0xFFA8B3A2.toInt(), "Botanical Greens"),
        paint("PT-32", "Sea Salt", 0xFFCDD5CE.toInt(), "Botanical Greens"),
        paint("PT-33", "October Mist", 0xFFB4BDAE.toInt(), "Botanical Greens"),
        paint("PT-34", "Evergreen Fog", 0xFF949E8E.toInt(), "Botanical Greens"),
        paint("PT-35", "Clary Sage", 0xFFA5AA93.toInt(), "Botanical Greens"),
        paint("PT-36", "Dried Thyme", 0xFF7B8472.toInt(), "Botanical Greens"),
        paint("PT-37", "Rosemary", 0xFF606B59.toInt(), "Botanical Greens"),
        paint("PT-38", "Pewter Green", 0xFF5D655B.toInt(), "Botanical Greens"),
        paint("PT-39", "Retreat", 0xFF7B887F.toInt(), "Botanical Greens"),
        paint("PT-40", "Succulent Leaf", 0xFF8C9E8C.toInt(), "Botanical Greens"),
        paint("PT-41", "Mossy Glen", 0xFF6C7A5E.toInt(), "Botanical Greens"),
        paint("PT-42", "Olive Sprig", 0xFF88927B.toInt(), "Botanical Greens"),
        paint("PT-43", "Eucalyptus", 0xFF97ABA1.toInt(), "Botanical Greens"),
        paint("PT-44", "Lichen Stone", 0xFFB8BEB0.toInt(), "Botanical Greens"),
        paint("PT-45", "Fern Shadow", 0xFF4D5D4E.toInt(), "Botanical Greens"),
    )

    private fun coastalBlues(): List<CatalogColorEntry> = listOf(
        paint("PT-46", "Hale Navy", 0xFF3E4855.toInt(), "Coastal Blues"),
        paint("PT-47", "Naval", 0xFF2F3D4C.toInt(), "Coastal Blues"),
        paint("PT-48", "Rainwashed", 0xFFC2D0CA.toInt(), "Coastal Blues"),
        paint("PT-49", "Quietude", 0xFFADBEB8.toInt(), "Coastal Blues"),
        paint("PT-50", "Palladian Blue", 0xFFBCD0CA.toInt(), "Coastal Blues"),
        paint("PT-51", "Wythe Blue", 0xFFA6BEB8.toInt(), "Coastal Blues"),
        paint("PT-52", "Boothbay Gray", 0xFF9BAAB0.toInt(), "Coastal Blues"),
        paint("PT-53", "Van Deusen Blue", 0xFF465B6E.toInt(), "Coastal Blues"),
        paint("PT-54", "Slate Teal", 0xFF56747D.toInt(), "Coastal Blues"),
        paint("PT-55", "Aegean Mist", 0xFF7B9BA3.toInt(), "Coastal Blues"),
        paint("PT-56", "Harbor Fog", 0xFFB5C4CC.toInt(), "Coastal Blues"),
        paint("PT-57", "Stormy Sky", 0xFF697B89.toInt(), "Coastal Blues"),
        paint("PT-58", "Chambray", 0xFF8CA2B6.toInt(), "Coastal Blues"),
        paint("PT-59", "Mineral Blue", 0xFF708B9C.toInt(), "Coastal Blues"),
        paint("PT-60", "Deep Tide", 0xFF354F5E.toInt(), "Coastal Blues"),
    )

    private fun warmEarthAndClay(): List<CatalogColorEntry> = listOf(
        paint("PT-61", "Terracotta Clay", 0xFFB76E55.toInt(), "Warm Earth & Clay"),
        paint("PT-62", "Cavern Clay", 0xFFAC6B53.toInt(), "Warm Earth & Clay"),
        paint("PT-63", "Redend Point", 0xFFAC8B7B.toInt(), "Warm Earth & Clay"),
        paint("PT-64", "Baked Sienna", 0xFFA25A3E.toInt(), "Warm Earth & Clay"),
        paint("PT-65", "Desert Ochre", 0xFFC69963.toInt(), "Warm Earth & Clay"),
        paint("PT-66", "Sunbaked Adobe", 0xFFC48668.toInt(), "Warm Earth & Clay"),
        paint("PT-67", "Spiced Amber", 0xFFB87846.toInt(), "Warm Earth & Clay"),
        paint("PT-68", "Warm Umber", 0xFF7B5D4A.toInt(), "Warm Earth & Clay"),
        paint("PT-69", "Sandstone", 0xFFD0B89E.toInt(), "Warm Earth & Clay"),
        paint("PT-70", "Canyon Rust", 0xFF964B38.toInt(), "Warm Earth & Clay"),
        paint("PT-71", "Ochre Clay", 0xFFB98B5A.toInt(), "Warm Earth & Clay"),
        paint("PT-72", "Toasted Almond", 0xFFB69B82.toInt(), "Warm Earth & Clay"),
        paint("PT-73", "Raw Linen", 0xFFD9CAB3.toInt(), "Warm Earth & Clay"),
        paint("PT-74", "Caramel Suede", 0xFF9F7151.toInt(), "Warm Earth & Clay"),
        paint("PT-75", "Espresso Bean", 0xFF4F3D34.toInt(), "Warm Earth & Clay"),
    )

    private fun heritageAccents(): List<CatalogColorEntry> = listOf(
        paint("PT-76", "Iron Ore", 0xFF434341.toInt(), "Heritage Accents"),
        paint("PT-77", "Urbane Bronze", 0xFF54504A.toInt(), "Heritage Accents"),
        paint("PT-78", "Wrought Iron", 0xFF4A4B4D.toInt(), "Heritage Accents"),
        paint("PT-79", "Tricorn Black", 0xFF2F2F30.toInt(), "Heritage Accents"),
        paint("PT-80", "Crushed Plum", 0xFF5E3B4A.toInt(), "Heritage Accents"),
        paint("PT-81", "Oxblood", 0xFF5A2A2B.toInt(), "Heritage Accents"),
        paint("PT-82", "Heritage Burgundy", 0xFF6B2D35.toInt(), "Heritage Accents"),
        paint("PT-83", "Brass Patina", 0xFF8C7A4B.toInt(), "Heritage Accents"),
        paint("PT-84", "Deep Aubergine", 0xFF473342.toInt(), "Heritage Accents"),
        paint("PT-85", "Midnight Teal", 0xFF27454A.toInt(), "Heritage Accents"),
        paint("PT-86", "Smoked Slate", 0xFF4D5459.toInt(), "Heritage Accents"),
        paint("PT-87", "Tudor Pine", 0xFF33473C.toInt(), "Heritage Accents"),
        paint("PT-88", "Antiqued Gold", 0xFFA88944.toInt(), "Heritage Accents"),
        paint("PT-89", "Velvet Charcoal", 0xFF383A3E.toInt(), "Heritage Accents"),
        paint("PT-90", "Carriage Red", 0xFF8A332D.toInt(), "Heritage Accents"),
    )
}
