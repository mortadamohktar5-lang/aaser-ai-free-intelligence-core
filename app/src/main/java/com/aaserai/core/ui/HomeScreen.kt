package com.aaserai.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

private enum class TaskMode(val title: String, val instruction: String) {
    GENERAL("عام", ""),
    WRITE("كتابة", "تصرّف ككاتب محترف. أنشئ محتوى متقناً ومنظماً وجاهزاً للاستخدام، وراعِ الجمهور والنبرة المطلوبة.\n\n"),
    CODE("برمجة", "تصرّف كمهندس برمجيات خبير. قدّم حلاً صحيحاً قابلاً للتنفيذ، واشرح الملفات والخطوات والاختبارات عند الحاجة. لا تدّعِ تشغيل الكود إن لم تشغّله.\n\n"),
    ANALYZE("تحليل", "حلّل الطلب بعمق ومنهجية. افصل الحقائق عن الافتراضات، واذكر القيود والاستنتاجات بوضوح.\n\n"),
    SUMMARY("تلخيص", "لخّص المحتوى بدقة مع الحفاظ على الأفكار الأساسية والنتائج، واستخدم عناوين ونقاطاً عند الحاجة.\n\n"),
    TRANSLATE("ترجمة", "ترجم النص ترجمة دقيقة وطبيعية، وحافظ على المعنى والسياق والتنسيق. إذا لم تُحدد اللغة الهدف فاستنتجها من السياق أو اسأل سؤالاً واحداً.\n\n"),
    IDEAS("أفكار", "اقترح أفكاراً مبتكرة وقابلة للتطبيق، وقارن بينها وحدد أفضل الخيارات وأسبابها.\n\n"),
    PLAN("تخطيط", "حوّل المطلوب إلى خطة تنفيذية عملية مرتبة بالأولوية، مع مخرجات واضحة ومعايير تحقق.\n\n")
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
    var info by remember { mutableStateOf("جاهز لمساعدتك") }
    var orKey by remember { mutableStateOf("") }
    var gemKey by remember { mutableStateOf("") }
    var geminiFreeTierConfirmed by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(TaskMode.GENERAL) }

    LaunchedEffect(history.size, busy) {
        val count = history.size + if (history.isEmpty()) 1 else 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = Color(0xFFF5F3EF),
            topBar = {
                Surface(color = Color(0xFF202126), shadowElevation = 3.dp) {
                    Row(
                        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("AASER AI", color = Color(0xFFE5BD72), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("مساعدك الذكي متعدد المهام", color = Color(0xFFCBC9C4), style = MaterialTheme.typography.labelSmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { confirmClear = true }) { Text("محادثة جديدة", color = Color.White) }
                            TextButton(onClick = { settings = true }) { Text("الإعدادات", color = Color(0xFFE5BD72)) }
                        }
                    }
                }
            },
            bottomBar = {
                Surface(color = Color.White, shadowElevation = 8.dp) {
                    Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(TaskMode.entries) { task ->
                                FilterChip(
                                    selected = mode == task,
                                    onClick = { mode = task },
                                    label = { Text(task.title, maxLines = 1) }
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = prompt,
                                onValueChange = { prompt = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("اكتب ما تريد إنجازه...") },
                                shape = RoundedCornerShape(22.dp),
                                minLines = 1,
                                maxLines = 5,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = {
                                    if (prompt.isNotBlank() && !busy) {
                                        keyboard?.hide()
                                        submitPrompt(prompt, mode, history, dao, vault, geminiFreeTierConfirmed, scope,
                                            onBusy = { busy = it }, onInfo = { info = it })
                                        prompt = ""
                                    }
                                })
                            )
                            Button(
                                onClick = {
                                    val text = prompt
                                    prompt = ""
                                    keyboard?.hide()
                                    submitPrompt(text, mode, history, dao, vault, geminiFreeTierConfirmed, scope,
                                        onBusy = { busy = it }, onInfo = { info = it })
                                },
                                enabled = prompt.isNotBlank() && !busy,
                                modifier = Modifier.height(54.dp),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 18.dp)
                            ) { Text(if (busy) "…" else "إرسال") }
                        }
                        Text(info, modifier = Modifier.fillMaxWidth().padding(top = 5.dp, start = 4.dp), style = MaterialTheme.typography.labelSmall, color = Color(0xFF77736D), maxLines = 1)
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (history.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF26272D)),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("مرحباً بك في AASER AI", color = Color(0xFFE5BD72), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text("ماذا تريد أن تنجز اليوم؟", color = Color.White, style = MaterialTheme.typography.titleMedium)
                                Text("اكتب، برمج، حلّل، لخّص، ترجم، خطّط أو اطلب المساعدة في أي موضوع. اختر نمط المهمة من الأسفل.", color = Color(0xFFD8D5CF), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("ابدأ بمهمة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFF292A2F))
                            listOf("اكتب لي خطة مشروع احترافية", "حلّل هذه الفكرة واقترح تحسيناتها", "أنشئ لي كوداً مع الاختبارات", "لخّص هذا النص").forEach { example ->
                                OutlinedButton(onClick = { prompt = example }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                    Text(example, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
                items(history, key = { it.id }) { item ->
                    val isUser = item.role == "user"
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.Start else Arrangement.End) {
                        Card(
                            modifier = Modifier.fillMaxWidth(0.92f),
                            shape = RoundedCornerShape(
                                topStart = 18.dp, topEnd = 18.dp,
                                bottomStart = if (isUser) 5.dp else 18.dp,
                                bottomEnd = if (isUser) 18.dp else 5.dp
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUser) Color(0xFFE9DCC4) else Color.White
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(Modifier.padding(horizontal = 15.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(if (isUser) "أنت" else "AASER AI", color = if (isUser) Color(0xFF73552C) else Color(0xFF98702F), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                SelectionContainer { Text(item.content, color = Color(0xFF25252A), style = MaterialTheme.typography.bodyLarge) }
                            }
                        }
                    }
                }
                if (busy) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                                Text("AASER AI يفكر الآن…", Modifier.padding(horizontal = 16.dp, vertical = 12.dp), color = Color(0xFF8A672F))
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
            title = { Text("إعدادات مزودي الذكاء الاصطناعي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("تُحفظ المفاتيح مشفرة باستخدام Android Keystore على هذا الجهاز.")
                    OutlinedTextField(orKey, { orKey = it }, modifier = Modifier.fillMaxWidth(), label = { Text("مفتاح OpenRouter") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(gemKey, { gemKey = it }, modifier = Modifier.fillMaxWidth(), label = { Text("مفتاح Gemini") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = geminiFreeTierConfirmed, onCheckedChange = { geminiFreeTierConfirmed = it })
                        Text("أؤكد أن مشروع Gemini على Free Tier دون تفعيل الفوترة")
                    }
                    Text("Groq مهيأ للتكامل، لكنه غير مفعل في التبديل التلقائي حتى نتحقق من نموذج مجاني متاح.", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        vault.remove(Provider.OPENROUTER)
                        vault.remove(Provider.GEMINI)
                        orKey = ""; gemKey = ""
                        info = "تم حذف مفاتيح المزودين من هذا الجهاز."
                    }) { Text("حذف المفاتيح المحفوظة") }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (orKey.isNotBlank()) vault.put(Provider.OPENROUTER, orKey.trim())
                    if (gemKey.isNotBlank()) vault.put(Provider.GEMINI, gemKey.trim())
                    orKey = ""; gemKey = ""; settings = false
                    info = "تم حفظ الإعدادات محلياً."
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { settings = false }) { Text("إغلاق") } }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("بدء محادثة جديدة؟") },
            text = { Text("سيتم حذف سجل المحادثة المحفوظ محلياً على هذا الجهاز.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { dao.clear(); info = "بدأت محادثة جديدة." }
                    confirmClear = false
                }) { Text("حذف السجل") }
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
