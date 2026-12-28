package com.example.exspending.ui.transactions

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.exspending.domain.CategoryType
import com.example.exspending.domain.SpecialCategories
import com.example.exspending.ui.components.ActionBottomBar
import com.example.exspending.ui.components.CategoryDot
import com.example.exspending.ui.components.scrollToTopOnClick
import com.example.exspending.ui.theme.AppBackground
import com.example.exspending.ui.theme.ExpenseRed
import com.example.exspending.ui.theme.IncomeGreen
import com.example.exspending.ui.theme.TextHint
import com.example.exspending.ui.theme.TextPrimary
import com.example.exspending.ui.theme.TextSecondary
import com.example.exspending.ui.theme.TransferAmber
import com.example.exspending.ui.theme.categoryColor
import com.example.exspending.ui.util.MoneyFormat
import kotlinx.coroutines.launch

/** Space for action buttons + scrim so list items can scroll underneath. */
private val ActionBarContentPadding = 72.dp

private val ActionBarScrim = Brush.verticalGradient(
    0f to Color.Transparent,
    0.4f to AppBackground.copy(alpha = 0.45f),
    1f to AppBackground.copy(alpha = 0.78f)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TransactionsScreen(
    viewModel: TransactionsViewModel,
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenTransaction: (Long) -> Unit
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val visibleItems = results.items
    val currentBalance = items.firstOrNull()?.runningBalance ?: 0.0
    val sections = remember(visibleItems) {
        visibleItems.groupBy { it.monthKey }.values.toList()
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var searching by rememberSaveable { mutableStateOf(false) }
    var showMonthPicker by remember { mutableStateOf(false) }

    // New results start at the top; returning from a transaction keeps the scroll position.
    var scrolledForQuery by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(results.query) {
        if (results.query != scrolledForQuery) {
            scrolledForQuery = results.query
            listState.scrollToItem(0)
        }
    }

    fun closeSearch() {
        searching = false
        viewModel.search("")
    }

    BackHandler(enabled = searching, onBack = ::closeSearch)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (searching) {
                SearchTopBar(
                    initialQuery = viewModel.typedQuery,
                    onQueryChange = viewModel::search,
                    onClose = ::closeSearch
                )
                return@Scaffold
            }
            TopAppBar(
                title = {
                    Text(
                        "Transactions",
                        modifier = Modifier.scrollToTopOnClick(listState),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    IconButton(
                        onClick = { showMonthPicker = true },
                        enabled = sections.isNotEmpty()
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Go to month")
                    }
                    IconButton(onClick = { searching = true }, enabled = items.isNotEmpty()) {
                        Icon(Icons.Default.Search, contentDescription = "Search")
                    }
                    Text(
                        text = MoneyFormat.format(currentBalance),
                        modifier = Modifier
                            .scrollToTopOnClick(listState)
                            .padding(start = 4.dp, end = 16.dp),
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = TextPrimary,
                    actionIconContentColor = TextPrimary
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
        ) {
            if (visibleItems.isEmpty()) {
                Text(
                    text = when {
                        items.isEmpty() -> "No transactions yet."
                        results.query.isNotEmpty() -> "Nothing found."
                        else -> "" // The list is about to appear.
                    },
                    modifier = Modifier.padding(24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = ActionBarContentPadding)
                ) {
                    sections.forEach { monthItems ->
                        stickyHeader(contentType = "header") {
                            Surface(color = MaterialTheme.colorScheme.background) {
                                Column {
                                    Text(
                                        text = monthItems.first().monthHeader.replaceFirstChar {
                                            it.uppercase()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center
                                    )
                                    HorizontalDivider()
                                }
                            }
                        }
                        items(monthItems, key = { it.id }, contentType = { "transaction" }) { item ->
                            TransactionRow(
                                item = item,
                                onClick = { onOpenTransaction(item.id) }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(ActionBarScrim)
            ) {
                ActionBottomBar(
                    reserveNavigationBarSpace = false,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onAddIncome,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IncomeGreen,
                            contentColor = AppBackground
                        )
                    ) {
                        Text("+ Income")
                    }
                    Button(
                        onClick = onAddExpense,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpenseRed,
                            contentColor = AppBackground
                        )
                    ) {
                        Text("+ Expense")
                    }
                }
            }
        }
    }

    if (showMonthPicker && sections.isNotEmpty()) {
        // List position of each month's header: every section is a header plus its rows.
        val headerPositions = remember(sections) {
            sections.runningFold(0) { position, monthItems -> position + 1 + monthItems.size }
        }
        val shown = remember(sections) {
            val index = headerPositions.indexOfLast { it <= listState.firstVisibleItemIndex }
            sections[index.coerceIn(sections.indices)].first()
        }
        MonthPickerDialog(
            monthsByYear = remember(sections) {
                sections.map { it.first() }
                    .groupBy({ it.year }, { it.month })
                    .mapValues { (_, months) -> months.toSet() }
            },
            currentYear = shown.year,
            currentMonth = shown.month,
            onPick = { year, month ->
                showMonthPicker = false
                val section = sections.indexOfFirst {
                    it.first().year == year && it.first().month == month
                }
                if (section >= 0) {
                    scope.launch { listState.scrollToItem(headerPositions[section]) }
                }
            },
            onDismiss = { showMonthPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchTopBar(
    initialQuery: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    var text by rememberSaveable { mutableStateOf(initialQuery) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        // Open the keyboard for a new search, but not when returning to existing results.
        if (text.isEmpty()) focusRequester.requestFocus()
        // Android restored the text after closing the app in the background: search again.
        if (text != initialQuery) onQueryChange(text)
    }
    TopAppBar(
        title = {
            TextField(
                value = text,
                onValueChange = {
                    text = it
                    onQueryChange(it)
                },
                placeholder = { Text("Category, note, amount or date") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close search")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        )
    )
}

@Composable
private fun TransactionRow(
    item: TransactionListItem,
    onClick: () -> Unit
) {
    val amountColor = when {
        item.isInitialBalance -> TextPrimary
        item.categoryType == CategoryType.INCOME -> IncomeGreen
        item.categoryType == CategoryType.TRANSFER -> TransferAmber
        else -> ExpenseRed
    }
    val amountPrefix = when {
        item.isInitialBalance -> ""
        item.categoryType == CategoryType.INCOME -> "+"
        else -> "−"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryDot(
            colorIndex = item.categoryColorIndex.takeUnless { item.isInitialBalance },
            modifier = Modifier.padding(end = 12.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (item.isInitialBalance) SpecialCategories.OPENING_BALANCE else item.categoryName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = if (item.isInitialBalance || item.categoryColorIndex == null) {
                    TextPrimary
                } else {
                    categoryColor(item.categoryColorIndex)
                }
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildString {
                    append(item.dateTime)
                    if (!item.note.isNullOrBlank() && !item.isInitialBalance) {
                        append(" · ")
                        append(item.note)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "$amountPrefix${MoneyFormat.format(item.amount)}",
                color = amountColor,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = MoneyFormat.format(item.runningBalance),
                style = MaterialTheme.typography.labelMedium,
                color = TextHint
            )
        }
    }
}
