package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AngleUnit
import com.example.domain.MathErrorType
import com.example.ui.CalculatorUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCalculatorPalette
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun CalculatorDisplay(
    state: CalculatorUiState,
    justCopied: Boolean,
    onCopyClick: () -> Unit,
    onToggleAngleUnit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCalculatorPalette.current
    val scrollState = rememberScrollState()
    val displayBg by animateColorAsState(
        targetValue = palette.displayBackground,
        animationSpec = tween(220),
        label = "display_bg",
    )
    val hairline by animateColorAsState(
        targetValue = palette.hairline,
        animationSpec = tween(220),
        label = "display_hairline",
    )

    // Auto-scroll to end as expression grows
    LaunchedEffect(state.formattedExpression) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    val primaryText = when {
        state.isEvaluated && state.liveResult.isNotEmpty() -> state.liveResult
        state.formattedExpression.isNotEmpty() -> state.formattedExpression
        else -> "0"
    }

    val dynamicFontSize = when {
        primaryText.length <= 9 -> 54.sp
        primaryText.length <= 13 -> 44.sp
        primaryText.length <= 18 -> 34.sp
        primaryText.length <= 24 -> 28.sp
        else -> 24.sp
    }

    val errorMessage = when (state.errorType) {
        MathErrorType.DIVIDE_BY_ZERO -> stringResource(R.string.error_divide_by_zero)
        MathErrorType.NEGATIVE_SQRT -> stringResource(R.string.error_negative_sqrt)
        MathErrorType.INVALID_DOMAIN -> stringResource(R.string.error_invalid_domain)
        MathErrorType.INVALID_FACTORIAL -> stringResource(R.string.error_factorial)
        MathErrorType.OVERFLOW -> stringResource(R.string.error_overflow)
        MathErrorType.SYNTAX_ERROR -> stringResource(R.string.error_invalid_expression)
        null -> null
    }

    val canCopy = state.errorType == null && (state.liveResultRaw.isNotEmpty() || state.expression.isNotEmpty())

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(displayBg)
            .border(1.dp, hairline, RoundedCornerShape(24.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top status strip: angle mode indicator + copy action
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = onToggleAngleUnit,
                    shape = RoundedCornerShape(10.dp),
                    color = if (state.isScientificMode) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    },
                    modifier = Modifier.testTag("angle_unit_chip"),
                ) {
                    Text(
                        text = if (state.angleUnit == AngleUnit.DEG) {
                            stringResource(R.string.angle_deg)
                        } else {
                            stringResource(R.string.angle_rad)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = if (state.isScientificMode) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            palette.mutedText
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }

                if (state.isEvaluated && state.lastExpressionHeader.isNotEmpty()) {
                    Text(
                        text = state.lastExpressionHeader,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                        ),
                        color = palette.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = onCopyClick,
                enabled = canCopy,
                modifier = Modifier.testTag("copy_result_button"),
            ) {
                AnimatedContent(
                    targetState = justCopied,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(150)) },
                    label = "copy_icon",
                ) { copied ->
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.action_copy),
                        tint = when {
                            copied -> palette.liveResultText
                            canCopy -> palette.mutedText
                            else -> palette.mutedText.copy(alpha = 0.35f)
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f, fill = true))

        // Main Expression / Result Readout
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Text(
                text = primaryText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = dynamicFontSize,
                    lineHeight = dynamicFontSize * 1.12f,
                    fontWeight = if (state.isEvaluated) FontWeight.Bold else FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
                color = if (state.expression.isEmpty() && !state.isEvaluated) {
                    palette.mutedText.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
                maxLines = 1,
                textAlign = TextAlign.End,
                modifier = Modifier.testTag("calculator_display_text"),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Live preview / Error line (reserved height prevents layout jump)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            this@Column.AnimatedVisibility(
                visible = errorMessage != null,
                enter = fadeIn(tween(150)) + slideInVertically { it / 2 },
                exit = fadeOut(tween(120)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                        ),
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("calculator_error_text"),
                    )
                }
            }

            this@Column.AnimatedVisibility(
                visible = errorMessage == null && !state.isEvaluated && state.liveResult.isNotEmpty(),
                enter = fadeIn(tween(150)) + slideInVertically { it / 3 },
                exit = fadeOut(tween(120)),
            ) {
                Text(
                    text = "= ${state.liveResult}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                    color = palette.liveResultText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.testTag("calculator_live_result"),
                )
            }
        }
    }
}
