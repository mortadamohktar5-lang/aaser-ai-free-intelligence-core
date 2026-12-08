package com.aaserai.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.aaserai.core.data.*
import com.aaserai.core.security.KeyVault
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Ink = Color(0xFF17191F)
private val Panel = Color(0xFF22252D)
private val Gold = Color(0xFFD9AE68)
private val Canvas = Color(0xFFF4F2ED)
private val Muted = Color(0xFF85827C)

private enum class TaskMode(val title: String, val instruction: String, val mark: String) {
    GENERAL("عام", "", "✦"),
    WRITE("كتابة", "تصرّف ككاتب محترف. أنشئ محتوى متقناً ومنظماً وجاهزاً للاستخدام.\n\n", "✎"),
    CODE("برمجة", "تصرّف كمهندس برمجيات خبير. قدّم حلاً صحيحاً قابلاً للتنفيذ مع الاختبارات عند الحاجة، ولا تدّعِ تشغيل الكود إن لم تشغّله.\n\n", "</>"),
    ANALYZE("تحليل", "حلّل الطلب بعمق. افصل الحقائق عن الافتراضات واذكر الاستنتاجات بوضوح.\n\n", "⌕"),
    SUMMARY("تلخيص", "لخّص المحتوى بدقة مع الحفاظ على الأفكار والنتائج الأساسية.\n\n", "≡"),
    TRANSLATE("ترجمة", "ترجم النص ترجمة دقيقة وطبيعية مع الحفاظ على المعنى والسياق.\n\n", "文"),
    IDEAS("أفكار", "اقترح أفكاراً مبتكرة وقابلة للتطبيق وقارن بينها.\n\n", "✧"),
    PLAN("تخطيط", "حوّل المطلوب إلى خطة تنفيذية عملية مرتبة بالأولوية.\n\n", "▦")
}

