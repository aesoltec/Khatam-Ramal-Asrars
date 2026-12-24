package com.aesoltec.khatamraml.geomancy.books.al_fulk

import com.aesoltec.khatamraml.geomancy.ElementClassification
import com.aesoltec.khatamraml.geomancy.GeomancyData
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.GeometryEngine
import com.aesoltec.khatamraml.geomancy.VerificationStatus

/**
 * Module dédié à Al-Falk / Al-Fulk al-Mashḥūn (`assets/courses/falk.json`).
 * Les classifications élémentaires et Tasaqīn propres à cet ouvrage n'étant pas encore
 * vérifiés visuellement sur le PDF, aucune donnée propre n'est fabriquée : la résolution
 * délègue explicitement au secours universel ([com.aesoltec.khatamraml.geomancy.DataProvenance.UNIVERSAL_FALLBACK]
 * ou [com.aesoltec.khatamraml.geomancy.DataProvenance.UNKNOWN]).
 */
object GeomancyDataAlFulk {

    const val MANUSCRIPT_ID: String = "FALK"
    const val ASSET_PATH: String = "courses/falk.json"
    val verificationStatus: VerificationStatus = VerificationStatus.UNVERIFIED

    fun resolveElement(figureId: Int): ElementClassification =
        GeomancyData.resolveElement(figureId = figureId, bookClassification = null)

    fun figureById(id: Int): GeomanticFigure = GeometryEngine.figureById(id)

    fun oppositeFigure(fig: GeomanticFigure): GeomanticFigure = GeometryEngine.oppositeFigure(fig)
}
