/*
 * Copyright 2025 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.ai.edge.gallery.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.google.ai.edge.gallery.R

// Kestrel AI type: Inter for text, Space Grotesk for headings and numbers. Both are variable
// fonts under the SIL Open Font License (see docs/licenses/), one file per family.
@OptIn(ExperimentalTextApi::class)
private fun inter(weight: Int) =
  Font(
    R.font.inter,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
  )

@OptIn(ExperimentalTextApi::class)
private fun spaceGrotesk(weight: Int) =
  Font(
    R.font.space_grotesk,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
  )

val appFontFamily =
  FontFamily(
    inter(200), inter(300), inter(400), inter(500), inter(600), inter(700), inter(800), inter(900),
  )

/** Headings, titles, numbers and the wordmark. Space Grotesk ships weights 300 to 700. */
val headingFontFamily =
  FontFamily(spaceGrotesk(300), spaceGrotesk(400), spaceGrotesk(500), spaceGrotesk(600), spaceGrotesk(700))

val baseline = Typography()

val AppTypography =
  Typography(
    displayLarge = baseline.displayLarge.copy(fontFamily = headingFontFamily),
    displayMedium = baseline.displayMedium.copy(fontFamily = headingFontFamily),
    displaySmall = baseline.displaySmall.copy(fontFamily = headingFontFamily),
    headlineLarge = baseline.headlineLarge.copy(fontFamily = headingFontFamily),
    headlineMedium = baseline.headlineMedium.copy(fontFamily = headingFontFamily),
    headlineSmall = baseline.headlineSmall.copy(fontFamily = headingFontFamily),
    titleLarge = baseline.titleLarge.copy(fontFamily = headingFontFamily),
    titleMedium = baseline.titleMedium.copy(fontFamily = appFontFamily),
    titleSmall = baseline.titleSmall.copy(fontFamily = appFontFamily),
    bodyLarge = baseline.bodyLarge.copy(fontFamily = appFontFamily),
    bodyMedium = baseline.bodyMedium.copy(fontFamily = appFontFamily),
    bodySmall = baseline.bodySmall.copy(fontFamily = appFontFamily),
    labelLarge = baseline.labelLarge.copy(fontFamily = appFontFamily),
    labelMedium = baseline.labelMedium.copy(fontFamily = appFontFamily),
    labelSmall = baseline.labelSmall.copy(fontFamily = appFontFamily),
  )

val titleMediumNarrow =
  baseline.titleMedium.copy(fontFamily = appFontFamily, letterSpacing = 0.0.sp)

val titleSmaller =
  baseline.titleSmall.copy(
    fontFamily = appFontFamily,
    fontSize = 12.sp,
    fontWeight = FontWeight.Bold,
  )

val labelSmallNarrow = baseline.labelSmall.copy(fontFamily = appFontFamily, letterSpacing = 0.0.sp)

val labelSmallNarrowMedium =
  baseline.labelSmall.copy(
    fontFamily = appFontFamily,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.0.sp,
  )

val bodySmallNarrow = baseline.bodySmall.copy(fontFamily = appFontFamily, letterSpacing = 0.0.sp)

val bodySmallMediumNarrow =
  baseline.bodySmall.copy(fontFamily = appFontFamily, letterSpacing = 0.0.sp, fontSize = 14.sp)

val bodySmallMediumNarrowBold =
  baseline.bodySmall.copy(
    fontFamily = appFontFamily,
    letterSpacing = 0.0.sp,
    fontSize = 14.sp,
    fontWeight = FontWeight.Bold,
  )

val homePageTitleStyle =
  baseline.displayMedium.copy(
    fontFamily = headingFontFamily,
    fontSize = 48.sp,
    lineHeight = 48.sp,
    letterSpacing = -1.sp,
    fontWeight = FontWeight.Medium,
  )

val bodyLargeNarrow = baseline.bodyLarge.copy(fontFamily = appFontFamily, letterSpacing = 0.2.sp)
val bodyMediumMedium =
  baseline.bodyMedium.copy(fontFamily = appFontFamily, fontWeight = FontWeight.Medium)

val headlineLargeMedium =
  baseline.headlineLarge.copy(fontFamily = headingFontFamily, fontWeight = FontWeight.Medium)

val emptyStateTitle =
  baseline.headlineSmall.copy(fontFamily = headingFontFamily, fontSize = 37.sp, lineHeight = 50.sp)
val emptyStateContent =
  baseline.headlineSmall.copy(fontFamily = appFontFamily, fontSize = 16.sp, lineHeight = 22.sp)
