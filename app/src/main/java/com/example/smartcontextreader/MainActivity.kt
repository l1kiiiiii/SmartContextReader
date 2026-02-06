package com.example.smartcontextreader

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.smartcontextreader.ui.theme.SmartContextReaderTheme
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // CRITICAL: Initialize PDFBox-Android context
        PDFBoxResourceLoader.init(applicationContext)

        setContent {
            SmartContextReaderTheme {
                ReaderScreen()
            }
        }
    }
}
@Composable
fun ReaderScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 1. Initialize the Brain
    // We use 'remember' so we don't reload the model on every recomposition
    val brain = remember { LocalBrain(context) }

    // State
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var extractedText by remember { mutableStateOf("") }
    var aiResponse by remember { mutableStateOf("AI is ready. Read a page and click Simulate.") }
    var isThinking by remember { mutableStateOf(false) }

    // File Picker
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let {
                context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                pdfUri = it
            }
        }
    )

    Scaffold(
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End) {
                // BUTTON 1: SIMULATE SCENARIO
                if (pdfUri != null) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            scope.launch {
                                isThinking = true
                                aiResponse = "Analyzing page..."
                                aiResponse = brain.simulateScenario(extractedText)
                                isThinking = false
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(bottom = 16.dp)
                    ) {
                        Text("⚡ Simulate")
                    }
                }

                // BUTTON 2: OPEN FILE
                FloatingActionButton(onClick = { launcher.launch(arrayOf("application/pdf")) }) {
                    Text("+")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {

            // A. THE READER (Top 60%)
            if (pdfUri != null) {
                val pagerState = rememberPagerState(pageCount = { 100 }) // Todo: Get real count

                LaunchedEffect(pagerState.currentPage) {
                    extractedText = PdfHelper.getTextFromPage(context, pdfUri!!, pagerState.currentPage)
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(0.6f).fillMaxWidth().background(Color.LightGray)
                ) { pageIndex ->
                    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
                    LaunchedEffect(pageIndex) {
                        pageBitmap = PdfHelper.renderPage(context, pdfUri!!, pageIndex)
                    }

                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (pageBitmap != null) {
                            Image(
                                bitmap = pageBitmap!!.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CircularProgressIndicator()
                        }
                    }
                }
            } else {
                Box(Modifier.weight(0.6f).fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Load a PDF to start training.")
                }
            }

            // B. THE AI INTERFACE (Bottom 40%)
            Card(
                modifier = Modifier
                    .weight(0.4f)
                    .fillMaxWidth()
                    .padding(8.dp),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Strategy Coach:", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))

                    if (isThinking) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    // Scrollable text for the AI response
                    val scrollState = rememberScrollState()
                    Text(
                        text = aiResponse,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.verticalScroll(scrollState)
                    )
                }
            }
        }
    }
}