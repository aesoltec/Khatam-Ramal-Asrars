package com.aesoltec.khatamraml.geomancy.books.madaan

import com.aesoltec.khatamraml.geomancy.ElementClassification
import com.aesoltec.khatamraml.geomancy.GeomancyData
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.GeometryEngine
import com.aesoltec.khatamraml.geomancy.VerificationStatus

/**
 * Module dédié à Ma‘ādin / Madān al-Raml (`assets/courses/madaan.json`).
 * Les planches et tableaux élémentaires propres à ce livre n'ayant pas encore été vérifiés
 * visuellement sur les scans, toutes les résolutions restent explicitement [VerificationStatus.PROVISIONAL]
 * (ou [com.aesoltec.khatamraml.geomancy.DataProvenance.UNKNOWN]) via le référentiel de secours.
 */
object GeomancyDataMadaan {

    const val MANUSCRIPT_ID: String = "MADAAN"
    const val ASSET_PATH: String = "courses/madaan.json"
    val verificationStatus: VerificationStatus = VerificationStatus.UNVERIFIED

    fun resolveElement(figureId: Int): ElementClassification =
        GeomancyData.resolveElement(figureId = figureId, bookClassification = null)

    fun figureById(id: Int): GeomanticFigure = GeometryEngine.figureById(id)

    fun oppositeFigure(fig: GeomanticFigure): GeomanticFigure = GeometryEngine.oppositeFigure(fig)
}
