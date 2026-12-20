package com.rodrigocarreon.rodadalibre.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rodrigocarreon.rodadalibre.R

val icon_bikestation = R.drawable.ic_bikestation;
val icon_workshop = R.drawable.ic_workshop;
val icon_store = R.drawable.ic_store;
val icon_wc = R.drawable.ic_wc;
val icon_map = R.drawable.ic_map

data class CategoryItem(val id: String, val title: String, val icon: Int)

@Composable
fun CategoryFilterMenu(
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    // False to choose one category instead of filtering
    showAll: Boolean = true,
    verticalPadding: Dp = 12.dp
){
    val categories = listOf(
        CategoryItem("all", "Todos", icon_map),
        CategoryItem("STATION", "Estaciones", icon_bikestation),
        CategoryItem("WORKSHOP", "Agencias", icon_workshop),
        CategoryItem("STORE", "Tiendas", icon_store),
        CategoryItem("RESTROOM", "Baños", icon_wc)
    )

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = verticalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(if (showAll) categories else categories.drop(1)){ category ->
            val isSelected = selectedCategory == category.id
            val mainColor = MaterialTheme.colorScheme.primary
            val contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface

            Surface(
                // Tells screen readers which one is chosen
                selected = isSelected,
                onClick = { onCategorySelected(category.id) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) mainColor else Color.White,
                border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Decorative: the label already names the category
                    Icon(
                        painter = painterResource(category.icon),
                        contentDescription = null,
                        tint = if (isSelected) Color.White else mainColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = category.title,
                        color = contentColor,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
