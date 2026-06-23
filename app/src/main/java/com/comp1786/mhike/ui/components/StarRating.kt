package com.comp1786.mhike.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor

@Composable
fun StarRating(
    rating: Float,
    onRatingChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    maxStars: Int = 5,
    starSize: androidx.compose.ui.unit.Dp = 24.dp,
    showRatingText: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Star icons
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            repeat(maxStars) { index ->
                val starIndex = index + 1
                val isFilled = rating >= starIndex
                val isHalfFilled = rating > index && rating < starIndex

                Icon(
                    imageVector = if (isFilled || isHalfFilled) Icons.Filled.Star else Icons.Outlined.Star,
                    contentDescription = "Star $starIndex",
                    tint = if (isFilled || isHalfFilled) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier
                        .size(starSize)
                        .clickable(enabled = enabled) {
                            onRatingChanged(starIndex.toFloat())
                        }
                )
            }
        }

        // Rating text
        if (showRatingText) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (rating > 0) String.format("%.1f", rating) else "Not rated",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun DisplayStarRating(
    rating: Float,
    modifier: Modifier = Modifier,
    starSize: androidx.compose.ui.unit.Dp = 16.dp,
    showRatingText: Boolean = true,
    maxStars: Int = 5
) {
    StarRating(
        rating = rating,
        onRatingChanged = { /* Read-only */ },
        modifier = modifier,
        enabled = false,
        maxStars = maxStars,
        starSize = starSize,
        showRatingText = showRatingText
    )
}
