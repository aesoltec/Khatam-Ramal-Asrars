package com.example.geomancy.books.kassibo

import com.example.geomancy.GeomancyEngine
import com.example.geomancy.GeomanticFigure

/**
 * Entrée fidèle de la planche des 16 figures de Kassibo (1992).
 *
 * [sourceNumber] conserve strictement le numéro imprimé dans la source (1..16)
 * indépendamment de [verifiedFigureId], qui désigne l'identifiant géométrique interne
 * de [com.example.geomancy.GeomancyData].
 * Lorsque le tracé ou la correspondance n'est pas vérifié(e), [verifiedFigureId] vaut null.
 */
data class KassiboPlateFigureEntry(
    val sourceNumber: Int,
    val sourceName: String,
    val scanVariantName: String? = null,
    val verifiedFigureId: Int?,
    val sourcePageRef: String,
    val note: String = ""
)

object KassiboPlateData {

    const val PLATE_13_SOURCE_REF = "PDF p. 13 / imp. 552"

    const val DISTINCT_TABLES_PP_9_10_NOTE =
        "Les pages physiques 9–10 du PDF original (Tableau d'Ez Zenati, Noms des signes, " +
            "Tableau d'Ali Kaïtina) constituent des tableaux distincts et ne sont pas fusionnées " +
            "avec cette planche 13 (p. imp. 552)."

    val plate13Figures: List<KassiboPlateFigureEntry> = listOf(
        KassiboPlateFigureEntry(
            sourceNumber = 1,
            sourceName = "Janfa almamy",
            verifiedFigureId = 1,
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 2,
            sourceName = "Adama",
            scanVariantName = "Adam",
            verifiedFigureId = 2,
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 3,
            sourceName = "Maleju",
            verifiedFigureId = 3,
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 4,
            sourceName = "Albayada",
            scanVariantName = "Albayad",
            verifiedFigureId = 4,
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 5,
            sourceName = "Tariki",
            verifiedFigureId = 13,
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 6,
            sourceName = "N’gansa",
            verifiedFigureId = 14,
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 7,
            sourceName = "Lumara",
            verifiedFigureId = 7,
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 8,
            sourceName = "Mankusi",
            verifiedFigureId = 8,
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 9,
            sourceName = "Kalalaw",
            verifiedFigureId = 9,
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 10,
            sourceName = "Mansa Solomani",
            verifiedFigureId = 10,
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 11,
            sourceName = "Badara",
            verifiedFigureId = 11,
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 12,
            sourceName = "Nunkoro",
            verifiedFigureId = 12,
            sourcePageRef = PLATE_13_SOURCE_REF,
            note = "Nunkoro figure en M12 du système au repos. Son tracé comporte quatre niveaux, 2-2-1-1 (Nusra Dakhila)."
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 13,
            sourceName = "Lusinè",
            scanVariantName = "Lusiné",
            verifiedFigureId = 6,
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 14,
            sourceName = "Tontigi",
            verifiedFigureId = 5,
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 15,
            sourceName = "Mori Sumana",
            scanVariantName = "Mori Sounana",
            verifiedFigureId = 16,
            sourcePageRef = PLATE_13_SOURCE_REF
        ),
        KassiboPlateFigureEntry(
            sourceNumber = 16,
            sourceName = "Jamati Moussa",
            verifiedFigureId = 15,
            sourcePageRef = PLATE_13_SOURCE_REF
        )
    )

    fun resolveVerifiedFigure(entry: KassiboPlateFigureEntry): GeomanticFigure? =
        entry.verifiedFigureId?.let { GeomancyEngine.figureById(it) }
}
