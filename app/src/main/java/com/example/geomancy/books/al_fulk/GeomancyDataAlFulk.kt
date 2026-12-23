package com.example.geomancy.books.al_fulk

import com.example.geomancy.ElementClassification
import com.example.geomancy.GeomancyData
import com.example.geomancy.GeomanticFigure
import com.example.geomancy.GeometryEngine
import com.example.geomancy.VerificationStatus

/**
 * Module dédié à Al-Falk / Al-Fulk al-Mashḥūn (`assets/courses/falk.json`).
 * Les classifications élémentaires et Tasaqīn propres à cet ouvrage n'étant pas encore
 * vérifiés visuellement sur le PDF, aucune donnée propre n'est fabriquée : la résolution
 * délègue explicitement au secours universel ([com.example.geomancy.DataProvenance.UNIVERSAL_FALLBACK]
 * ou [com.example.geomancy.DataProvenance.UNKNOWN]).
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
