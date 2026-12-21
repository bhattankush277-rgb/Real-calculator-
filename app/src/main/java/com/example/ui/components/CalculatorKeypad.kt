package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AngleUnit
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCalculatorPalette
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

enum class KeyStyle {
    DIGIT,
    FUNCTION,
    OPERATOR,
    CLEAR,
    EQUALS,
    SCIENTIFIC,
    SCIENTIFIC_ACTIVE,
}

@Composable
fun CalculatorKeypad(
    isScientificMode: Boolean,
    isInverseMode: Boolean,
    angleUnit: AngleUnit,
    compactHeight: Boolean,
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (String) -> Unit,
    onPercent: () -> Unit,
    onSquareRoot: () -> Unit,
    onSquare: () -> Unit,
    onCube: () -> Unit,
    onPower: () -> Unit,
    onToggleSign: () -> Unit,
    onOpenParen: () -> Unit,
    onCloseParen: () -> Unit,
    onFunction: (String) -> Unit,
    onConstant: (String) -> Unit,
    onFactorial: () -> Unit,
    onReciprocal: () -> Unit,
    onClearAll: () -> Unit,
    onDelete: () -> Unit,
    onEquals: () -> Unit,
    onToggleInverse: () -> Unit,
    onToggleAngleUnit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gap = if (compactHeight) 6.dp else 9.dp
    val sciGap = if (compactHeight) 5.dp else 7.dp
    val sciRowHeight = if (compactHeight) 48.dp else 50.dp
    val quickRowHeight = if (compactHeight) 48.dp else 50.dp
    val keyCorner = if (compactHeight) 16.dp else 20.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        // Collapsible Scientific Panel
        AnimatedVisibility(
            visible = isScientificMode,
            enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) +
                fadeIn(tween(180)),
            exit = shrinkVertically(spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)) +
                fadeOut(tween(140)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(sciGap),
            ) {
                // Row S1: INV | sin | cos | tan | DEG/RAD
                Row(
                    modifier = Modifier.fillMaxWidth().height(sciRowHeight),
                    horizontalArrangement = Arrangement.spacedBy(sciGap),
                ) {
                    CalcKey(
                        label = "INV",
                        style = if (isInverseMode) KeyStyle.SCIENTIFIC_ACTIVE else KeyStyle.SCIENTIFIC,
                        cornerRadius = 14.dp,
                        fontSize = 13.sp,
                        testTag = "key_inv",
                        onClick = onToggleInverse,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    CalcKey(
                        label = if (isInverseMode) "sin⁻¹" else "sin",
                        style = KeyStyle.SCIENTIFIC,
                        cornerRadius = 14.dp,
                        fontSize = if (isInverseMode) 13.sp else 14.sp,
                        testTag = "key_sin",
                        onClick = { onFunction("sin") },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    CalcKey(
                        label = if (isInverseMode) "cos⁻¹" else "cos",
                        style = KeyStyle.SCIENTIFIC,
                        cornerRadius = 14.dp,
                        fontSize = if (isInverseMode) 13.sp else 14.sp,
                        testTag = "key_cos",
                        onClick = { onFunction("cos") },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    CalcKey(
                        label = if (isInverseMode) "tan⁻¹" else "tan",
                        style = KeyStyle.SCIENTIFIC,
                        cornerRadius = 14.dp,
                        fontSize = if (isInverseMode) 13.sp else 14.sp,
                        testTag = "key_tan",
                        onClick = { onFunction("tan") },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    CalcKey(
                        label = if (angleUnit == AngleUnit.DEG) "DEG" else "RAD",
                        style = KeyStyle.SCIENTIFIC_ACTIVE,
                        cornerRadius = 14.dp,
                        fontSize = 12.sp,
                        testTag = "key_angle_mode",
                        onClick = onToggleAngleUnit,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }

                // Row S2: ln | log | xʸ | n! | 1/x
                Row(
                    modifier = Modifier.fillMaxWidth().height(sciRowHeight),
                    horizontalArrangement = Arrangement.spacedBy(sciGap),
                ) {
                    CalcKey(
                        label = if (isInverseMode) "eˣ" else "ln",
                        style = KeyStyle.SCIENTIFIC,
                        cornerRadius = 14.dp,
                        fontSize = 14.sp,
                        testTag = "key_ln",
                        onClick = { onFunction("ln") },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    CalcKey(
                        label = if (isInverseMode) "10ˣ" else "log",
                        style = KeyStyle.SCIENTIFIC,
                        cornerRadius = 14.dp,
                        fontSize = 14.sp,
                        testTag = "key_log",
                        onClick = { onFunction("log") },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    CalcKey(
                        label = "xʸ",
                        style = KeyStyle.SCIENTIFIC,
                        cornerRadius = 14.dp,
                        fontSize = 15.sp,
                        testTag = "key_power",
                        onClick = onPower,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    CalcKey(
                        label = "n!",
                        style = KeyStyle.SCIENTIFIC,
                        cornerRadius = 14.dp,
                        fontSize = 14.sp,
                        testTag = "key_factorial",
                        onClick = onFactorial,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    CalcKey(
                        label = "1/x",
                        style = KeyStyle.SCIENTIFIC,
                        cornerRadius = 14.dp,
                        fontSize = 13.sp,
                        testTag = "key_reciprocal",
                        onClick = onReciprocal,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }

                // Row S3: π | e | |x| | x³ | ( )
                Row(
                    modifier = Modifier.fillMaxWidth().height(sciRowHeight),
                    horizontalArrangement = Arrangement.spacedBy(sciGap),
                ) {
                    CalcKey(
                        label = "π",
                        style = KeyStyle.SCIENTIFIC,
                        cornerRadius = 14.dp,
                        fontSize = 16.sp,
                        testTag = "key_pi",
                        onClick = { onConstant("π") },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    CalcKey(
                        label = "e",
                        style = KeyStyle.SCIENTIFIC,
                        cornerRadius = 14.dp,
                        fontSize = 16.sp,
                        testTag = "key_e",
                        onClick = { onConstant("e") },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    CalcKey(
                        label = "|x|",
                        style = KeyStyle.SCIENTIFIC,
                        cornerRadius = 14.dp,
                        fontSize = 14.sp,
                        testTag = "key_abs",
                        onClick = { onFunction("abs") },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    CalcKey(
                        label = "x³",
                        style = KeyStyle.SCIENTIFIC,
                        cornerRadius = 14.dp,
                        fontSize = 15.sp,
                        testTag = "key_cube",
                        onClick = onCube,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    CalcKey(
                        label = "^",
                        style = KeyStyle.SCIENTIFIC,
                        cornerRadius = 14.dp,
                        fontSize = 16.sp,
                        testTag = "key_caret",
                        onClick = onPower,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }

        // Quick-access math row always visible: √ | x² | ( | )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(quickRowHeight),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalcKey(
                label = "√",
                style = KeyStyle.FUNCTION,
                cornerRadius = 14.dp,
                fontSize = 19.sp,
                testTag = "key_sqrt",
                onClick = onSquareRoot,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKey(
                label = "x²",
                style = KeyStyle.FUNCTION,
                cornerRadius = 14.dp,
                fontSize = 17.sp,
                testTag = "key_square",
                onClick = onSquare,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKey(
                label = "(",
                style = KeyStyle.FUNCTION,
                cornerRadius = 14.dp,
                fontSize = 18.sp,
                testTag = "key_open_paren",
                onClick = onOpenParen,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKey(
                label = ")",
                style = KeyStyle.FUNCTION,
                cornerRadius = 14.dp,
                fontSize = 18.sp,
                testTag = "key_close_paren",
                onClick = onCloseParen,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        // Main 5x4 keypad grid weighted cleanly to fill available vertical space
        val delDescription = stringResource(R.string.action_delete_digit)
        val clearDescription = stringResource(R.string.action_clear_all)
        val equalsDescription = stringResource(R.string.action_equals)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            // Row 1: AC | DEL | % | ÷
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                CalcKey(
                    label = "AC",
                    contentDesc = clearDescription,
                    style = KeyStyle.CLEAR,
                    cornerRadius = keyCorner,
                    fontSize = 20.sp,
                    testTag = "key_ac",
                    onClick = onClearAll,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                CalcKey(
                    icon = Icons.AutoMirrored.Rounded.Backspace,
                    contentDesc = delDescription,
                    style = KeyStyle.FUNCTION,
                    cornerRadius = keyCorner,
                    testTag = "key_del",
                    onClick = onDelete,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                CalcKey(
                    label = "%",
                    style = KeyStyle.FUNCTION,
                    cornerRadius = keyCorner,
                    fontSize = 24.sp,
                    testTag = "key_percent",
                    onClick = onPercent,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                CalcKey(
                    label = "÷",
                    style = KeyStyle.OPERATOR,
                    cornerRadius = keyCorner,
                    fontSize = 28.sp,
                    testTag = "key_divide",
                    onClick = { onOperator("÷") },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }

            // Row 2: 7 | 8 | 9 | ×
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                CalcKey(label = "7", style = KeyStyle.DIGIT, cornerRadius = keyCorner, fontSize = 26.sp, testTag = "key_7", onClick = { onDigit("7") }, modifier = Modifier.weight(1f).fillMaxHeight())
                CalcKey(label = "8", style = KeyStyle.DIGIT, cornerRadius = keyCorner, fontSize = 26.sp, testTag = "key_8", onClick = { onDigit("8") }, modifier = Modifier.weight(1f).fillMaxHeight())
                CalcKey(label = "9", style = KeyStyle.DIGIT, cornerRadius = keyCorner, fontSize = 26.sp, testTag = "key_9", onClick = { onDigit("9") }, modifier = Modifier.weight(1f).fillMaxHeight())
                CalcKey(label = "×", style = KeyStyle.OPERATOR, cornerRadius = keyCorner, fontSize = 28.sp, testTag = "key_multiply", onClick = { onOperator("×") }, modifier = Modifier.weight(1f).fillMaxHeight())
            }

            // Row 3: 4 | 5 | 6 | −
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                CalcKey(label = "4", style = KeyStyle.DIGIT, cornerRadius = keyCorner, fontSize = 26.sp, testTag = "key_4", onClick = { onDigit("4") }, modifier = Modifier.weight(1f).fillMaxHeight())
                CalcKey(label = "5", style = KeyStyle.DIGIT, cornerRadius = keyCorner, fontSize = 26.sp, testTag = "key_5", onClick = { onDigit("5") }, modifier = Modifier.weight(1f).fillMaxHeight())
                CalcKey(label = "6", style = KeyStyle.DIGIT, cornerRadius = keyCorner, fontSize = 26.sp, testTag = "key_6", onClick = { onDigit("6") }, modifier = Modifier.weight(1f).fillMaxHeight())
                CalcKey(label = "−", style = KeyStyle.OPERATOR, cornerRadius = keyCorner, fontSize = 28.sp, testTag = "key_subtract", onClick = { onOperator("−") }, modifier = Modifier.weight(1f).fillMaxHeight())
            }

            // Row 4: 1 | 2 | 3 | +
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                CalcKey(label = "1", style = KeyStyle.DIGIT, cornerRadius = keyCorner, fontSize = 26.sp, testTag = "key_1", onClick = { onDigit("1") }, modifier = Modifier.weight(1f).fillMaxHeight())
                CalcKey(label = "2", style = KeyStyle.DIGIT, cornerRadius = keyCorner, fontSize = 26.sp, testTag = "key_2", onClick = { onDigit("2") }, modifier = Modifier.weight(1f).fillMaxHeight())
                CalcKey(label = "3", style = KeyStyle.DIGIT, cornerRadius = keyCorner, fontSize = 26.sp, testTag = "key_3", onClick = { onDigit("3") }, modifier = Modifier.weight(1f).fillMaxHeight())
                CalcKey(label = "+", style = KeyStyle.OPERATOR, cornerRadius = keyCorner, fontSize = 28.sp, testTag = "key_add", onClick = { onOperator("+") }, modifier = Modifier.weight(1f).fillMaxHeight())
            }

            // Row 5: ± | 0 | . | =
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                CalcKey(label = "±", style = KeyStyle.DIGIT, cornerRadius = keyCorner, fontSize = 22.sp, testTag = "key_sign", onClick = onToggleSign, modifier = Modifier.weight(1f).fillMaxHeight())
                CalcKey(label = "0", style = KeyStyle.DIGIT, cornerRadius = keyCorner, fontSize = 26.sp, testTag = "key_0", onClick = { onDigit("0") }, modifier = Modifier.weight(1f).fillMaxHeight())
                CalcKey(label = ".", style = KeyStyle.DIGIT, cornerRadius = keyCorner, fontSize = 28.sp, testTag = "key_decimal", onClick = onDecimal, modifier = Modifier.weight(1f).fillMaxHeight())
                CalcKey(
                    label = "=",
                    contentDesc = equalsDescription,
                    style = KeyStyle.EQUALS,
                    cornerRadius = keyCorner,
                    fontSize = 30.sp,
                    testTag = "key_equals",
                    onClick = onEquals,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun CalcKey(
    style: KeyStyle,
    cornerRadius: Dp,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    icon: ImageVector? = null,
    contentDesc: String? = label,
    fontSize: TextUnit = 24.sp,
) {
    val palette = LocalCalculatorPalette.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "key_scale",
    )

    val baseBg = when (style) {
        KeyStyle.DIGIT -> palette.digitKeyBackground
        KeyStyle.FUNCTION -> palette.functionKeyBackground
        KeyStyle.OPERATOR -> palette.operatorKeyBackground
        KeyStyle.CLEAR -> palette.clearKeyBackground
        KeyStyle.EQUALS -> palette.equalsKeyBackground
        KeyStyle.SCIENTIFIC -> palette.scientificKeyBackground
        KeyStyle.SCIENTIFIC_ACTIVE -> MaterialTheme.colorScheme.secondaryContainer
    }

    val fgColor = when (style) {
        KeyStyle.DIGIT -> palette.digitKeyText
        KeyStyle.FUNCTION -> palette.functionKeyText
        KeyStyle.OPERATOR -> palette.operatorKeyText
        KeyStyle.CLEAR -> palette.clearKeyText
        KeyStyle.EQUALS -> palette.equalsKeyText
        KeyStyle.SCIENTIFIC -> palette.scientificKeyText
        KeyStyle.SCIENTIFIC_ACTIVE -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    val bgColor by animateColorAsState(
        targetValue = baseBg,
        animationSpec = tween(200),
        label = "key_bg",
    )

    val borderColor = when (style) {
        KeyStyle.EQUALS -> Color.Transparent
        KeyStyle.OPERATOR -> palette.operatorKeyText.copy(alpha = 0.22f)
        KeyStyle.CLEAR -> palette.clearKeyText.copy(alpha = 0.20f)
        KeyStyle.SCIENTIFIC_ACTIVE -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
        else -> palette.keyBorder.copy(alpha = if (palette.isDark) 0.7f else 0.85f)
    }

    val fontFamily = when (style) {
        KeyStyle.DIGIT -> SpaceGroteskFontFamily
        KeyStyle.SCIENTIFIC, KeyStyle.SCIENTIFIC_ACTIVE -> JetBrainsMonoFontFamily
        KeyStyle.CLEAR -> PlusJakartaSansFontFamily
        else -> SpaceGroteskFontFamily
    }

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgColor)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = fgColor.copy(alpha = 0.18f)),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .semantics {
                if (!contentDesc.isNullOrEmpty()) {
                    this.contentDescription = contentDesc
                }
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = fgColor,
                modifier = Modifier.size(24.dp),
            )
        } else if (label != null) {
            Text(
                text = label,
                fontFamily = fontFamily,
                fontWeight = when (style) {
                    KeyStyle.EQUALS, KeyStyle.OPERATOR, KeyStyle.CLEAR -> FontWeight.Bold
                    KeyStyle.DIGIT -> FontWeight.Medium
                    else -> FontWeight.SemiBold
                },
                fontSize = fontSize,
                color = fgColor,
                maxLines = 1,
            )
        }
    }
}
