package com.example.ui

import android.content.ClipData
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CalculationRecord
import com.example.ui.components.CalculatorDisplay
import com.example.ui.components.CalculatorKeypad
import com.example.ui.components.HistoryPanel
import com.example.ui.theme.LocalCalculatorPalette
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    isDarkTheme: Boolean,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.historyRecords.collectAsStateWithLifecycle()
    val palette = LocalCalculatorPalette.current

    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showHistorySheet by remember { mutableStateOf(false) }
    var justCopied by remember { mutableStateOf(false) }

    val copiedMessage = stringResource(R.string.msg_copied)
    val nothingToCopyMessage = stringResource(R.string.msg_nothing_to_copy)

    LaunchedEffect(justCopied) {
        if (justCopied) {
            delay(1_400)
            justCopied = false
        }
    }

    val copyText: (String) -> Unit = { text ->
        scope.launch {
            val clip = ClipData.newPlainText("Smart Real Calculator", text)
            clipboard.setClipEntry(ClipEntry(clip))
            justCopied = true
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(copiedMessage)
        }
    }

    val onCopyCurrent: () -> Unit = {
        val text = viewModel.getCopyableText()
        if (text != null) {
            copyText(text)
        } else {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(nothingToCopyMessage)
            }
        }
    }

    val bgColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.background,
        animationSpec = tween(220),
        label = "screen_bg",
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
        containerColor = bgColor,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isExpandedWidth = maxWidth >= 600.dp
            val isShortHeight = maxHeight < 700.dp

            if (isExpandedWidth) {
                // Tablet / Foldable / Landscape side-by-side canonical layout
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        CalculatorTopBar(
                            isScientificMode = state.isScientificMode,
                            isDarkTheme = isDarkTheme,
                            showHistoryButton = false,
                            historyCount = history.size,
                            onToggleScientific = viewModel::onToggleScientificMode,
                            onToggleTheme = { viewModel.onToggleTheme(isDarkTheme) },
                            onOpenHistory = {},
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        CalculatorDisplay(
                            state = state,
                            justCopied = justCopied,
                            onCopyClick = onCopyCurrent,
                            onToggleAngleUnit = viewModel::onToggleAngleUnit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(if (state.isScientificMode) 0.28f else 0.34f),
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        CalculatorKeypad(
                            isScientificMode = state.isScientificMode,
                            isInverseMode = state.isInverseMode,
                            angleUnit = state.angleUnit,
                            compactHeight = isShortHeight || state.isScientificMode,
                            onDigit = viewModel::onDigit,
                            onDecimal = viewModel::onDecimal,
                            onOperator = viewModel::onOperator,
                            onPercent = viewModel::onPercent,
                            onSquareRoot = viewModel::onSquareRoot,
                            onSquare = viewModel::onSquare,
                            onCube = viewModel::onCube,
                            onPower = viewModel::onPower,
                            onToggleSign = viewModel::onToggleSign,
                            onOpenParen = viewModel::onOpenParen,
                            onCloseParen = viewModel::onCloseParen,
                            onFunction = viewModel::onFunction,
                            onConstant = viewModel::onConstant,
                            onFactorial = viewModel::onFactorial,
                            onReciprocal = viewModel::onReciprocal,
                            onClearAll = viewModel::onClearAll,
                            onDelete = viewModel::onDelete,
                            onEquals = viewModel::onEquals,
                            onToggleInverse = viewModel::onToggleInverseMode,
                            onToggleAngleUnit = viewModel::onToggleAngleUnit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(if (state.isScientificMode) 0.72f else 0.66f),
                        )
                    }

                    VerticalDivider(color = palette.hairline, thickness = 1.dp)

                    HistoryPanel(
                        records = history,
                        searchQuery = state.historySearchQuery,
                        onSearchQueryChange = viewModel::onHistorySearchChange,
                        onRecallRecord = { viewModel.onRecallHistory(it) },
                        onCopyRecord = { copyText(it.resultRaw) },
                        onDeleteRecord = viewModel::onDeleteHistoryItem,
                        onClearAll = viewModel::onClearAllHistory,
                        showCloseButton = false,
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight(),
                    )
                }
            } else {
                // Compact phone portrait layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .align(Alignment.Center)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    CalculatorTopBar(
                        isScientificMode = state.isScientificMode,
                        isDarkTheme = isDarkTheme,
                        showHistoryButton = true,
                        historyCount = history.size,
                        onToggleScientific = viewModel::onToggleScientificMode,
                        onToggleTheme = { viewModel.onToggleTheme(isDarkTheme) },
                        onOpenHistory = { showHistorySheet = true },
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    CalculatorDisplay(
                        state = state,
                        justCopied = justCopied,
                        onCopyClick = onCopyCurrent,
                        onToggleAngleUnit = viewModel::onToggleAngleUnit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(if (state.isScientificMode) 0.25f else 0.34f),
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    CalculatorKeypad(
                        isScientificMode = state.isScientificMode,
                        isInverseMode = state.isInverseMode,
                        angleUnit = state.angleUnit,
                        compactHeight = isShortHeight || state.isScientificMode,
                        onDigit = viewModel::onDigit,
                        onDecimal = viewModel::onDecimal,
                        onOperator = viewModel::onOperator,
                        onPercent = viewModel::onPercent,
                        onSquareRoot = viewModel::onSquareRoot,
                        onSquare = viewModel::onSquare,
                        onCube = viewModel::onCube,
                        onPower = viewModel::onPower,
                        onToggleSign = viewModel::onToggleSign,
                        onOpenParen = viewModel::onOpenParen,
                        onCloseParen = viewModel::onCloseParen,
                        onFunction = viewModel::onFunction,
                        onConstant = viewModel::onConstant,
                        onFactorial = viewModel::onFactorial,
                        onReciprocal = viewModel::onReciprocal,
                        onClearAll = viewModel::onClearAll,
                        onDelete = viewModel::onDelete,
                        onEquals = viewModel::onEquals,
                        onToggleInverse = viewModel::onToggleInverseMode,
                        onToggleAngleUnit = viewModel::onToggleAngleUnit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(if (state.isScientificMode) 0.75f else 0.66f),
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            HistoryPanel(
                records = history,
                searchQuery = state.historySearchQuery,
                onSearchQueryChange = viewModel::onHistorySearchChange,
                onRecallRecord = { record: CalculationRecord ->
                    viewModel.onRecallHistory(record)
                    showHistorySheet = false
                },
                onCopyRecord = { record -> copyText(record.resultRaw) },
                onDeleteRecord = viewModel::onDeleteHistoryItem,
                onClearAll = viewModel::onClearAllHistory,
                showCloseButton = true,
                onClose = { showHistorySheet = false },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(540.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            )
        }
    }
}

@Composable
private fun CalculatorTopBar(
    isScientificMode: Boolean,
    isDarkTheme: Boolean,
    showHistoryButton: Boolean,
    historyCount: Int,
    onToggleScientific: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val palette = LocalCalculatorPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Brand / Mode switch pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Action controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            // Scientific / Standard toggle pill (minimum 48dp touch height via padding/clickable)
            val pillBg by animateColorAsState(
                targetValue = if (isScientificMode) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    palette.displayBackground
                },
                animationSpec = tween(180),
                label = "mode_pill_bg",
            )
            val pillFg by animateColorAsState(
                targetValue = if (isScientificMode) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    palette.mutedText
                },
                animationSpec = tween(180),
                label = "mode_pill_fg",
            )

            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onToggleScientific)
                    .testTag("toggle_scientific_button"),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(pillBg)
                        .border(
                            1.dp,
                            if (isScientificMode) MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f) else palette.hairline,
                            RoundedCornerShape(12.dp),
                        )
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Functions,
                        contentDescription = null,
                        tint = pillFg,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (isScientificMode) "SCI" else "STD",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        ),
                        color = pillFg,
                    )
                }
            }

            // Theme toggle (Dark / Light)
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("toggle_theme_button"),
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = stringResource(R.string.action_theme_toggle),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(21.dp),
                )
            }

            // History button on compact screens
            if (showHistoryButton) {
                IconButton(
                    onClick = onOpenHistory,
                    modifier = Modifier.testTag("open_history_button"),
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.action_history),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                        if (historyCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                                    .align(Alignment.TopEnd),
                            )
                        }
                    }
                }
            }
        }
    }
}
