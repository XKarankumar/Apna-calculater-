package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.CalculatorHistoryEntity
import com.example.data.db.CalculatorModuleType
import com.example.ui.components.MonochromeCard
import com.example.ui.components.MonochromeTopBar
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoCanvas
import com.example.ui.theme.MonoCharcoal
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MonoLightMuted
import com.example.ui.theme.MonoSlate
import com.example.ui.theme.MonoSoftGrey
import com.example.ui.theme.MonoWhite

fun iconForModule(module: CalculatorModuleType): ImageVector = when (module) {
    CalculatorModuleType.STANDARD -> Icons.Filled.Calculate
    CalculatorModuleType.PERCENTAGE -> Icons.Filled.Percent
    CalculatorModuleType.GST -> Icons.Filled.Receipt
    CalculatorModuleType.DISCOUNT -> Icons.Filled.LocalOffer
    CalculatorModuleType.PROFIT_LOSS -> Icons.AutoMirrored.Filled.TrendingUp
    CalculatorModuleType.EMI -> Icons.Filled.AccountBalance
    CalculatorModuleType.INTEREST -> Icons.AutoMirrored.Filled.ReceiptLong
    CalculatorModuleType.KG_PRICE -> Icons.Filled.Scale
    CalculatorModuleType.UNIT_CONVERTER -> Icons.Filled.SwapHoriz
    CalculatorModuleType.ADD_SUBTRACT -> Icons.Filled.PlaylistAddCheck
}

@Composable
fun CalculatorsHubScreen(
    history: List<CalculatorHistoryEntity>,
    onOpenModule: (CalculatorModuleType) -> Unit,
    onOpenAllHistory: () -> Unit
) {
    val strings = LocalAppStrings.current
    val modules = CalculatorModuleType.entries

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MonoCanvas)
    ) {
        MonochromeTopBar(
            title = strings.navCalculators,
            subtitle = if (strings.isHindi) "10 व्यावसायिक कैलकुलेटर मॉड्यूल" else "10 Pro Business Calculators",
            actions = {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenAllHistory)
                        .testTag("calc_hub_history_btn"),
                    color = MonoSoftGrey,
                    border = BorderStroke(1.dp, MonoBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.History, contentDescription = strings.calculatorHistory, tint = MonoBlack, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${history.size}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = MonoBlack
                        )
                    }
                }
            }
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Featured Standard Calculator Hero Banner
            item(span = { GridItemSpan(maxLineSpan) }) {
                MonochromeCard(
                    containerColor = MonoBlack,
                    borderColor = MonoCharcoal,
                    onClick = { onOpenModule(CalculatorModuleType.STANDARD) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_standard_calc_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isHindi) "प्रमुख कैलकुलेटर" else "PRIMARY CALCULATOR",
                                style = MaterialTheme.typography.labelSmall,
                                color = MonoLightMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.moduleTitle(CalculatorModuleType.STANDARD),
                                style = MaterialTheme.typography.titleLarge,
                                color = MonoWhite
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (strings.isHindi) "BODMAS, % व तुरंत खाता एंट्री" else "BODMAS, %, Instant Khata Post",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MonoLightMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MonoCharcoal),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Calculate,
                                contentDescription = null,
                                tint = MonoWhite,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            items(modules, key = { it.id }) { module ->
                val count = history.count { it.moduleType == module.id }
                MonochromeCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_card_${module.id.lowercase()}"),
                    onClick = { onOpenModule(module) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MonoSoftGrey),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconForModule(module),
                                contentDescription = null,
                                tint = MonoBlack,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        if (count > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MonoSoftGrey
                            ) {
                                Text(
                                    text = "$count",
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MonoSlate
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.moduleTitle(module),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MonoBlack,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.moduleSubtitle(module),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MonoSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
