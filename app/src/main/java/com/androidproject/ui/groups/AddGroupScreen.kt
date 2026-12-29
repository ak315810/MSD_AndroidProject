package com.androidproject.ui.groups

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.androidproject.ui.theme.AndroidProjectTheme

@Composable
fun AddGroupScreen(
    onCreateGroup: (String, String) -> Unit,
    onCancel: () -> Unit,
    isCreating: Boolean = false,
    creationError: String? = null
) {
    var groupName by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }

    val isValid = isValidGroupName(groupName)

    BackHandler(enabled = isCreating) {}

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = "Create New Group",
            style = MaterialTheme.typography.headlineLarge
        )

        OutlinedTextField(
            value = groupName,
            onValueChange = { groupName = it },
            label = { Text("Group name") },
            singleLine = true,
            enabled = !isCreating,
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description (optional)") },
            minLines = 3,
            enabled = !isCreating,
            modifier = Modifier.fillMaxWidth()
        )

        if (creationError != null) {
            Text(
                text = creationError,
                color = MaterialTheme.colorScheme.error
            )
        }

        Button(
            onClick = {
                onCreateGroup(
                    groupName.trim(),
                    description.trim()
                )
            },
            enabled = isValid && !isCreating,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isCreating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text("Create Group")
            }
        }

        OutlinedButton(
            onClick = onCancel,
            enabled = !isCreating,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cancel")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AddGroupScreenPreview() {
    AndroidProjectTheme {
        AddGroupScreen(
            onCreateGroup = { _, _ -> },
            onCancel = {}
        )
    }
}