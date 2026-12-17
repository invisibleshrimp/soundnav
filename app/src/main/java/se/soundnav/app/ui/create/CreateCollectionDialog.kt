package se.soundnav.app.ui.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.ui.audiobooks.AbsBookListRow
import se.soundnav.app.ui.theme.SoundnavPurpleLight

@Composable
fun CreateCollectionDialog(
    books: List<AbsBook>,
    initiallySelectedBookIds: Set<String> = emptySet(),
    isLoading: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String?, bookIds: List<String>) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    val selectedBookIds = remember(initiallySelectedBookIds) {
        mutableStateListOf<String>().apply { addAll(initiallySelectedBookIds) }
    }
    val displayedBooks = remember(books, query) {
        val needle = query.trim()
        if (needle.isEmpty()) books else books.filter { book ->
            listOfNotNull(book.title, book.author, book.narrator)
                .any { it.contains(needle, ignoreCase = true) }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(stringResource(R.string.create_collection_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.create_collection_name)) },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.create_collection_description)) },
                    singleLine = false,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.create_series_books_selected, selectedBookIds.size),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.create_series_search_books)) },
                    singleLine = true,
                    enabled = !isSaving && !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                )
                when {
                    isLoading -> {
                        CircularProgressIndicator(
                            color = SoundnavPurpleLight,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(24.dp),
                        )
                    }
                    displayedBooks.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.create_series_no_books),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    }
                    else -> {
                        LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                            items(displayedBooks, key = { it.id }) { book ->
                                val isSelected = book.id in selectedBookIds
                                AbsBookListRow(
                                    book = book,
                                    selected = isSelected,
                                    selectionMode = true,
                                    enabled = !isSaving,
                                    onClick = {
                                        if (isSelected) selectedBookIds.remove(book.id)
                                        else selectedBookIds.add(book.id)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isLoading && !isSaving && name.isNotBlank() && selectedBookIds.isNotEmpty(),
                onClick = {
                    onCreate(
                        name.trim(),
                        description.trim().takeIf { it.isNotEmpty() },
                        selectedBookIds.toList(),
                    )
                },
            ) {
                Text(
                    if (isSaving) {
                        stringResource(R.string.create_collection_creating)
                    } else {
                        stringResource(R.string.common_save)
                    },
                )
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
fun AddBooksToCollectionDialog(
    books: List<AbsBook>,
    isLoading: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onAdd: (bookIds: List<String>) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val selectedBookIds = remember { mutableStateListOf<String>() }
    val displayedBooks = remember(books, query) {
        val needle = query.trim()
        if (needle.isEmpty()) books else books.filter { book ->
            listOfNotNull(book.title, book.author, book.narrator)
                .any { it.contains(needle, ignoreCase = true) }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(stringResource(R.string.collection_add_books_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                errorMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    text = stringResource(R.string.create_series_books_selected, selectedBookIds.size),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.create_series_search_books)) },
                    singleLine = true,
                    enabled = !isSaving && !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                )
                when {
                    isLoading -> {
                        CircularProgressIndicator(
                            color = SoundnavPurpleLight,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(24.dp),
                        )
                    }
                    displayedBooks.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.create_series_no_books),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    }
                    else -> {
                        LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                            items(displayedBooks, key = { it.id }) { book ->
                                val isSelected = book.id in selectedBookIds
                                AbsBookListRow(
                                    book = book,
                                    selected = isSelected,
                                    selectionMode = true,
                                    enabled = !isSaving,
                                    onClick = {
                                        if (isSelected) selectedBookIds.remove(book.id)
                                        else selectedBookIds.add(book.id)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isLoading && !isSaving && selectedBookIds.isNotEmpty(),
                onClick = { onAdd(selectedBookIds.toList()) },
            ) {
                Text(
                    if (isSaving) {
                        stringResource(R.string.collection_add_books_adding)
                    } else {
                        stringResource(R.string.collection_add_books)
                    },
                )
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}
