package com.comp1786.mhike.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.HikeDifficulty
import com.comp1786.mhike.ui.theme.Dimens
import com.comp1786.mhike.utils.DateUtils
import java.util.Calendar

@Composable
fun HikeCard(
    hike: Hike,
    onHikeClick: (Hike) -> Unit,
    spotName: String? = null,
    modifier: Modifier = Modifier
) {
    val difficultyColor = when (hike.difficulty) {
        HikeDifficulty.EASY.displayName -> MaterialTheme.colorScheme.tertiary
        HikeDifficulty.MEDIUM.displayName -> MaterialTheme.colorScheme.secondary
        HikeDifficulty.HARD.displayName -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val formattedDate = try {
        DateUtils.parseIsoDate(hike.dateIso)?.let { date ->
            DateUtils.formatDateForDisplay(date)
        } ?: hike.dateIso
    } catch (e: Exception) {
        hike.dateIso
    }

    val status = remember(hike.startTimeIso, hike.endTimeIso, hike.dateIso) {
        determineHikeStatus(hike)
    }
    
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = when (status) {
        HikeStatus.ACTIVE -> colorScheme.secondaryContainer
        HikeStatus.COMPLETED -> colorScheme.tertiaryContainer
        HikeStatus.PLANNED -> colorScheme.surfaceVariant
    }
    val contentColor = when (status) {
        HikeStatus.ACTIVE -> colorScheme.onSecondaryContainer
        HikeStatus.COMPLETED -> colorScheme.onTertiaryContainer
        HikeStatus.PLANNED -> colorScheme.onSurfaceVariant
    }
    val borderColor = when (status) {
        HikeStatus.ACTIVE -> colorScheme.secondary
        HikeStatus.COMPLETED -> colorScheme.tertiary
        HikeStatus.PLANNED -> colorScheme.outline
    }
    val statusLabel = remember(status) {
        when (status) {
            HikeStatus.ACTIVE -> "Active"
            HikeStatus.COMPLETED -> "Completed"
            HikeStatus.PLANNED -> "Planned"
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onHikeClick(hike) }
            .semantics { contentDescription = "Hike card for ${hike.name}" },
        shape = RoundedCornerShape(Dimens.CardCornerRadius),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column {
            if (hike.photoUri != null) {
                val context = LocalContext.current
                val imageData = remember(hike.id, hike.photoUri) {
                    try {
                        if (hike.photoUri.startsWith("/")) {
                            java.io.File(hike.photoUri).takeIf { it.exists() }?.absolutePath
                                ?: hike.photoUri
                        } else if (hike.photoUri.startsWith("file://")) {
                            val filePath = hike.photoUri.replace("file://", "")
                            java.io.File(filePath).takeIf { it.exists() }?.absolutePath
                                ?: hike.photoUri
                        } else {
                            hike.photoUri
                        }
                    } catch (e: Exception) {
                        hike.photoUri
                    }
                }
                
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageData)
                        .crossfade(true)
                        .memoryCacheKey("hike_${hike.id}_${hike.photoUri.hashCode()}")
                        .diskCacheKey("hike_${hike.id}_${hike.photoUri.hashCode()}")
                        .error(android.R.drawable.ic_menu_report_image)
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .build(),
                    contentDescription = "Photo of ${hike.name}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Dimens.CardImageHeight)
                        .clip(RoundedCornerShape(
                            topStart = Dimens.CardCornerRadius,
                            topEnd = Dimens.CardCornerRadius
                        )),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Dimens.CardImageHeight)
                        .clip(RoundedCornerShape(
                            topStart = Dimens.CardCornerRadius,
                            topEnd = Dimens.CardCornerRadius
                        ))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No Photo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.padding(Dimens.PaddingM)
            ) {
                Surface(
                    color = containerColor,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(Dimens.SpaceS))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = hike.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(Dimens.SpaceS))

                    Surface(
                        color = difficultyColor.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = hike.difficulty,
                            style = MaterialTheme.typography.bodySmall,
                            color = difficultyColor,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.SpaceS))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = "Location",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(Dimens.IconS)
                    )
                    Spacer(modifier = Modifier.width(Dimens.SpaceXS))
                    Text(
                        text = if (!spotName.isNullOrBlank()) spotName else hike.location,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(Dimens.SpaceXS))

                if (status == HikeStatus.COMPLETED && hike.rating > 0) {
                    DisplayStarRating(
                        rating = hike.rating,
                        starSize = 14.dp,
                        showRatingText = true
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpaceXS))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = "Date",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(Dimens.IconS)
                        )
                        Spacer(modifier = Modifier.width(Dimens.SpaceXS))
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = "${hike.lengthKm} km",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

enum class HikeStatus {
    PLANNED, ACTIVE, COMPLETED
}

fun determineHikeStatus(hike: Hike): HikeStatus {
    val isActive = !hike.startTimeIso.isNullOrBlank() && hike.endTimeIso.isNullOrBlank()
    if (isActive) return HikeStatus.ACTIVE

    val hasEnded = !hike.endTimeIso.isNullOrBlank()
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val todayStart = calendar.timeInMillis
    val hikeDate = DateUtils.parseIsoDate(hike.dateIso)?.time ?: todayStart

    return if (hasEnded || hikeDate < todayStart) {
        HikeStatus.COMPLETED
    } else {
        HikeStatus.PLANNED
    }
}
