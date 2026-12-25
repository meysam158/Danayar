package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.core.OfficialSourcesPolicy
import com.example.core.PersianUtils
import com.example.domain.model.ExamDefinition
import com.example.domain.model.ExerciseType
import com.example.domain.model.Subject
import com.example.ui.components.DanaMascot
import com.example.ui.components.DanaMood
import com.example.ui.components.DanayarLayeredCard
import com.example.ui.components.DanayarTopBar
import com.example.ui.components.GlossyPrimaryButton
import com.example.ui.components.MathExpressionBox
import com.example.ui.components.PersianProseWithMath
import com.example.ui.components.SourceVerificationChip
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.IceBlue
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmOrange
import com.example.ui.viewmodel.AiChatMessage
import com.example.ui.viewmodel.AiUiState
import com.example.ui.viewmodel.DanayarMainUiState
import com.example.ui.viewmodel.LatestExamOutcome
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

@Composable
fun AiTutorScreen(
    state: DanayarMainUiState,
    aiUiState: AiUiState,
    chatHistory: List<AiChatMessage>,
    subjects: List<Subject>,
    onSendQuestion: (question: String, subjectId: String?, requestSimilarPractice: Boolean) -> Unit,
    onOpenCameraSolver: () -> Unit,
    onOpenExplanation: () -> Unit,
    onOpenVipPlans: () -> Unit
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var selectedSubjectId by remember { mutableStateOf(subjects.firstOrNull()?.id) }
    var includePractice by remember { mutableStateOf(false) }
    var voiceNotice by remember { mutableStateOf<String?>(null) }

    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsEngine?.language = Locale("fa", "IR")
            }
        }
        ttsEngine = tts
        onDispose { tts.shutdown() }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                inputText = spoken
                voiceNotice = null
            }
        }
    }

    val isThinking = aiUiState is AiUiState.Loading || aiUiState is AiUiState.Streaming

    Column(modifier = Modifier.fillMaxSize()) {
        // Header Card
        Surface(
            color = DeepNavy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DanaMascot(
                            mood = if (isThinking) DanaMood.THINKING else DanaMood.HAPPY,
                            size = 54.dp,
                            floating = false
                        )
                        Column {
                            Text(
                                text = "معلم هوشمند «دانا»",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "پاسخ‌گویی گام‌به‌گام مستند به کتاب درسی",
                                style = MaterialTheme.typography.labelSmall,
                                color = IceBlue
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AccentCyan.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, AccentCyan)
                    ) {
                        Text(
                            text = "سهمیه امروز: ${PersianUtils.toPersianInt(state.remainingAiQuestions)} از ${PersianUtils.toPersianInt(state.dailyAiLimit)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = IceBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(subjects) { subj ->
                        FilterChip(
                            selected = selectedSubjectId == subj.id,
                            onClick = { selectedSubjectId = subj.id },
                            label = { Text(subj.titleFa, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        // Chat / Welcome Area
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (chatHistory.isEmpty() && aiUiState is AiUiState.Idle) {
                item {
                    DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.primaryContainer, borderColor = SkyBlue) {
                        Text(
                            text = "سلام! من دانا هستم؛ هر بخش از کتاب درسی را که متوجه نشدی بپرس تا گام‌به‌گام توضیح دهم.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "پیشنهادهای سریع:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        listOf(
                            "قضیه فیثاغورس و کاربرد آن در مثلث قائم‌الزاویه چیست؟",
                            "فرمول چگالی و یکای آن در SI را با مثال توضیح بده",
                            "مفهوم تابع و تشخیص تابع با آزمون خط عمودی چیست؟",
                            "تفاوت جرم و وزن را بر پایه کتاب علوم توضیح بده"
                        ).forEach { prompt ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clickable {
                                        onSendQuestion(prompt, selectedSubjectId, includePractice)
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, OceanBlue.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            items(chatHistory, key = { it.id }) { msg ->
                if (msg.isUser) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = OceanBlue,
                            modifier = Modifier.fillMaxWidth(0.86f)
                        ) {
                            PersianProseWithMath(
                                text = msg.text,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                } else {
                    DanayarLayeredCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (msg.isGrounded) Icons.Rounded.Verified else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (msg.isGrounded) SuccessGreen else WarmOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (msg.isGrounded) "مستند به کتاب درسی" else "نیازمند بررسی منبع",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (msg.isGrounded) SuccessGreen else WarmOrange
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        ttsEngine?.speak(msg.text, TextToSpeech.QUEUE_FLUSH, null, "ai_msg")
                                    }
                                ) {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = "خواندن صوتی پاسخ", tint = OceanBlue)
                                }
                                TextButton(onClick = onOpenExplanation) {
                                    Text("تحلیل تفکیکی", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (!msg.isGrounded) {
                            Text(
                                text = OfficialSourcesPolicy.UNVERIFIED_ANSWER_NOTICE,
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmOrange,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        PersianProseWithMath(text = msg.text, style = MaterialTheme.typography.bodyMedium)
                        if (msg.sourceCitation.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "مرجع: ${msg.sourceCitation}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (aiUiState is AiUiState.Loading) {
                item {
                    DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("دانا در حال بررسی منابع کتاب درسی و آماده‌سازی توضیح است...")
                        }
                    }
                }
            } else if (aiUiState is AiUiState.Streaming) {
                item {
                    DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            text = "در حال نگارش پاسخ...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        PersianProseWithMath(text = aiUiState.text)
                    }
                }
            } else if (aiUiState is AiUiState.Error) {
                item {
                    DanayarLayeredCard(
                        containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                        borderColor = MaterialTheme.colorScheme.error
                    ) {
                        Text(
                            text = aiUiState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        if (state.remainingAiQuestions <= 0 && !state.isVip) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(onClick = onOpenVipPlans) {
                                Text("مشاهده طرح‌های دانایار VIP")
                            }
                        }
                    }
                }
            }
        }

        // Bottom Controls
        Surface(
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!voiceNotice.isNullOrBlank()) {
                    Text(
                        text = voiceNotice!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmOrange
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = includePractice,
                        onClick = { includePractice = !includePractice },
                        label = { Text("همراه با تمرین مشابه", style = MaterialTheme.typography.labelSmall) }
                    )
                    OutlinedButton(
                        onClick = onOpenCameraSolver,
                        modifier = Modifier.testTag("ai_open_camera_btn")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حل از روی عکس", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "پرسش درسی خود را بیان کنید")
                            }
                            try {
                                voiceLauncher.launch(intent)
                            } catch (_: Exception) {
                                voiceNotice = "سرویس تشخیص گفتار فارسی در این دستگاه نصب نیست؛ لطفاً پرسش را تایپ کنید."
                            }
                        },
                        modifier = Modifier.testTag("ai_voice_btn")
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = "ورودی صوتی پرسش", tint = OceanBlue)
                    }
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("سؤال درسی خود را بنویسید...") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_question_input"),
                        maxLines = 3
                    )
                    IconButton(
                        enabled = !isThinking && inputText.isNotBlank(),
                        onClick = {
                            val q = inputText
                            inputText = ""
                            onSendQuestion(q, selectedSubjectId, includePractice)
                        },
                        modifier = Modifier.testTag("ai_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "ارسال پرسش",
                            tint = if (inputText.isNotBlank() && !isThinking) OceanBlue else Color.Gray
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CameraSolverScreen(
    subjects: List<Subject>,
    aiUiState: AiUiState,
    onBack: () -> Unit,
    onAnalyzePhoto: (bitmap: Bitmap, subjectTitle: String, studentNote: String) -> Unit,
    onOpenExplanation: () -> Unit
) {
    val context = LocalContext.current
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedSubject by remember { mutableStateOf(subjects.firstOrNull()?.titleFa ?: "ریاضی") }
    var studentNote by remember { mutableStateOf("") }
    var permissionMessage by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun decodeAndScale(uri: Uri): Bitmap? {
        return try {
            val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                @Suppress("DEPRECATION")
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } ?: return null

            val maxDim = 1280f
            val scale = minOf(maxDim / raw.width, maxDim / raw.height, 1f)
            if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).toInt().coerceAtLeast(1),
                    (raw.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                raw
            }
        } catch (_: Exception) {
            null
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedBitmap = decodeAndScale(uri)
            permissionMessage = null
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            pendingCameraUri?.let { uri ->
                selectedBitmap = decodeAndScale(uri)
                permissionMessage = null
            }
        }
    }

    fun launchCameraCapture() {
        val imagesDir = File(context.cacheDir, "camera_solver").apply { mkdirs() }
        val file = File(imagesDir, "question_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCameraUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            permissionMessage = "دسترسی دوربین داده نشد. می‌توانید تصویر سؤال را مستقیماً از گالری انتخاب کنید."
        }
    }

    Scaffold(
        topBar = { DanayarTopBar(title = "حل تصویری سؤال درسی", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.primaryContainer, borderColor = SkyBlue) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DanaMascot(mood = DanaMood.THINKING, size = 60.dp, floating = false)
                    Column {
                        Text(
                            text = "عکس سؤال را بفرست، گام‌به‌گام یاد بگیر!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "انتخاب تصویر از گالری بدون نیاز به مجوز انجام می‌شود یا می‌توانید مستقیماً عکس بگیرید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("camera_pick_gallery_btn"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("انتخاب از گالری", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            launchCameraCapture()
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("camera_capture_btn"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OceanBlue)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("گرفتن عکس", fontWeight = FontWeight.Bold)
                }
            }

            if (!permissionMessage.isNullOrBlank()) {
                DanayarLayeredCard(containerColor = WarmOrange.copy(alpha = 0.14f), borderColor = WarmOrange) {
                    Text(permissionMessage!!, style = MaterialTheme.typography.bodySmall, color = WarmOrange)
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(subjects) { subj ->
                    FilterChip(
                        selected = selectedSubject == subj.titleFa,
                        onClick = { selectedSubject = subj.titleFa },
                        label = { Text(subj.titleFa) }
                    )
                }
            }

            selectedBitmap?.let { bmp ->
                DanayarLayeredCard {
                    Text("پیش‌نمایش تصویر انتخاب‌شده", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "تصویر سؤال درسی انتخاب‌شده",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.05f))
                    )
                }
            }

            OutlinedTextField(
                value = studentNote,
                onValueChange = { studentNote = it },
                label = { Text("توضیح اختیاری (مثلاً: فقط قسمت ب را توضیح بده)") },
                modifier = Modifier.fillMaxWidth()
            )

            GlossyPrimaryButton(
                text = if (aiUiState is AiUiState.Loading) "در حال تحلیل تصویر..." else "تحلیل و آموزش گام‌به‌گام",
                enabled = selectedBitmap != null && aiUiState !is AiUiState.Loading,
                onClick = {
                    selectedBitmap?.let { onAnalyzePhoto(it, selectedSubject, studentNote) }
                },
                testTag = "camera_solve_btn"
            )

            when (aiUiState) {
                is AiUiState.Loading -> {
                    DanayarLayeredCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp))
                            Text("دانا در حال خواندن تصویر و آماده‌سازی راه‌حل است...")
                        }
                    }
                }
                is AiUiState.Success -> {
                    DanayarLayeredCard {
                        Text(
                            text = aiUiState.citation,
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmOrange,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        PersianProseWithMath(text = aiUiState.text)
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(onClick = onOpenExplanation, modifier = Modifier.fillMaxWidth()) {
                            Text("نمایش در صفحه توضیح تفکیکی پاسخ")
                        }
                    }
                }
                is AiUiState.Error -> {
                    DanayarLayeredCard(borderColor = MaterialTheme.colorScheme.error) {
                        Text(aiUiState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                else -> {}
            }
        }
    }
}

@Composable
fun AiAnswerExplanationScreen(
    aiUiState: AiUiState,
    lastAnswer: AiChatMessage?,
    onBack: () -> Unit,
    onAskFollowUp: () -> Unit
) {
    val (answerText, isGrounded, citation) = when (aiUiState) {
        is AiUiState.Success -> Triple(aiUiState.text, aiUiState.isGrounded, aiUiState.citation)
        is AiUiState.Streaming -> Triple(aiUiState.text, aiUiState.isGrounded, aiUiState.citation)
        else -> Triple(
            lastAnswer?.text ?: "هنوز پاسخی برای نمایش ثبت نشده است.",
            lastAnswer?.isGrounded ?: false,
            lastAnswer?.sourceCitation.orEmpty()
        )
    }

    Scaffold(
        topBar = { DanayarTopBar(title = "تحلیل و تفکیک پاسخ هوشمند", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DanayarLayeredCard(
                containerColor = if (isGrounded) SuccessGreen.copy(alpha = 0.12f) else WarmOrange.copy(alpha = 0.14f),
                borderColor = if (isGrounded) SuccessGreen else WarmOrange
            ) {
                Text(
                    text = OfficialSourcesPolicy.DIRECT_TEXTBOOK_LABEL,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isGrounded) SuccessGreen else WarmOrange
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isGrounded && citation.isNotBlank()) {
                        "منبع بازیابی‌شده: $citation"
                    } else {
                        OfficialSourcesPolicy.UNVERIFIED_ANSWER_NOTICE
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            DanayarLayeredCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = OceanBlue)
                    Text(
                        text = OfficialSourcesPolicy.AI_SIMPLIFIED_LABEL,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                PersianProseWithMath(text = answerText)
            }

            GlossyPrimaryButton(
                text = "طرح پرسش تکمیلی در گفتگو با دانا",
                onClick = onAskFollowUp,
                testTag = "explanation_followup_btn"
            )
        }
    }
}

@Composable
fun ExamCenterScreen(
    exams: List<ExamDefinition>,
    state: DanayarMainUiState,
    onStartExam: (String) -> Unit,
    onViewLatestResult: () -> Unit,
    onStartRandomPractice: (grade: Int?, trackId: String?) -> Unit = { _, _ -> },
    onOpenDiagnosticHub: () -> Unit = {}
) {
    var selectedType by remember { mutableStateOf<com.example.domain.model.ExamType?>(null) }
    var selectedGrade by remember { mutableStateOf<Int?>(state.profile.grade.coerceIn(7, 12)) }

    val filteredExams = remember(exams, selectedType, selectedGrade) {
        exams.filter { ex ->
            (selectedType == null || ex.examType == selectedType) &&
                (selectedGrade == null || ex.grade == selectedGrade)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DanayarLayeredCard(containerColor = DeepNavy, borderColor = AccentCyan.copy(alpha = 0.5f)) {
                Text(
                    text = "مرکز آزمون و سنجش پیشرفت",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "آزمون‌های فصل‌به‌فصل، میان‌ترم، جامع و شبیه‌ساز امتحان نهایی (${PersianUtils.toPersianInt(exams.size)} آزمون آماده) — بدون تبلیغ و با تحلیل نقاط ضعف",
                    style = MaterialTheme.typography.bodySmall,
                    color = IceBlue
                )
            }
        }

        item {
            DanayarLayeredCard(containerColor = RoyalNavy.copy(alpha = 0.08f), borderColor = AccentCyan) {
                Text(
                    text = "مرکز آزمون تعیین سطح هوشمند و تحلیل پیشرفت",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ارزیابی تطبیقی پایه ۷ تا ۱۲ متناسب با رشته تحصیلی، شناسایی دقیق نقاط ضعف و مسیر مطالعه شخصی‌سازی‌شده (کاملاً اختیاری).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(10.dp))
                GlossyPrimaryButton(
                    text = "ورود به مرکز آزمون تعیین سطح هوشمند",
                    onClick = onOpenDiagnosticHub,
                    testTag = "exam_open_diag_hub_btn"
                )
            }
        }

        item {
            DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.primaryContainer, borderColor = OceanBlue) {
                Text(
                    text = "ساخت آزمون تمرینی تصادفی هوشمند",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "سؤالات متنوع از فصل‌های پایه ${PersianUtils.toPersianInt(selectedGrade ?: state.profile.grade)} به صورت تصادفی و زمان‌دار چیده می‌شوند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(10.dp))
                GlossyPrimaryButton(
                    text = "ساخت و شروع آزمون تصادفی",
                    onClick = { onStartRandomPractice(selectedGrade ?: state.profile.grade, state.profile.academicTrack) },
                    testTag = "exam_random_practice_btn",
                    accentGradient = listOf(AccentCyan, OceanBlue)
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedGrade == null,
                        onClick = { selectedGrade = null },
                        modifier = Modifier.testTag("exam_grade_all"),
                        label = { Text("همه پایه‌ها") }
                    )
                }
                items((7..12).toList()) { g ->
                    FilterChip(
                        selected = selectedGrade == g,
                        onClick = { selectedGrade = g },
                        modifier = Modifier.testTag("exam_grade_$g"),
                        label = { Text("پایه ${PersianUtils.toPersianInt(g)}") }
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedType == null,
                        onClick = { selectedType = null },
                        modifier = Modifier.testTag("exam_type_all"),
                        label = { Text("همه نوع‌ها") }
                    )
                }
                items(
                    listOf(
                        com.example.domain.model.ExamType.DIAGNOSTIC,
                        com.example.domain.model.ExamType.CHAPTER,
                        com.example.domain.model.ExamType.MIDTERM,
                        com.example.domain.model.ExamType.FINAL,
                        com.example.domain.model.ExamType.CUMULATIVE
                    )
                ) { t ->
                    FilterChip(
                        selected = selectedType == t,
                        onClick = { selectedType = if (selectedType == t) null else t },
                        modifier = Modifier.testTag("exam_type_${t.name}"),
                        label = { Text(t.titleFa) }
                    )
                }
            }
        }

        if (filteredExams.isEmpty()) {
            item {
                DanayarLayeredCard {
                    Text(
                        text = "آزمونی با این فیلتر یافت نشد. فیلتر پایه یا نوع آزمون را تغییر دهید یا آزمون تمرینی تصادفی بسازید.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(filteredExams.take(40)) { exam ->
                DanayarLayeredCard(onClick = { onStartExam(exam.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = exam.examType.titleFa,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = WarmOrange, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${PersianUtils.toPersianInt(exam.durationMinutes)} دقیقه",
                                style = MaterialTheme.typography.labelMedium,
                                color = WarmOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(exam.titleFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = exam.descriptionFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "پایه ${PersianUtils.toPersianInt(exam.grade)} • ${PersianUtils.toPersianInt(exam.questions.size)} سؤال • ${exam.sourceNote}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    GlossyPrimaryButton(
                        text = "شروع آزمون",
                        onClick = { onStartExam(exam.id) },
                        testTag = "start_exam_${exam.id}"
                    )
                }
            }
        }

        if (state.examAttempts.isNotEmpty()) {
            item {
                Text(
                    text = "سوابق آزمون‌های اخیر شما",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(state.examAttempts.take(5)) { attempt ->
                DanayarLayeredCard(onClick = onViewLatestResult) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(attempt.examTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${PersianUtils.toPersianInt(attempt.correctCount.toInt())} از ${PersianUtils.toPersianInt(attempt.totalQuestions.toInt())} صحیح",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = PersianUtils.toPersianPercent(attempt.scorePercent.toInt()),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (attempt.scorePercent >= 70) SuccessGreen else WarmOrange
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExamInterfaceScreen(
    exam: ExamDefinition?,
    onBack: () -> Unit,
    onSubmitExam: (exam: ExamDefinition, answers: Map<Int, String>, durationSeconds: Int) -> Unit
) {
    if (exam == null || exam.questions.isEmpty()) {
        Scaffold(topBar = { DanayarTopBar("آزمون", onBack = onBack) }) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                Text("آزمون مورد نظر یافت نشد.")
            }
        }
        return
    }

    val totalSeconds = exam.durationMinutes * 60
    var remainingSeconds by remember(exam.id) { mutableIntStateOf(totalSeconds) }
    var currentIndex by remember(exam.id) { mutableIntStateOf(0) }
    val answers = remember(exam.id) { mutableStateMapOf<Int, String>() }
    var submitted by remember(exam.id) { mutableStateOf(false) }
    var showSubmitConfirm by remember(exam.id) { mutableStateOf(false) }

    LaunchedEffect(exam.id, submitted) {
        while (remainingSeconds > 0 && !submitted) {
            delay(1000L)
            remainingSeconds--
        }
        if (remainingSeconds <= 0 && !submitted) {
            submitted = true
            onSubmitExam(exam, answers.toMap(), totalSeconds)
        }
    }

    val question = exam.questions[currentIndex]

    if (showSubmitConfirm) {
        val answeredCount = answers.values.count { it.isNotBlank() }
        val unansweredCount = (exam.questions.size - answeredCount).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("تأیید ثبت نهایی آزمون", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "پاسخ‌داده‌شده: ${PersianUtils.toPersianInt(answeredCount)} سؤال\n" +
                        "بی‌پاسخ: ${PersianUtils.toPersianInt(unansweredCount)} سؤال\n\n" +
                        "آیا از پایان آزمون و ثبت پاسخ‌ها مطمئن هستید؟"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitConfirm = false
                        if (!submitted) {
                            submitted = true
                            val spent = (totalSeconds - remainingSeconds).coerceAtLeast(1)
                            onSubmitExam(exam, answers.toMap(), spent)
                        }
                    },
                    modifier = Modifier.testTag("exam_confirm_submit_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) {
                    Text("ثبت نهایی")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) {
                    Text("بازگشت به آزمون")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            DanayarTopBar(
                title = exam.titleFa,
                onBack = onBack,
                actions = {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (remainingSeconds < 60) MaterialTheme.colorScheme.error.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = PersianUtils.formatDurationMinutesSeconds(remainingSeconds),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (remainingSeconds < 60) MaterialTheme.colorScheme.error else OceanBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LinearProgressIndicator(
                progress = { (currentIndex + 1).toFloat() / exam.questions.size.toFloat() },
                modifier = Modifier.fillMaxWidth().height(8.dp)
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(exam.questions) { idx, _ ->
                    val answered = !answers[idx].isNullOrBlank()
                    val active = idx == currentIndex
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { currentIndex = idx },
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            active -> OceanBlue
                            answered -> SuccessGreen.copy(alpha = 0.2f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = PersianUtils.toPersianInt(idx + 1),
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SourceVerificationChip(status = question.verificationStatus)
                Text(
                    text = "سؤال ${PersianUtils.toPersianInt(currentIndex + 1)} از ${PersianUtils.toPersianInt(exam.questions.size)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            DanayarLayeredCard {
                PersianProseWithMath(
                    text = question.promptFa,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                if (!question.mathExpression.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    MathExpressionBox(expression = question.mathExpression)
                }
            }

            if (question.options.isNotEmpty() &&
                question.type in listOf(
                    ExerciseType.MULTIPLE_CHOICE,
                    ExerciseType.TRUE_FALSE,
                    ExerciseType.FILL_BLANK,
                    ExerciseType.AUDIO_EXERCISE
                )
            ) {
                question.options.forEach { opt ->
                    val selected = answers[currentIndex] == opt
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { answers[currentIndex] = opt },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) OceanBlue else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        PersianProseWithMath(
                            text = opt,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = answers[currentIndex].orEmpty(),
                    onValueChange = { answers[currentIndex] = it },
                    label = { Text("پاسخ شما") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    enabled = currentIndex > 0,
                    onClick = { currentIndex-- },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("سؤال قبلی")
                }
                if (currentIndex < exam.questions.lastIndex) {
                    Button(
                        onClick = { currentIndex++ },
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OceanBlue)
                    ) {
                        Text("سؤال بعدی", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = { showSubmitConfirm = true },
                        modifier = Modifier.weight(1f).height(50.dp).testTag("exam_submit_btn"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                    ) {
                        Text("ثبت نهایی آزمون", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ExamResultsScreen(
    outcome: LatestExamOutcome?,
    onBackHome: () -> Unit,
    onAskAiForWeakTopics: (String) -> Unit
) {
    Scaffold(
        topBar = { DanayarTopBar(title = "تحلیل کارنامه آزمون", onBack = onBackHome) }
    ) { innerPadding ->
        if (outcome == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("هنوز کارنامه‌ای در این نشست ثبت نشده است.")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DanaMascot(
                mood = if (outcome.scorePercent >= 70) DanaMood.CELEBRATE else DanaMood.THINKING,
                size = 112.dp
            )
            Text(
                text = outcome.examTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )

            DanayarLayeredCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = PersianUtils.toPersianPercent(outcome.scorePercent),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (outcome.scorePercent >= 70) SuccessGreen else WarmOrange
                        )
                        Text("نمره کل", style = MaterialTheme.typography.labelMedium)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${PersianUtils.toPersianInt(outcome.correctCount)} از ${PersianUtils.toPersianInt(outcome.totalQuestions)}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("پاسخ صحیح", style = MaterialTheme.typography.labelMedium)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = PersianUtils.formatDurationMinutesSeconds(outcome.durationSeconds),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text("زمان صرف‌شده", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (outcome.weakTopics.isNotEmpty()) {
                DanayarLayeredCard(containerColor = WarmOrange.copy(alpha = 0.12f), borderColor = WarmOrange) {
                    Text(
                        text = "مباحث نیازمند مرور و تقویت",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = WarmOrange
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    outcome.weakTopics.forEach { topic ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(vertical = 3.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarmOrange, modifier = Modifier.size(16.dp))
                            Text(topic, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            onAskAiForWeakTopics(
                                "لطفاً درباره مبحث «${outcome.weakTopics.first()}» توضیح ساده و یک تمرین تمرینی ارائه بده."
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("رفع اشکال این مباحث با معلم هوشمند دانا")
                    }
                }
            } else {
                DanayarLayeredCard(containerColor = SuccessGreen.copy(alpha = 0.12f), borderColor = SuccessGreen) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen)
                        Text("عالی! هیچ مبحث ضعیفی در این آزمون شناسایی نشد.", fontWeight = FontWeight.Bold)
                    }
                }
            }

            GlossyPrimaryButton(
                text = "بازگشت به خانه",
                onClick = onBackHome,
                testTag = "exam_results_home_btn"
            )
        }
    }
}
