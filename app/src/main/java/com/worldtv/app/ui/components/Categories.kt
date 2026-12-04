package com.worldtv.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.material.icons.outlined.Theaters
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** iptv-org ki categories (har ek ki poori duniya ki playlist hoti hai). */
data class TvCategory(val id: String, val name: String, val icon: ImageVector)

val TV_CATEGORIES = listOf(
    TvCategory("news", "News", Icons.Outlined.Newspaper),
    TvCategory("sports", "Sports", Icons.Outlined.SportsSoccer),
    TvCategory("movies", "Movies", Icons.Outlined.Movie),
    TvCategory("entertainment", "Entertainment", Icons.Outlined.TheaterComedy),
    TvCategory("kids", "Kids", Icons.Outlined.ChildCare),
    TvCategory("music", "Music", Icons.Outlined.MusicNote),
    TvCategory("religious", "Religious", Icons.Outlined.AutoStories),
    TvCategory("series", "Series", Icons.Outlined.Theaters),
    TvCategory("documentary", "Documentary", Icons.Outlined.VideoLibrary),
    TvCategory("general", "General", Icons.Outlined.Tv),
    TvCategory("education", "Education", Icons.Outlined.School),
    TvCategory("business", "Business", Icons.Outlined.BusinessCenter),
    TvCategory("cooking", "Cooking", Icons.Outlined.Restaurant),
    TvCategory("animation", "Animation", Icons.Outlined.Animation),
    TvCategory("comedy", "Comedy", Icons.Outlined.EmojiEmotions),
    TvCategory("family", "Family", Icons.Outlined.FamilyRestroom),
    TvCategory("science", "Science", Icons.Outlined.Science),
    TvCategory("travel", "Travel", Icons.Outlined.Flight),
    TvCategory("culture", "Culture", Icons.Outlined.Public),
    TvCategory("lifestyle", "Lifestyle", Icons.Outlined.Checkroom),
    TvCategory("auto", "Auto", Icons.Outlined.DirectionsCar),
    TvCategory("outdoor", "Outdoor", Icons.Outlined.Park),
    TvCategory("relax", "Relax", Icons.Outlined.Spa),
    TvCategory("classic", "Classic", Icons.Outlined.History),
    TvCategory("weather", "Weather", Icons.Outlined.WbSunny),
    TvCategory("shop", "Shopping", Icons.Outlined.ShoppingCart),
    TvCategory("legislative", "Legislative", Icons.Outlined.Gavel)
)

fun categoryName(id: String): String = TV_CATEGORIES.firstOrNull { it.id == id }?.name ?: id

@Composable
fun CategoryCard(category: TvCategory, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                category.icon, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(category.name, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
}