@Composable
fun HomeScreen(vault: KeyVault) {
    val context = LocalContext.current
    val dao = remember { AaserDatabase.get(context).messages() }
    val history by dao.observe().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val keyboard = LocalSoftwareKeyboardController.current
    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf("متصل محلياً • اختر مزوداً مجانياً من الإعدادات") }
    var orKey by remember { mutableStateOf("") }
    var gemKey by remember { mutableStateOf("") }
    var geminiFreeTierConfirmed by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(TaskMode.GENERAL) }

    LaunchedEffect(history.size, busy) {
        val last = history.size + if (history.isEmpty()) 1 else 0
        if (last > 0) listState.animateScrollToItem(last - 1)
    }

    fun send(text: String) {
        if (text.isBlank() || busy) return
        keyboard?.hide()
        submitPrompt(text, mode, history, dao, vault, geminiFreeTierConfirmed, scope,
            onBusy = { busy = it }, onInfo = { info = it })
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = Canvas,
            topBar = {
                Surface(color = Ink, shadowElevation = 0.dp) {
                    Row(
                        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(43.dp).clip(RoundedCornerShape(15.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFFE7C58B), Color(0xFF9D713B)))),
                            contentAlignment = Alignment.Center
                        ) { Text("A", color = Ink, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineMedium) }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text("AASER AI", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text("ذكاء اصطناعي • مساحة عملك", color = Color(0xFFB9B7B2), style = MaterialTheme.typography.labelSmall)
                        }
                        Surface(color = Color(0xFF30333B), shape = CircleShape) {
                            TextButton(onClick = { confirmClear = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)) {
                                Text("＋ جديد", color = Gold, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        IconButton(onClick = { settings = true }) {
                            Text("⚙", color = Color.White, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            },
            bottomBar = {
                Surface(color = Canvas, shadowElevation = 14.dp) {
                    Column(
                        Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
                            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp), contentPadding = PaddingValues(horizontal = 2.dp)) {
                            items(TaskMode.entries) { task ->
                                val selected = mode == task
                                Surface(
                                    onClick = { mode = task },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) Ink else Color.White,
                                    border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE6E1D8))
                                ) {
                                    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(task.mark, color = if (selected) Gold else Color(0xFF77736D), style = MaterialTheme.typography.labelMedium)
                                        Spacer(Modifier.width(5.dp))
                                        Text(task.title, color = if (selected) Color.White else Color(0xFF4B4945), style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                    }
                                }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp))
                                .background(Color.White).padding(start = 14.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            OutlinedTextField(
                                value = prompt,
                                onValueChange = { prompt = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("اكتب رسالتك هنا...", color = Color(0xFF9A9791)) },
                                shape = RoundedCornerShape(19.dp),
                                minLines = 1,
                                maxLines = 5,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = {
                                    val value = prompt
                                    if (value.isNotBlank() && !busy) { prompt = ""; send(value) }
                                })
                            )
                            Spacer(Modifier.width(6.dp))
                            Button(
                                onClick = { val value = prompt; prompt = ""; send(value) },
                                enabled = prompt.isNotBlank() && !busy,
                                modifier = Modifier.size(49.dp),
                                shape = RoundedCornerShape(17.dp),
                                contentPadding = PaddingValues(0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Ink, disabledContainerColor = Color(0xFFBDB9B1))
                            ) { Text(if (busy) "…" else "↑", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(if (busy) Gold else Color(0xFF78A78B)))
                            Spacer(Modifier.width(6.dp))
                            Text(if (busy) "يعمل على طلبك الآن…" else info, color = Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            Spacer(Modifier.weight(1f))
                            Text("قد يخطئ الذكاء الاصطناعي", color = Color(0xFFAAA69F), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 15.dp, end = 15.dp, top = 18.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                if (history.isEmpty()) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp)) {
                            Text("مساحة أفكارك تبدأ هنا", color = Color(0xFF8A6A3D), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text("ماذا يمكنني أن\\nأنجز لك اليوم؟", color = Ink, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, lineHeight = MaterialTheme.typography.headlineLarge.lineHeight)
                            Spacer(Modifier.height(8.dp))
                            Text("اسأل، ابتكر، تعلّم، واكتب. حوّل أفكارك إلى نتائج بخطوة واحدة.", color = Color(0xFF77736D), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    item {
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp)).background(
                            Brush.linearGradient(listOf(Color(0xFF292D36), Color(0xFF17191F)))
                        ).padding(19.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("✦", color = Gold, style = MaterialTheme.typography.headlineMedium)
                                Spacer(Modifier.width(8.dp))
                                Text("AASER INTELLIGENCE", color = Gold, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("مساعد واحد، مهام متعددة.", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text("كتابة • برمجة • تحليل • ترجمة • تخطيط", color = Color(0xFFD1CEC8), style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                listOf("خصوصيتك أولاً", "نماذج مجانية فقط").forEach {
                                    Surface(color = Color(0xFF383B43), shape = RoundedCornerShape(50)) {
                                        Text(it, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = Color(0xFFE9D6B6), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("جرّب إحدى هذه المهام", color = Ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            val examples = listOf(
                                "اكتب" to "اكتب لي وصفاً احترافياً لمشروعي",
                                "حلّل" to "حلّل فكرة مشروعي وحدد نقاط القوة والضعف",
                                "برمج" to "أنشئ صفحة ويب عربية متجاوبة",
                                "خطّط" to "ضع لي خطة عمل عملية لمدة 30 يوماً"
                            )
                            examples.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    pair.forEach { (tag, example) ->
                                        Surface(
                                            onClick = { prompt = example },
                                            modifier = Modifier.weight(1f),
                                            color = Color.White,
                                            shape = RoundedCornerShape(17.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE9E4DA))
                                        ) {
                                            Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                                Text(tag, color = Color(0xFF9B733D), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                Text(example, color = Color(0xFF3D3B37), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, minLines = 2)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                items(history, key = { it.id }) { message ->
                    val isUser = message.role == "user"
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.Start else Arrangement.End) {
                        Column(Modifier.fillMaxWidth(0.94f), horizontalAlignment = if (isUser) Alignment.Start else Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (!isUser) {
                                    Box(Modifier.size(23.dp).clip(RoundedCornerShape(8.dp)).background(Ink), contentAlignment = Alignment.Center) {
                                        Text("A", color = Gold, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text(if (isUser) "أنت" else "AASER AI", color = Color(0xFF8B7658), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(5.dp))
                            Surface(
                                color = if (isUser) Color(0xFFE8E0D2) else Color.White,
                                shape = RoundedCornerShape(
                                    topStart = 19.dp, topEnd = 19.dp,
                                    bottomStart = if (isUser) 5.dp else 19.dp,
                                    bottomEnd = if (isUser) 19.dp else 5.dp
                                ),
                                shadowElevation = if (isUser) 0.dp else 1.dp
                            ) {
                                SelectionContainer {
                                    Text(
                                        message.content,
                                        Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
                                        color = Color(0xFF292A2E),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    AnimatedVisibility(visible = busy) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Surface(color = Color.White, shape = RoundedCornerShape(18.dp), shadowElevation = 1.dp) {
                                Row(Modifier.padding(horizontal = 15.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp, color = Color(0xFFB88A4B))
                                    Spacer(Modifier.width(9.dp))
                                    Text("أفكر في أفضل إجابة…", color = Color(0xFF76664F), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (settings) {
        AlertDialog(
            onDismissRequest = { settings = false },
            containerColor = Color(0xFFFBFAF7),
            shape = RoundedCornerShape(25.dp),
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("إعدادات الاتصال", color = Ink, fontWeight = FontWeight.Bold)
                    Text("اربط مفاتيحك لتشغيل النماذج المجانية", color = Muted, style = MaterialTheme.typography.bodySmall)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Text("تُحفظ المفاتيح مشفرة على هذا الجهاز باستخدام Android Keystore.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF65615B))
                    OutlinedTextField(orKey, { orKey = it }, modifier = Modifier.fillMaxWidth(), label = { Text("OpenRouter API Key") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(gemKey, { gemKey = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Gemini API Key") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, shape = RoundedCornerShape(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = geminiFreeTierConfirmed, onCheckedChange = { geminiFreeTierConfirmed = it })
                        Text("مشروع Gemini على Free Tier دون فوترة", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("لا يتم تفعيل Groq تلقائياً قبل التحقق من نموذج مجاني متاح.", style = MaterialTheme.typography.bodySmall, color = Muted)
                    TextButton(onClick = {
                        vault.remove(Provider.OPENROUTER)
                        vault.remove(Provider.GEMINI)
                        orKey = ""; gemKey = ""
                        info = "حُذفت المفاتيح المحفوظة من الجهاز"
                    }) { Text("حذف المفاتيح المحفوظة", color = Color(0xFFAD4C43)) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (orKey.isNotBlank()) vault.put(Provider.OPENROUTER, orKey.trim())
                    if (gemKey.isNotBlank()) vault.put(Provider.GEMINI, gemKey.trim())
                    orKey = ""; gemKey = ""; settings = false
                    info = "حُفظت الإعدادات محلياً"
                }, colors = ButtonDefaults.buttonColors(containerColor = Ink), shape = RoundedCornerShape(12.dp)) { Text("حفظ الإعدادات") }
            },
            dismissButton = { TextButton(onClick = { settings = false }) { Text("إغلاق", color = Muted) } }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = Color(0xFFFBFAF7),
            shape = RoundedCornerShape(24.dp),
            title = { Text("محادثة جديدة؟", color = Ink, fontWeight = FontWeight.Bold) },
            text = { Text("سيُحذف سجل المحادثة المحفوظ محلياً على هذا الجهاز.") },
            confirmButton = {
                Button(onClick = {
                    scope.launch { dao.clear(); info = "بدأت محادثة جديدة" }
                    confirmClear = false
                }, colors = ButtonDefaults.buttonColors(containerColor = Ink), shape = RoundedCornerShape(12.dp)) { Text("بدء جديد") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("إلغاء") } }
        )
    }
}

private fun submitPrompt(
    rawPrompt: String,
    mode: TaskMode,
    history: List<ChatMessage>,
    dao: MessageDao,
    vault: KeyVault,
    geminiFreeTierConfirmed: Boolean,
    scope: kotlinx.coroutines.CoroutineScope,
    onBusy: (Boolean) -> Unit,
    onInfo: (String) -> Unit
) {
    val question = rawPrompt.trim()
    if (question.isBlank()) return
    val finalPrompt = mode.instruction + question
    val priorTurns = history.takeLast(20).map { ConversationTurn(it.role, it.content) }
    onBusy(true)
    scope.launch {
        try {
            dao.insert(ChatMessage(role = "user", content = question))
            val reply = withContext(Dispatchers.IO) {
                ProviderEngine({ provider ->
                    if (provider == Provider.GEMINI && !geminiFreeTierConfirmed) null else vault.get(provider)
                }).ask(finalPrompt, priorTurns)
            }
            dao.insert(ChatMessage(role = "assistant", content = reply.text))
            onInfo("المزود: ${reply.provider} • النموذج: ${reply.model}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val safeMessage = e.message ?: "تعذر إكمال الطلب"
            dao.insert(ChatMessage(role = "assistant", content = safeMessage))
            onInfo(safeMessage)
        } finally {
            onBusy(false)
        }
    }
}
