package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Category
import com.example.ui.RetailViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchableCategoryDropdown(
    viewModel: RetailViewModel,
    selectedCategoryId: Int?,
    onCategorySelected: (Category) -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Select Product Category"
) {
    val categories by viewModel.categories.collectAsState()
    
    var searchText by remember { mutableStateOf("") }
    var isExpanded by remember { mutableStateOf(false) }
    
    // Dialog states for Edit / Delete of Category
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var deletingCategory by remember { mutableStateOf<Category?>(null) }

    // Sync search text when selected category updates
    val selectedCategory = remember(selectedCategoryId, categories) {
        categories.find { it.id == selectedCategoryId }
    }
    
    LaunchedEffect(selectedCategory) {
        if (selectedCategory != null) {
            searchText = selectedCategory.name
        } else if (searchText.isNotBlank() && selectedCategoryId == null) {
            // keep typed text for fallback custom
        } else {
            searchText = ""
        }
    }

    val filteredCategories = remember(searchText, categories) {
        if (searchText.isBlank()) {
            categories
        } else {
            categories.filter { it.name.contains(searchText, ignoreCase = true) }
        }
    }

    val exactMatchExists = remember(searchText, categories) {
        categories.any { it.name.trim().equals(searchText.trim(), ignoreCase = true) }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = searchText,
                onValueChange = {
                    searchText = it
                    isExpanded = true
                    if (it.isBlank()) {
                        onClearSelection()
                    }
                },
                label = { Text(label) },
                placeholder = { Text("Type to search or add category...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_category_input_field"),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (searchText.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    searchText = ""
                                    onClearSelection()
                                    isExpanded = true
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear selection",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        IconButton(
                            onClick = { isExpanded = !isExpanded },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Toggle category dropdown"
                            )
                        }
                    }
                }
            )

            if (isExpanded) {
                DropdownMenu(
                    expanded = isExpanded,
                    onDismissRequest = { isExpanded = false },
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .heightIn(max = 280.dp)
                ) {
                    // Quick add option if query is not empty and no exact match exists
                    if (searchText.isNotBlank() && !exactMatchExists) {
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Create Category Icon",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "➕ Create & Save: \"${searchText.trim()}\"",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 13.sp
                                    )
                                }
                            },
                            onClick = {
                                val trimmed = searchText.trim()
                                viewModel.addCategory(
                                    name = trimmed,
                                    hsnSacCode = "",
                                    gstVatPercentage = 18.0,
                                    industryType = "Custom"
                                )
                                isExpanded = false
                            }
                        )
                        HorizontalDivider()
                    }

                    if (filteredCategories.isEmpty()) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (searchText.isBlank()) "No categories registered yet." else "No exact match. Click above to create as new category.",
                                    color = Color.Gray,
                                    fontSize = 12.sp
                                )
                            },
                            onClick = {}
                        )
                    } else {
                        filteredCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = cat.name,
                                                fontWeight = if (cat.id == selectedCategoryId) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 14.sp,
                                                color = if (cat.id == selectedCategoryId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${cat.industryType} • GST ${cat.gstVatPercentage.toInt()}%",
                                                fontSize = 10.sp,
                                                color = Color.Gray
                                            )
                                        }

                                        // Edit & Delete direct action control links with icon indicators
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    editingCategory = cat
                                                    isExpanded = false
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Edit Category",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    deletingCategory = cat
                                                    isExpanded = false
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete Category",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                },
                                onClick = {
                                    onCategorySelected(cat)
                                    isExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Direct Category Edit Dialog triggered from Search Dropdown
    if (editingCategory != null) {
        val cat = editingCategory!!
        var editName by remember { mutableStateOf(cat.name) }
        var editGst by remember { mutableStateOf(cat.gstVatPercentage.toString()) }
        var editHsn by remember { mutableStateOf(cat.hsnSacCode) }
        var editIndustry by remember { mutableStateOf(cat.industryType) }

        Dialog(onDismissRequest = { editingCategory = null }) {
            Card(
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "✏️ Edit Category Template",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Category Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editGst,
                        onValueChange = { editGst = it },
                        label = { Text("GST Rate (%)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editHsn,
                            onValueChange = { editHsn = it },
                            label = { Text("HSN Code") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editIndustry,
                            onValueChange = { editIndustry = it },
                            label = { Text("Industry Tag") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { editingCategory = null }) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                val gstVal = editGst.toDoubleOrNull() ?: 18.0
                                viewModel.updateCategory(
                                    cat.copy(
                                        name = editName,
                                        gstVatPercentage = gstVal,
                                        hsnSacCode = editHsn,
                                        industryType = editIndustry
                                    )
                                )
                                editingCategory = null
                            }
                        ) {
                            Text("Save Changes")
                        }
                    }
                }
            }
        }
    }

    // Direct Category Delete Dialog triggered from Search Dropdown
    if (deletingCategory != null) {
        val cat = deletingCategory!!
        AlertDialog(
            onDismissRequest = { deletingCategory = null },
            title = { Text("Delete Category?") },
            text = { Text("Are you sure you want to delete the category \"${cat.name}\"? Products currently categorized under this will stay intact but lose the category mapping.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteCategory(cat)
                        if (selectedCategoryId == cat.id) {
                            onClearSelection()
                        }
                        deletingCategory = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategory = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
