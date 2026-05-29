package com.example.archiver

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.io.BufferedOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class MainActivity : ComponentActivity() {

    private var selectedUris by mutableStateOf<List<Uri>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scope = kotlinx.coroutines.MainScope()

        val pickFilesLauncher = registerForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) { uris ->
            selectedUris = uris
        }

        val createZipLauncher = registerForActivityResult(
            ActivityResultContracts.CreateDocument("application/zip")
        ) { uri ->
            uri?.let { createZip(it) }
        }

        setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            var zipName by remember { mutableStateOf("") }

            MaterialTheme {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { padding ->

                    Column(
                        modifier = Modifier
                            .padding(padding)
                            .padding(16.dp)
                            .fillMaxSize()
                    ) {

                        Text(
                            text = "📦 Архіватор файлів",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                pickFilesLauncher.launch(arrayOf("*/*"))
                            }
                        ) {
                            Text("Обрати файли")
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Обрані файли:")

                                LazyColumn(
                                    modifier = Modifier.heightIn(max = 200.dp)
                                ) {
                                    items(selectedUris) { uri ->
                                        Text("• ${getFileName(uri)}")
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = zipName,
                            onValueChange = { zipName = it },
                            label = { Text("Ім’я архіву") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (zipName.isEmpty() || selectedUris.isEmpty()) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Заповніть всі поля")
                                    }
                                } else {
                                    createZipLauncher.launch("$zipName.zip")
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Архів створено успішно ✅")
                                    }
                                }
                            }
                        ) {
                            Text("Створити архів")
                        }
                    }
                }
            }
        }
    }

    private fun createZip(zipUri: Uri) {
        val resolver = contentResolver

        resolver.openOutputStream(zipUri)?.use { outputStream ->
            ZipOutputStream(BufferedOutputStream(outputStream)).use { zipOut ->

                for (uri in selectedUris) {
                    val inputStream = resolver.openInputStream(uri)
                    val fileName = getFileName(uri)

                    val entry = ZipEntry(fileName)
                    zipOut.putNextEntry(entry)

                    inputStream?.copyTo(zipOut)

                    inputStream?.close()
                    zipOut.closeEntry()
                }
            }
        }
    }

    private fun getFileName(uri: Uri): String {
        var name = "file"
        val cursor = contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (it.moveToFirst()) {
                name = it.getString(index)
            }
        }
        return name
    }
}