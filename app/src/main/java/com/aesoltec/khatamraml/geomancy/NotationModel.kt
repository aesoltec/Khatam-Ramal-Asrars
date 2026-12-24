package com.aesoltec.khatamraml.geomancy

import androidx.compose.runtime.compositionLocalOf
import com.aesoltec.khatamraml.geomancy.books.al_qawl.AlQawlBookData
import com.aesoltec.khatamraml.geomancy.books.al_qawl.GeomancyDataAlQawl
import com.aesoltec.khatamraml.geomancy.books.bulugh.BulughBookData
import com.aesoltec.khatamraml.geomancy.books.bulugh.GeomancyDataBulugh

/**
 * Modèle de notation / référentiel actif dans l'application.
 * Indépendant du style visuel des glyphes (0=Éléments, 1=Traits •/—, 2=Sable Sahel).
 */
enum class NotationModel(
    val storageKey: String,
    val labelFr: String,
    val labelAr: String,
    val badgeFr: String,
    val subtitleFr: String
) {
    SAHEL(
        storageKey = "sahel",
        labelFr = "Sahel",
        labelAr = "ساحل",
        badgeFr = "Ouest-Africain",
        subtitleFr = "Noms ouest-africains (canonique / trad.) & classification de secours universelle"
    ),
    AL_QAWL(
        storageKey = "al_qawl",
        labelFr = "Al-Qawl al-Jāmi‘",
        labelAr = "القول الجامع",
        badgeFr = "Vérifié p. 5",
        subtitleFr = "Tableau synoptique vérifié (Cheikh M. Sās) : éléments, directions & noms imprimés"
    ),
    TRADITIONAL_TASKIN(
        storageKey = "traditional_taskin",
        labelFr = "Taskīn traditionnel",
        labelAr = "تسكين تقليدي",
        badgeFr = "Classique",
        subtitleFr = "Noms arabes & français classiques (Al-Zinātī / Bulūgh al-Amal, Bāb 5 vérifié)"
    );

    companion object {
        fun fromKey(key: String?): NotationModel =
            entries.firstOrNull { it.storageKey == key } ?: SAHEL
    }
}

data class ResolvedFigurePresentation(
    val primaryName: String,
    val secondaryName: String,
    val element: ElementClassification,
    val directionLabel: String?,
    val lettersAr: String,
    val note: String
)

object NotationModelResolver {
    fun resolveFigure(
        figure: GeomanticFigure,
        model: NotationModel,
        alQawlData: AlQawlBookData? = null,
        bulughData: BulughBookData? = null
    ): ResolvedFigurePresentation = when (model) {
        NotationModel.SAHEL -> {
            val primary = figure.canonicalName.ifBlank { figure.tradName }
            ResolvedFigurePresentation(
                primaryName = primary,
                secondaryName = figure.nameFr,
                element = GeomancyData.resolveElement(figure.id, bookClassification = null),
                directionLabel = null,
                lettersAr = figure.lettersAr,
                note = ""
            )
        }

        NotationModel.AL_QAWL -> {
            val entry = alQawlData?.defaultElementTable?.printedEntries
                ?.firstOrNull { it.figureId == figure.id }
            val elem = GeomancyDataAlQawl.resolveElement(figure.id, alQawlData)
            ResolvedFigurePresentation(
                primaryName = entry?.printedNameAr?.ifBlank { figure.nameAr } ?: figure.nameAr,
                secondaryName = figure.nameFr,
                element = elem,
                directionLabel = elem.element?.let {
                    GeomancyDataAlQawl.directionForElement(it, alQawlData)
                },
                lettersAr = entry?.printedLettersAr?.ifBlank { figure.lettersAr } ?: figure.lettersAr,
                note = entry?.note.orEmpty()
            )
        }

        NotationModel.TRADITIONAL_TASKIN -> {
            val elem = if (bulughData != null) {
                GeomancyDataBulugh.resolveElement(figure.id, bulughData)
            } else {
                ElementClassification(
                    figureId = figure.id,
                    element = figure.element,
                    provenance = DataProvenance.UNIVERSAL_FALLBACK,
                    status = VerificationStatus.PROVISIONAL,
                    sourceRef = "Taskīn traditionnel (référence canonique)"
                )
            }
            ResolvedFigurePresentation(
                primaryName = figure.nameFr,
                secondaryName = figure.nameAr,
                element = elem,
                directionLabel = null,
                lettersAr = figure.lettersAr,
                note = elem.note
            )
        }
    }
}

val LocalNotationModel = compositionLocalOf { NotationModel.SAHEL }
val LocalAlQawlBookData = compositionLocalOf<AlQawlBookData?> { null }
val LocalBulughBookData = compositionLocalOf<BulughBookData?> { null }
